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
package com.b3dgs.lionheart.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.composition.level.LevelChange;
import com.b3dgs.lionengine.composition.level.LevelOffset;
import com.b3dgs.lionengine.editor.DataFile;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.stage.SeamLinks;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryStage;

/**
 * The check of the stages of a story that meet (docs/remake/passage.md, "The two stages"): the edges of two stages
 * joined by a link without interruption ({@link SeamLinks}) have the same cells over the widest view around the exit,
 * so that the change of the stage is not seen on the ground. The first cell that differs is named. Story files that
 * fail it are refused by {@code validate} and in the problems of the editor ({@link #check(DataFile)});
 * {@link StageChecks#main(String[])} lists them too.
 */
public final class SeamChecks
{
    /**
     * Fewest common columns before the seam of two stages that meet: at the seam the widest view, 426 pixels, starts
     * 211 pixels before the middle of the hero at most, and 8 guard columns are drawn before it.
     */
    public static final int SEAM_LEFT = 14;
    /** Fewest common columns from the seam on: the view ends 247 pixels after the hero at most, and 8 guard columns. */
    public static final int SEAM_RIGHT = 16;
    /** The first cell that differs, its column and row in the first level, then in the second one. */
    private static final String CELL = "Cell %d %d differs from %d %d";

    /**
     * Check a story file for the editor: it is read, and the stages joined by a link without interruption meet.
     * 
     * @param file The file.
     * @throws DefinitionException If the file is refused or two stages do not meet, with the first cell that differs.
     */
    public static void check(DataFile file)
    {
        final List<String> refusals = seams(file.resources(), StoryFile.read(file.root()));
        if (!refusals.isEmpty())
        {
            throw new DefinitionException(refusals.get(0), file.source(), DefinitionException.UNKNOWN,
                                          DefinitionException.UNKNOWN, "$");
        }
    }

    /**
     * Tell if a file is a story file.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return {@code true} if its format is the one of a story.
     */
    static boolean isStory(Resources resources, ResourceKey key)
    {
        final JsonObject root = DataFiles.read(resources, key).asObject();
        return StoryFile.FORMAT.equals(root.get(Configuration.FORMAT).asString());
    }

    /**
     * Compare the edges of the stages of a story file ({@link #seams(Resources, StoryFile)}).
     * 
     * @param resources The resources of the game.
     * @param key The key of the story file.
     * @return What refuses them to meet, empty if they all do.
     */
    static List<String> seams(Resources resources, ResourceKey key)
    {
        return seams(resources, StoryFile.load(resources, key));
    }

    /**
     * Compare the edges of the stages of a story joined by a link without interruption, in each version of the levels
     * (docs/remake/passage.md, "The two stages").
     * 
     * @param resources The resources of the game.
     * @param story The story.
     * @return What refuses them to meet, empty if they all do.
     */
    public static List<String> seams(Resources resources, StoryFile story)
    {
        final List<String> refusals = new ArrayList<>();
        for (final StoryStage stage : story.stages())
        {
            final StoryLink link = SeamLinks.getSeam(story, stage);
            if (link != null)
            {
                compareStages(resources, stage.stage(), story.getStage(link.to()).stage(), refusals);
            }
        }
        return refusals;
    }

    /**
     * Compare the edges of two stages in each version of the levels of the first one. Stages that do not exist are
     * skipped: the examples of the formats name stages they do not hold.
     * 
     * @param resources The resources of the game.
     * @param first The stage left.
     * @param second The next stage.
     * @param refusals What refuses them to meet, filled.
     */
    private static void compareStages(Resources resources, ResourceKey first, ResourceKey second, List<String> refusals)
    {
        if (!resources.exists(first) || !resources.exists(second))
        {
            return;
        }
        final StageFile from = StageFile.load(resources, first);
        final StageFile to = StageFile.load(resources, second);
        for (final StageDifficulty difficulty : from.difficulties())
        {
            final StageDifficulty next = to.getDifficultyOrFirst(difficulty.levels());
            final String refusal = compareEdges(from.loadLevel(resources, difficulty),
                                                to.loadLevel(resources, next),
                                                to.getLevel(next));
            if (refusal != null)
            {
                refusals.add(first.path() + ", " + difficulty.levels() + ": " + refusal);
            }
        }
    }

    /**
     * Compare the cells of two levels around the exit of the first that leads to the second: every cell both have, at
     * least {@link #SEAM_LEFT} columns before the exit and {@link #SEAM_RIGHT} from it on.
     * 
     * @param from The level left.
     * @param to The next level.
     * @param key The key of the next level.
     * @return What refuses them to meet, {@code null} if they do.
     */
    public static String compareEdges(Level from, Level to, ResourceKey key)
    {
        final LevelExit exit = findExit(from, key);
        final String refusal;
        if (exit == null)
        {
            refusal = "No exit to " + key.path();
        }
        else
        {
            refusal = compareAt(from, to, LevelChange.seamless(exit, to), (int) Math.floor(exit.area().x()));
        }
        return refusal;
    }

    /**
     * Compare the cells of two levels, the second one placed in the first.
     * 
     * @param from The level left.
     * @param to The next level.
     * @param offset The place of the next level in the first one.
     * @param seam The column of the exit in the first level.
     * @return What refuses them to meet, {@code null} if they do.
     */
    private static String compareAt(Level from, Level to, LevelOffset offset, int seam)
    {
        final int columns = (int) Math.round(offset.x());
        final TileLayer left = BrushMeasure.ground(from);
        final TileLayer right = BrushMeasure.ground(to);
        final int end = Math.min(left.width(), columns + right.width());
        final String refusal;
        if (Double.compare(columns, offset.x()) != 0 || Double.compare(0.0, Math.abs(offset.y())) != 0)
        {
            refusal = "The entry is not on whole cells at the height of the exit: " + offset;
        }
        else if (seam - Math.max(0, columns) < SEAM_LEFT || end - seam < SEAM_RIGHT)
        {
            refusal = "Too few common columns around the exit: " + (end - Math.max(0, columns));
        }
        else if (!left.tileset().equals(right.tileset()) || left.height() != right.height())
        {
            refusal = "Another tileset or another height";
        }
        else
        {
            refusal = compareCells(left, right, columns, end);
        }
        return refusal;
    }

    /**
     * Compare the cells of two grounds.
     * 
     * @param left The first ground.
     * @param right The second ground.
     * @param from The first column of the second ground in the first one.
     * @param to The end of the common columns in the first one, excluded.
     * @return The first cell that differs, {@code null} if none does.
     */
    private static String compareCells(TileLayer left, TileLayer right, int from, int to)
    {
        for (int tx = from; tx < to; tx++)
        {
            for (int ty = 0; ty < left.height(); ty++)
            {
                final int other = tx - from;
                if (left.getTile(tx, ty) != right.getTile(other, ty)
                    || left.getOrientation(tx, ty) != right.getOrientation(other, ty)
                    || left.getMarks(tx, ty) != right.getMarks(other, ty))
                {
                    return String.format(Locale.ROOT, CELL, tx, ty, other, ty);
                }
            }
        }
        return null;
    }

    /**
     * Find the exit of a level to another one.
     * 
     * @param level The level.
     * @param to The key of the other level.
     * @return The exit, {@code null} for none.
     */
    private static LevelExit findExit(Level level, ResourceKey to)
    {
        for (final LevelLayer layer : level.layers())
        {
            final LevelExit found = layer instanceof final ObjectLayer objects ? findExit(objects, to) : null;
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    /**
     * Find the exit of a layer of objects to another level.
     * 
     * @param objects The layer.
     * @param to The key of the other level.
     * @return The exit, {@code null} for none.
     */
    private static LevelExit findExit(ObjectLayer objects, ResourceKey to)
    {
        for (final LevelExit exit : objects.exits())
        {
            if (to.equals(exit.level()))
            {
                return exit;
            }
        }
        return null;
    }

    /**
     * Private constructor.
     */
    private SeamChecks()
    {
        throw new UnsupportedOperationException();
    }
}
