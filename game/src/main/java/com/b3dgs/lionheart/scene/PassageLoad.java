/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.scene;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.LevelPreload;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.MemoryFiles;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.view.ActorSprites;
import com.b3dgs.lionheart.view.PictureSetup;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.SpriteWater;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

// CHECKSTYLE OFF: ClassDataAbstractionCoupling|ClassFanOutComplexity
/**
 * The load of the next stage spread over the steps of a play (docs/remake/passage.md, "Preload"): a worker reads and
 * decodes everything, then each step gives the renderer one piece at most, a texture, an index map or a line palette.
 * Runtime thread only. Once {@link #isReady()}, the play takes what was made ({@link #take()}), else {@link #close()}
 * releases it.
 */
final class PassageLoad implements AutoCloseable
// CHECKSTYLE ON: ClassDataAbstractionCoupling|ClassFanOutComplexity
{
    /** The phases, in their order. */
    private enum Phase
    {
        /** A worker reads the files. */
        READ,
        /** The tilesets and the maps of the level. */
        LEVEL,
        /** The pictures of the sheets of the actors, decoded by a worker one after the other. */
        IMAGES,
        /** The sheets of the actors in the colours of the stage. */
        SHEETS,
        /** The picture of the stage. */
        PICTURE,
        /** Everything is there. */
        READY,
        /** The stage cannot be started by a passage. */
        REFUSED
    }

    /** The play. */
    private final StagePlay play;
    /** The drawing of the play. */
    private final PlayDrawing drawing;
    /** The images of the scene. */
    private final ImageCache cache;
    /** The texture store of the renderer. */
    private final TextureStore textures;
    /** The workers. */
    private final WorkerPool workers;
    /** The ends of their work. */
    private final Inbox inbox = new PassageInbox();
    /** The height of the logical frame. */
    private final int frameHeight;
    /** The files read. */
    private final Resources files;
    /** The files read by the worker. */
    private final AsyncHandle<PassageStage> read;
    /** The phase. */
    private Phase phase = Phase.READ;
    /** The sheets of the next stage, {@code null} before the level. */
    private SheetGroup group;
    /** The level made by the engine, {@code null} before. */
    private LevelPreload level;
    /** The pictures of the sheets left to decode. */
    private Iterator<ResourceKey> images;
    /** The picture decoded by a worker, {@code null} for none. */
    private AsyncHandle<Image> image;
    /** The pictures decoded, held until their sheets are made. */
    private final List<Image> held = new ArrayList<>();
    /** The sheets left to make. */
    private Iterator<ResourceKey> sheets;
    /** The sheet being made, {@code null} for none. */
    private ResourceKey sheet;
    /** What the picture is drawn from. */
    private PictureSetup setup;
    /** The actors. */
    private ActorSprites actors;
    /** The colours of the hero in the water. */
    private SpriteWater water;
    /** The drawing, once ready. */
    private PassagePicture picture;
    /** {@code true} once taken or closed. */
    private boolean taken;

    /**
     * Start the load of a stage.
     * 
     * @param services The services of the launcher.
     * @param story The story played.
     * @param stage The key of the stage file.
     * @param sounds The sounds of the play.
     * @param from The stage played.
     * @param frameHeight The height of the logical frame.
     */
    PassageLoad(PlayServices services,
                StoryFile story,
                ResourceKey stage,
                Sounds sounds,
                PlayStage from,
                int frameHeight)
    {
        super();

        play = from.getPlay();
        drawing = from.getDrawing();
        cache = from.getCache();
        textures = services.textures();
        workers = services.getWorkers().pool();
        this.frameHeight = frameHeight;
        final Resources resources = services.resources();
        final MemoryFiles kept = new MemoryFiles(resources);
        files = new Resources(kept);
        final ViewSize drawn = play.getView(0).getLargestDrawn();
        final PassageOrigin origin = new PassageOrigin(play.getStage().getLevel(),
                                                       play.getStage().getDifficulty().levels(),
                                                       play.getStage().getParts().groups());
        read = AsyncLoading.submit(workers, inbox, () ->
        {
            final PassageStage next = new PassageStage(resources, kept, story, stage, origin, drawn, frameHeight);
            sounds.keep(PlaySetup.getMusic(next.getFile()));
            return next;
        }, next -> next);
    }

    /**
     * Run a step of the load: the work of the workers ended since the last one is received, and one piece at most is
     * given to the renderer.
     * 
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    void step()
    {
        inbox.deliverAll();
        switch (phase)
        {
            case READ -> stepRead();
            case LEVEL -> stepLevel();
            case IMAGES -> stepImages();
            case SHEETS -> stepSheets();
            case PICTURE -> stepPicture();
            default ->
            {
                // Nothing left
            }
        }
    }

    /**
     * Check a work of the workers.
     * 
     * @param state Its state.
     * @param handle The work.
     * @return {@code true} once ended.
     */
    private static boolean isEnded(AsyncState state, AsyncHandle<?> handle)
    {
        if (state == AsyncState.FAILED)
        {
            throw handle.getFailure();
        }
        return state == AsyncState.READY;
    }

    /**
     * Await the files, then start the level.
     */
    private void stepRead()
    {
        if (!isEnded(read.getState(), read))
        {
            return;
        }
        final PassageStage next = read.get();
        if (next.isPlain())
        {
            group = new SheetGroup(cache);
            final ResourceKey key = next.getFile().getLevel(next.getDifficulty());
            level = LevelPreload.start(new LevelLoader(files), key, cache, group, workers, inbox);
            phase = Phase.LEVEL;
        }
        else
        {
            phase = Phase.REFUSED;
        }
    }

    /**
     * Make one tileset or one map of the level, then start the actors.
     */
    private void stepLevel()
    {
        level.update();
        if (level.getState() == AsyncState.FAILED)
        {
            throw level.getFailure();
        }
        if (level.getState() == AsyncState.READY)
        {
            final PassageStage next = read.get();
            setup = new PictureSetup(next.getParts(),
                                     next.getFolder(),
                                     level.getMaps().getLayers().getMap(StageLevel.GROUND),
                                     next.getRegisters(),
                                     next.getFile().rules().heroLine());
            actors = new ActorSprites(files,
                                      cache,
                                      group,
                                      play.getActors(),
                                      textures,
                                      setup,
                                      next.getTileset());
            images = next.getImages().iterator();
            sheets = ActorSprites.getSheets(next.getSet(), StageFile.ROLES).iterator();
            nextImage();
        }
    }

    /**
     * Ask a worker for the next picture of a sheet, or go on with the sheets.
     */
    private void nextImage()
    {
        if (images.hasNext())
        {
            image = cache.loadAsync(images.next(), workers, inbox);
            phase = Phase.IMAGES;
        }
        else
        {
            image = null;
            phase = Phase.SHEETS;
        }
    }

    /**
     * Receive the picture of a sheet, given to the renderer when it is received, and ask for the next one.
     */
    private void stepImages()
    {
        if (isEnded(image.getState(), image))
        {
            held.add(image.get());
            nextImage();
        }
    }

    /**
     * Make one piece of a sheet of the actors.
     */
    private void stepSheets()
    {
        boolean made = false;
        while (!made && (sheet != null || sheets.hasNext()))
        {
            if (sheet == null)
            {
                sheet = sheets.next();
            }
            made = actors.make(sheet);
            if (!made)
            {
                sheet = null;
            }
        }
        if (!made)
        {
            releaseHeld();
            phase = Phase.PICTURE;
        }
    }

    /**
     * Give one piece of the picture to the renderer, the colours of the hero in the water last.
     */
    private void stepPicture()
    {
        final PassageStage next = read.get();
        if (next.getTextures().make(textures))
        {
            return;
        }
        final PlayerView view = play.getView(0);
        if (next.getParts().water() != null)
        {
            water = drawing.createWater(next.getParts().water().fade());
        }
        picture = new PassagePicture(new StagePicture(setup,
                                                      view,
                                                      play.getCamera(0),
                                                      frameHeight,
                                                      textures,
                                                      view.getPictureOptions(),
                                                      WaterLine.get(play.getActors()),
                                                      next.getTextures()),
                                     actors,
                                     water);
        phase = Phase.READY;
    }

    /**
     * Release the pictures held: their sheets hold them now.
     */
    private void releaseHeld()
    {
        held.forEach(Image::release);
        held.clear();
    }

    /**
     * Tell if the files are read, so that the stage is known.
     * 
     * @return {@code true} once read.
     */
    boolean isRead()
    {
        return phase != Phase.READ;
    }

    /**
     * Tell if the stage cannot be started by a passage ({@link PassageStage#isPlain()}).
     * 
     * @return {@code true} if it must be loaded as any other.
     */
    boolean isRefused()
    {
        return phase == Phase.REFUSED;
    }

    /**
     * Tell if the stage can be played at once.
     * 
     * @return {@code true} once everything is made.
     */
    boolean isReady()
    {
        return phase == Phase.READY;
    }

    /**
     * Take what was made: it belongs to the caller from now on.
     * 
     * @return This.
     * @throws IllegalStateException If the load is not ended.
     */
    PassageLoad take()
    {
        if (!isReady())
        {
            throw new IllegalStateException("The next stage is not loaded: " + phase);
        }
        taken = true;
        return this;
    }

    /**
     * Get the files of the stage.
     * 
     * @return The files, once read.
     */
    PassageStage getStage()
    {
        return read.get();
    }

    /**
     * Get the maps of the level.
     * 
     * @return The maps, once ready.
     */
    LevelMaps getMaps()
    {
        return level.getMaps();
    }

    /**
     * Get the sheets of the stage.
     * 
     * @return The sheets, once ready.
     */
    SheetGroup getGroup()
    {
        return group;
    }

    /**
     * Get the drawing.
     * 
     * @return The drawing, once ready.
     */
    PassagePicture getPicture()
    {
        return picture;
    }

    @Override
    public void close()
    {
        if (taken)
        {
            return;
        }
        taken = true;
        if (image != null)
        {
            image.cancel();
        }
        releaseHeld();
        if (water != null)
        {
            water.close();
        }
        if (actors != null)
        {
            actors.close();
        }
        if (read.getState() == AsyncState.READY)
        {
            read.get().getTextures().takeReleases(textures).forEach(Runnable::run);
        }
        else
        {
            read.cancel();
        }
        closeLevel();
    }

    /**
     * Close the level and its sheets, made or not.
     */
    private void closeLevel()
    {
        if (level != null)
        {
            if (level.getState() == AsyncState.READY)
            {
                level.getMaps().getLayers().close();
            }
            else
            {
                level.cancel();
            }
        }
        if (group != null)
        {
            group.release();
        }
    }
}
