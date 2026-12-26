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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A stage loaded in the play scene: its pictures, its {@link StagePlay} and its {@link PlayDrawing}. Call
 * {@link #close()} when another stage is loaded or the scene ends.
 */
final class PlayStage implements AutoCloseable
{
    /** The sheets kept for the whole play: those of the heroes and of the debug view. */
    private final SheetGroup group;
    /** The sheets of the stage: its tilesets and its actors. */
    private SheetGroup sheets;
    /** What a stage left still holds, released one handle a step. */
    private final Deque<Runnable> releases = new ArrayDeque<>();
    /** The pictures of the stage. */
    private final ImageCache cache;
    /** The play. */
    private final StagePlay play;
    /** The drawing. */
    private final PlayDrawing drawing;
    /** The passage to the next stage without interruption, {@code null} for none. */
    private PassageRun passage;
    /** The hints of the stage shown to the players. */
    private final TrainingHints hints;
    /** The drawing of the hints, {@code null} for a stage without hint. */
    private final TrainingDrawing hintDrawing;

    /**
     * Load a stage.
     * 
     * @param services The services of the launcher.
     * @param start How the stage starts.
     * @param players The players.
     * @param views The view of each player, or one that all of them share.
     * @param size The size of the frame.
     */
    PlayStage(PlayServices services, StageStart start, List<Player> players, List<PlayerView> views, ViewSize size)
    {
        this(services, start, players, views, size, PlayShown.EVERY);
    }

    /**
     * Load a stage and draw one of its views only.
     * 
     * @param services The services of the launcher.
     * @param start How the stage starts.
     * @param players The players.
     * @param views The view of each player, or one that all of them share.
     * @param size The size of the frame.
     * @param own The only view drawn, {@link PlayShown#EVERY} for all of them.
     */
    PlayStage(PlayServices services,
              StageStart start,
              List<Player> players,
              List<PlayerView> views,
              ViewSize size,
              int own)
    {
        super();

        cache = new ImageCache(services.resources(), services.textures());
        group = new SheetGroup(cache);
        sheets = new SheetGroup(cache);
        play = new StagePlay(services.resources(), sheets, start, players, views, services.strings());
        play.getShown().setOwn(own);
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final Hero hero = play.getHeroes().get(play.getHero(player));
            hero.getAssist().setEnabled(services.assistedJump());
            hero.getStick().setJumpWithUp(services.jumpWithUp());
            play.getPanel(player).setSwordVisible(services.swordLevel());
        }
        for (final PlayerView view : views)
        {
            view.setPictureOptions(services.pictureOptions());
        }
        drawing = new PlayDrawing(play,
                                  services.resources(),
                                  cache,
                                  group,
                                  sheets,
                                  services.textures(),
                                  getFrameHeight(views, size));
        hints = TrainingHints.of(play);
        hintDrawing = play.getStage().getFile().hints().isEmpty() ? null
                                                                  : new TrainingDrawing(play, hints, services, cache);
    }

    /**
     * Get the greatest height of the frame: the one of the largest size of a view (docs/remake/views.md, "Zoom").
     * 
     * @param views The view of each player.
     * @param size The size of the frame.
     * @return The height, pixels.
     */
    static int getFrameHeight(List<PlayerView> views, ViewSize size)
    {
        return Math.max(size.height(), views.get(0).getLargest().height());
    }

    /**
     * Get the images of the scene.
     * 
     * @return The images.
     */
    ImageCache getCache()
    {
        return cache;
    }

    /**
     * Prepare the passage of the stage played to the stage it meets, if any.
     * 
     * @param services The services of the launcher.
     * @param run The game of the story, {@code null} for a stage alone.
     * @param sounds The sounds of the play.
     * @param frameHeight The height of the logical frame.
     */
    void startPassage(PlayServices services, StoryRun run, Sounds sounds, int frameHeight)
    {
        passage = PassageRun.create(services, run, this, sounds, frameHeight);
    }

    /**
     * Get the passage to the next stage.
     * 
     * @return The passage, {@code null} if the stage has none.
     */
    PassageRun getPassage()
    {
        return passage;
    }

    /**
     * Run a step of the passage: release one handle of the stage left, else go on with the load of the next one.
     */
    void stepPassage()
    {
        if (!release() && passage != null)
        {
            passage.step();
        }
    }

    /**
     * Pass to the next stage without interruption when the exit taken leads to it: the progress is written as at any
     * end of a stage, then the play goes on in the next stage. The play waits, its last picture shown, while that stage
     * is not loaded.
     * 
     * @param exit The exit taken, {@code null} for none.
     * @param save Follows the link and writes the progress, before the change.
     * @return {@code true} if the stage does not end as any other.
     */
    boolean pass(LevelExit exit, Consumer<StoryLink> save)
    {
        if (passage == null || exit == null)
        {
            return false;
        }
        final boolean awaited = passage.isAwaited(exit);
        final boolean crossed = !awaited && passage.isCrossed(exit);
        if (crossed)
        {
            save.accept(passage.getLink());
            passage = passage.cross();
        }
        return awaited || crossed;
    }

    /**
     * Go on in the next stage, in the same play, between two steps: what the stage left holds is released later, one
     * handle a step ({@link #release()}).
     * 
     * @param next The next stage, taken from its load.
     */
    void change(PassageLoad next)
    {
        final Set<ResourceKey> left = new LinkedHashSet<>(drawing.getActorSheets());
        for (final TileMap map : play.getStage().getMaps())
        {
            left.add(map.getTileset().getSheet().getId());
        }
        final PlayerView view = play.getView(0);
        final int column = view.getPixelLeft(1.0);
        final int line = play.getStage().getHeightPixels() - view.getPixelTop(1.0);
        final List<LevelMaps> maps = play.getRules().change(next.getStage(), next.getMaps());
        releases.addAll(drawing.change(next.getPicture(),
                                       column - view.getPixelLeft(1.0),
                                       line - play.getStage().getHeightPixels() + view.getPixelTop(1.0)));
        for (final LevelMaps closed : maps)
        {
            releases.add(closed.getLayers()::close);
        }
        // Each picture is held on its own, so that the group leaves in one step and its pictures one by one.
        for (final ResourceKey sheet : left)
        {
            final Image image = sheets.get(sheet).getImage();
            releases.add(cache.acquire(image.getKey(), image.getDiscriminator())::release);
        }
        sheets.release();
        sheets = next.getGroup();
    }

    /**
     * Release one handle of what a stage left holds.
     * 
     * @return {@code true} if one was released, {@code false} if nothing is left.
     */
    boolean release()
    {
        final Runnable next = releases.poll();
        if (next == null)
        {
            return false;
        }
        next.run();
        return true;
    }

    /**
     * Get the sheets kept for the whole play.
     * 
     * @return The sheets.
     */
    SheetGroup getGroup()
    {
        return group;
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    StagePlay getPlay()
    {
        return play;
    }

    /**
     * Get the drawing.
     * 
     * @return The drawing.
     */
    PlayDrawing getDrawing()
    {
        return drawing;
    }

    /**
     * Follow a step of the play: the effects of the pictures, then the hint of each player. What the picture of a stage
     * left still held is released from the end of the slide of the colours on.
     */
    void step()
    {
        drawing.step();
        releases.addAll(drawing.takeLeft());
        hints.step();
    }

    /**
     * Draw the stage in the views of the players, then its hints.
     * 
     * @param frame The frame.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame, double alpha)
    {
        drawing.render(frame, alpha);
        if (hintDrawing != null)
        {
            hintDrawing.render(frame);
        }
    }

    @Override
    public void close()
    {
        if (passage != null)
        {
            passage.close();
            passage = null;
        }
        if (hintDrawing != null)
        {
            hintDrawing.close();
        }
        drawing.close();
        play.close();
        releases.forEach(Runnable::run);
        releases.clear();
        sheets.release();
        group.release();
    }
}
