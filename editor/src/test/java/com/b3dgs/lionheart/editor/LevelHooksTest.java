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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.editor.LevelData;
import com.b3dgs.lionengine.editor.LevelPen;
import com.b3dgs.lionengine.editor.LevelShown;
import com.b3dgs.lionengine.editor.ObjectSprite;
import com.b3dgs.lionengine.editor.PlayStart;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.view.ViewSize;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.render.CommandBuffer;

/**
 * Test the level hooks of the editor launcher (engine ADR-0445, ADR-0446, ADR-0449) on the data of the game: the stage
 * beside a level found for its own level and for the level of a difficulty; the placements of 1-1 drawn (the default
 * frame of its type under each record with a sheet, an area and a start per record, the paths of its linear platforms), read once while the resources are the same; nothing drawn
 * for a level without a stage; play from the cursor prepared for a stage, refused without one.
 */
final class LevelHooksTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** The level of the stage 1-1. */
    private static final ResourceKey LEVEL_1_1 = new ResourceKey("worlds/world-1/levels/1-1/level.json");
    /** The level of the stage 1-1 in its hard version. */
    private static final ResourceKey HARD_1_1 = new ResourceKey("worlds/world-1/levels/1-1/hard/level.json");
    /** The stage 1-1. */
    private static final ResourceKey STAGE_1_1 = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** A level without a stage beside it. */
    private static final ResourceKey ALONE = new ResourceKey("worlds/world-1/theme/1-1.json");
    /** A level model, unused by the drawing of the placements. */
    private static final Level LEVEL = new Level(1, 1, 1.0, List.of(), null, null);

    /**
     * A pen that counts what is drawn.
     */
    private static final class CountingPen implements LevelPen
    {
        /** The calls, by kind. */
        private final List<String> calls = new ArrayList<>();
        /** The color of the next drawing. */
        private int color;

        /**
         * Count the calls of a kind drawn in a color.
         * 
         * @param kind The kind: line, rectangle, circle or text.
         * @param argb The color.
         * @return The number of calls.
         */
        long count(String kind, int argb)
        {
            final String key = kind + " " + Integer.toHexString(argb);
            return calls.stream().filter(key::equals).count();
        }

        @Override
        public void setColor(int argb)
        {
            color = argb;
        }

        @Override
        public void line(double x1, double y1, double x2, double y2)
        {
            calls.add("line " + Integer.toHexString(color));
        }

        @Override
        public void rectangle(double x, double y, double width, double height)
        {
            calls.add("rectangle " + Integer.toHexString(color));
        }

        @Override
        public void fillRectangle(double x, double y, double width, double height)
        {
            calls.add("fill " + Integer.toHexString(color));
        }

        @Override
        public void circle(double x, double y, double radius)
        {
            calls.add("circle " + Integer.toHexString(color));
        }

        @Override
        public void text(String text, double x, double y)
        {
            calls.add("text " + Integer.toHexString(color));
        }

        @Override
        public void sprite(ObjectSprite sprite, int frame, double x, double y, boolean mirror)
        {
            calls.add("sprite " + sprite.sheet().path() + " " + sprite.animation() + " " + frame + " " + mirror);
        }

        @Override
        public void tile(ResourceKey tileset, int tile, double x, double y)
        {
            calls.add("tile " + tileset.path() + " " + tile);
        }

        /**
         * Get the sprite calls.
         * 
         * @return The sprite calls, in their order: the sheet, the animation, the frame and the mirror.
         */
        List<String> sprites()
        {
            return calls.stream().filter(call -> call.startsWith("sprite ")).toList();
        }

        /**
         * Check that each sprite is drawn under the data of its record: right before the area of the record.
         * 
         * @return {@code true} if each sprite call is followed by the color of the areas and an area.
         */
        boolean spritesFirst()
        {
            final String area = "rectangle " + Integer.toHexString(PlacementDrawing.AREA);
            for (int i = 0; i < calls.size(); i++)
            {
                if (calls.get(i).startsWith("sprite ") && (i + 1 >= calls.size() || !area.equals(calls.get(i + 1))))
                {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * Create the resources of the data of the game.
     * 
     * @return The resources.
     */
    private static Resources resources()
    {
        return new Resources(new FileProvider(DATA));
    }

    /**
     * Test the stage of a level: 1-1 for its level and for its hard level, its placement beside each; none for a file
     * without a stage beside it.
     */
    @Test
    void testStage()
    {
        final Resources resources = resources();
        final LevelStage stage = LevelStage.find(resources, LEVEL_1_1);
        assertNotNull(stage);
        assertEquals(STAGE_1_1, stage.key());
        assertNull(stage.difficulty());
        assertEquals("worlds/world-1/levels/1-1/placement.json", stage.placement().path());

        final LevelStage hard = LevelStage.find(resources, HARD_1_1);
        assertNotNull(hard, "the stage in the folder above the hard level");
        assertEquals(STAGE_1_1, hard.key());
        assertEquals("hard", hard.difficulty().levels());
        assertEquals("worlds/world-1/levels/1-1/hard/placement.json", hard.placement().path());
        assertNull(LevelStage.find(resources, ALONE));
        assertEquals("eater", PlacementDrawing.getName(new ResourceKey("worlds/swamp/sprites/eater-type.json")));
        assertEquals("plain.json", PlacementDrawing.getName(new ResourceKey("plain.json")));
    }

    /**
     * Test the drawing of the placements of 1-1: one sprite per record whose type has a sheet, under its data, with the
     * default frame of the type, never mirrored; an area per record, a start per record with an object, a path for each
     * linear platform; the same records while the resources are the same; nothing for a level without a stage.
     */
    @Test
    void testDrawing()
    {
        final Resources resources = resources();
        final PlacementDrawing drawing = new PlacementDrawing();
        final CountingPen pen = new CountingPen();
        drawing.draw(new LevelShown(LEVEL_1_1, resources, LEVEL, null), pen);
        final List<Placed> records = drawing.getRecords();
        assertTrue(records.size() > 100, () -> String.valueOf(records.size()));
        assertEquals(records.size(), pen.count("rectangle", PlacementDrawing.AREA));
        final long objects = records.stream().filter(placed -> placed.getType() != Placed.NO_TYPE).count();
        assertEquals(objects, pen.count("circle", PlacementDrawing.START));
        assertEquals(objects, pen.count("text", PlacementDrawing.START));
        final long platforms = records.stream()
                                      .filter(placed -> placed.getType() == PlatformRegistry.PATH_PLATFORM)
                                      .count();
        assertTrue(platforms > 0);
        assertTrue(pen.count("line", PlacementDrawing.PATH) >= platforms, "a leg at least per platform");

        final StageFile stage = LevelStage.find(resources, LEVEL_1_1).file();
        final List<String> expected = new ArrayList<>();
        for (final Placed placed : records)
        {
            final ResourceKey type = stage.actors().get(Integer.valueOf(placed.getEnemy()));
            if (placed.getType() != Placed.NO_TYPE && type != null && resources.exists(type))
            {
                final ActorFrame frame = ActorFrame.load(resources, type);
                expected.add("sprite " + frame.sprite().sheet().path() + " " + frame.sprite().animation() + " "
                             + frame.frame() + " false");
            }
        }
        assertTrue(expected.size() > 100, () -> String.valueOf(expected.size()));
        assertEquals(expected, pen.sprites(), "one sprite per record with a sheet, in the order of the records");
        assertTrue(pen.spritesFirst(), "each sprite under the area of its record");

        drawing.draw(new LevelShown(LEVEL_1_1, resources, LEVEL, null), new CountingPen());
        assertSame(records, drawing.getRecords(), "read once while the resources are the same");

        final CountingPen none = new CountingPen();
        drawing.draw(new LevelShown(ALONE, resources, LEVEL, null), none);
        assertTrue(drawing.getRecords().isEmpty());
        assertEquals(0, none.count("rectangle", PlacementDrawing.AREA));
    }

    /**
     * Test play from the cursor: a window prepared for the stage beside the level; refused without a stage; the window
     * of the original frame three times; the hooks given by the launcher.
     */
    @Test
    void testPlayFrom()
    {
        final Resources resources = resources();
        final PlayWindow window = CursorPlay.prepare(new PlayStart(LEVEL_1_1, resources, 10.5, 2.0));
        assertEquals(STAGE_1_1, window.getStage().key());
        final PlayStart alone = new PlayStart(ALONE, resources, 0.0, 0.0);
        final IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                                                              () -> CursorPlay.prepare(alone));
        assertEquals(CursorPlay.NO_STAGE + ALONE.path(), refused.getMessage());
        assertEquals(ScreenMode.WINDOWED, CursorPlay.request().screenMode());
        assertEquals(Game.frameOriginal().width() * CursorPlay.SCALE, CursorPlay.request().windowSize().width());

        final LevelData levels = EditorLauncher.createRegistry(new Editor()).getLevels();
        assertEquals(1, levels.getDrawings().size());
        assertTrue(levels.getDrawings().get(0) instanceof PlacementDrawing);
        assertTrue(levels.getPlayFrom() instanceof CursorPlay);
    }

    /**
     * Test a play from the cursor on the level of a difficulty: its own version is played, not the normal one.
     */
    @Test
    void testPlayFromHard()
    {
        assertEquals("hard", play(HARD_1_1));
        assertEquals("normal", play(LEVEL_1_1));
    }

    /**
     * Enter the scene of a play from the cursor on a level, without a window.
     * 
     * @param level The level edited.
     * @return The version of the levels played.
     */
    private static String play(ResourceKey level)
    {
        final Resources resources = Game.createResources();
        final ViewSize size = Game.frameOriginal();
        final CursorScene scene = new CursorScene(new PlayStart(level, resources, 10.5, 2.0),
                                                  LevelStage.find(resources, level),
                                                  new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY),
                                                  size,
                                                  Actions.createPlayers(Game.PLAYERS),
                                                  new RecordingBackend());
        scene.update(1.0 / Scale.RATE);
        try
        {
            return scene.getPlay().getStage().getDifficulty().levels();
        }
        finally
        {
            scene.exit();
        }
    }
}
