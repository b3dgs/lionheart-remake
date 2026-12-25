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

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelChange;
import com.b3dgs.lionengine.composition.level.LevelOffset;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.MemoryFiles;
import com.b3dgs.lionheart.stage.BossLinks;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.ActorSprites;
import com.b3dgs.lionheart.view.PictureSetup;
import com.b3dgs.lionheart.view.StageTextures;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The files of a stage read and decoded by a worker while the stage before it is played (docs/remake/passage.md,
 * "Preload"): nothing of it touches the play nor the renderer. The maps of its level are made apart, by the engine.
 */
final class PassageStage
{
    /** Member of a sheet or tileset file: its picture. */
    private static final String IMAGE = "image";

    /** The stage file. */
    private final StageFile file;
    /** The difficulty played. */
    private final StageDifficulty difficulty;
    /** The theme. */
    private final ThemeParts parts;
    /** The level, the differences of the difficulty applied. */
    private final Level level;
    /** The placement, {@code null} for none. */
    private final PlacementFile objects;
    /** The kinds of its actors. */
    private final ActorSet set;
    /** The tileset of the ground. */
    private final ResourceKey tileset;
    /** The registers its tileset was drawn with. */
    private final int[] registers;
    /** What its picture gives to the renderer. */
    private final StageTextures textures;
    /** The pictures of the sheets of its actors. */
    private final List<ResourceKey> images = new ArrayList<>();
    /** The place of its level in the one left, by the exit that leads to it. */
    private final Map<LevelExit, LevelOffset> seams = new HashMap<>();
    /** {@code true} if the stage has none of the rules a passage does not start. */
    private final boolean plain;

    /**
     * Read a stage. Called on a worker.
     * 
     * @param resources The resources of the game.
     * @param files Keeps the files that the steps of the play open again.
     * @param story The story played.
     * @param stage The key of the stage file.
     * @param from The stage played until then: its level and the version of the levels of the difficulty.
     * @param drawn The size of the view with its guard columns.
     * @param frameHeight The height of the logical frame.
     * @throws ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    PassageStage(Resources resources,
                 MemoryFiles files,
                 StoryFile story,
                 ResourceKey stage,
                 PassageOrigin from,
                 ViewSize drawn,
                 int frameHeight)
    {
        super();

        file = StageFile.load(resources, stage);
        difficulty = file.getDifficultyOrFirst(from.levels());
        parts = ThemeParts.load(resources, file.theme());
        level = file.loadLevel(resources, difficulty);
        if (difficulty.differences() != null)
        {
            files.keep(file.getLevel(difficulty), level);
        }
        objects = file.loadPlacement(resources, difficulty);
        final ActorCatalog catalog = new ActorCatalog();
        set = ActorSet.load(resources,
                            StageActors.existing(resources, file.actors()),
                            StageActors.existing(resources, file.objects()),
                            catalog::getFactory);
        for (final ResourceKey sheet : ActorSprites.getSheets(set, StageFile.ROLES))
        {
            images.add(getImage(files, sheet));
        }
        tileset = getTileset(level);
        registers = PictureSetup.getTileRegisters(resources, tileset);
        textures = new StageTextures(parts,
                                     getFolder(),
                                     decode(resources, getImage(files, tileset)),
                                     registers,
                                     drawn,
                                     frameHeight,
                                     key -> decode(resources, key),
                                     from.groups());
        findSeams(from.level());
        final boolean walked = !file.rules().ride() && Mount.findKind(set) == null && !hasBoss(story, stage);
        plain = walked && file.hints().isEmpty() && file.change() == null;
    }

    /**
     * Tell if the stage has rules of a boss part ({@link BossSwitch}).
     * 
     * @param story The story played.
     * @param stage The key of the stage file.
     * @return {@code true} if it has.
     */
    private boolean hasBoss(StoryFile story, ResourceKey stage)
    {
        final boolean linked = BossLinks.getBossPart(story, stage) != null || BossLinks.getReturn(story, stage) != null;
        return linked || BossPoints.hasInPlacePoint(objects) || BossPoints.hasWholeFight(set);
    }

    /**
     * Find the exits of the level left that lead to this one, and where this one is then in the level left: the entry
     * named by the exit on its bottom left corner.
     * 
     * @param left The level left.
     */
    private void findSeams(Level left)
    {
        for (final LevelLayer layer : left.layers())
        {
            if (layer instanceof final ObjectLayer places)
            {
                places.exits().forEach(this::findSeam);
            }
        }
    }

    /**
     * Keep the place of this level at an exit that leads to it.
     * 
     * @param exit The exit.
     */
    private void findSeam(LevelExit exit)
    {
        if (file.level().equals(exit.level()) || file.getLevel(difficulty).equals(exit.level()))
        {
            seams.put(exit, LevelChange.seamless(exit, level));
        }
    }

    /**
     * Get the place of this stage in the one left when an exit is taken.
     * 
     * @param exit The exit.
     * @return The place, {@code null} for an exit that leads elsewhere.
     */
    LevelOffset getSeam(LevelExit exit)
    {
        return seams.get(exit);
    }

    /**
     * Get the picture of a sheet or tileset file, which is kept.
     * 
     * @param files Keeps the file.
     * @param key The key of the file.
     * @return The key of its picture.
     */
    private static ResourceKey getImage(MemoryFiles files, ResourceKey key)
    {
        return new ResourceKey(new JsonReader().read(files.keep(key), key.path()).asObject().get(IMAGE).asString());
    }

    /**
     * Decode a picture.
     * 
     * @param resources The resources of the game.
     * @param key The key of the picture.
     * @return Its pixels.
     * @throws ResourceException If it cannot be read.
     */
    private static PixelBuffer decode(Resources resources, ResourceKey key)
    {
        try (InputStream input = resources.open(key))
        {
            return new PngDecoder().decode(input);
        }
        catch (final IOException exception)
        {
            throw new ResourceException(key, ResourceException.Reason.INACCESSIBLE, exception);
        }
    }

    /**
     * Get the tileset of the ground of a level.
     * 
     * @param level The level.
     * @return The key of the tileset.
     * @throws IllegalArgumentException If the level has no tile layer {@value StageLevel#GROUND}.
     */
    static ResourceKey getTileset(Level level)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final TileLayer tiles && StageLevel.GROUND.equals(tiles.name()))
            {
                return tiles.tileset();
            }
        }
        throw new IllegalArgumentException("No tile layer " + StageLevel.GROUND);
    }

    /**
     * Tell if a passage can start the stage: no ride, no flight, no hint, no other theme in a part of it, no boss part
     * nor fight of a boss, no way back of a secret stage.
     * 
     * @return {@code true} if it can.
     */
    boolean isPlain()
    {
        return plain;
    }

    /**
     * Get the stage file.
     * 
     * @return The stage file.
     */
    StageFile getFile()
    {
        return file;
    }

    /**
     * Get the difficulty played.
     * 
     * @return The difficulty.
     */
    StageDifficulty getDifficulty()
    {
        return difficulty;
    }

    /**
     * Get the theme.
     * 
     * @return The theme.
     */
    ThemeParts getParts()
    {
        return parts;
    }

    /**
     * Get the folder of the pictures of the theme.
     * 
     * @return The folder, with its final {@code /}.
     */
    String getFolder()
    {
        return getFolder(file.theme());
    }

    /**
     * Get the folder of the pictures of a theme: the one of its file.
     * 
     * @param theme The key of the theme file.
     * @return The folder, with its final {@code /}.
     */
    static String getFolder(ResourceKey theme)
    {
        return theme.path().substring(0, theme.path().lastIndexOf('/') + 1);
    }

    /**
     * Get the level.
     * 
     * @return The level, the differences of the difficulty applied.
     */
    Level getLevel()
    {
        return level;
    }

    /**
     * Get the placement.
     * 
     * @return The placement, {@code null} for none.
     */
    PlacementFile getObjects()
    {
        return objects;
    }

    /**
     * Get the kinds of the actors.
     * 
     * @return The kinds.
     */
    ActorSet getSet()
    {
        return set;
    }

    /**
     * Get the tileset of the ground.
     * 
     * @return The key of the tileset.
     */
    ResourceKey getTileset()
    {
        return tileset;
    }

    /**
     * Get the registers the tileset was drawn with.
     * 
     * @return The colours, not to be changed.
     */
    int[] getRegisters()
    {
        return registers;
    }

    /**
     * Get what the picture gives to the renderer.
     * 
     * @return The textures, none given yet.
     */
    StageTextures getTextures()
    {
        return textures;
    }

    /**
     * Get the pictures of the sheets of the actors.
     * 
     * @return The keys of the pictures, in the order of the sheets.
     */
    List<ResourceKey> getImages()
    {
        return images;
    }
}
