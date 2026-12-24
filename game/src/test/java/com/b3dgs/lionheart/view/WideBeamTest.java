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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.weakpoint.HeadBeam;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test of {@link WideBeam}: the beam of the metal dragon across the view (docs/remake/views.md, "Beam of the metal
 * dragon").
 */
final class WideBeamTest
{
    /** A head far right of the screen: the beam at {@code screenX + 16}, its reach beyond any view. */
    private static final int FAR = 10_000;
    /** The guard columns of a view. */
    private static final int GUARD = 7;
    /** The sheet of the beam. */
    private static final ResourceKey SHEET = new ResourceKey("worlds/world-6/sprites/head-beam.json");

    /**
     * Check that the picture and its slices cover the view, to the head at most, each slice in the phase of the pattern.
     *
     * @param left The left of the picture in the drawing.
     * @param reach The reach of the beam.
     * @param viewLeft The left of the view in the drawing.
     * @param viewRight The right of the view in the drawing.
     */
    private static void assertCovered(long left, int reach, long viewLeft, long viewRight)
    {
        final long head = left + reach;
        final long[] slices = WideBeam.getSlices(left, reach, viewLeft, viewRight);
        final long right = Math.min(head, viewRight);
        for (long column = viewLeft; column < right; column++)
        {
            boolean covered = column >= left && column < left + WideBeam.WIDTH;
            for (int i = 0; i < slices.length && !covered; i += 2)
            {
                covered = column >= slices[i] && column < slices[i] + slices[i + 1];
            }
            assertTrue(covered, "column " + column + " covered");
        }
        for (int i = 0; i < slices.length; i += 2)
        {
            assertTrue(slices[i] + slices[i + 1] <= head, "never beyond the head");
            assertEquals(0L, Math.floorMod(slices[i] - WideBeam.FROM - left, WideBeam.PERIOD), "in the phase");
        }
    }

    /**
     * Test the view of the original, 280 wide: the picture at {@code screenX + 16} covers the screen from its column 24
     * or 20 to 280 after it, so nothing is added; with a head on the screen the beam ends at the head as in the
     * original.
     */
    @Test
    void testOriginal()
    {
        final int width = PlayerView.ORIGINAL_WIDTH;
        assertEquals(0, WideBeam.getSlices(-8L, FAR, 0L, width).length, "margin 24");
        assertEquals(0, WideBeam.getSlices(-4L, FAR, 0L, width).length, "margin 20");
        assertEquals(0, WideBeam.getSlices(-60L, WideBeam.WIDTH, 0L, width).length, "the head on the screen");
        assertEquals(0, WideBeam.getSlices(GUARD - 8L, FAR, GUARD, GUARD + width).length, "with guard columns");
    }

    /**
     * Test the base and the wide views: the beam covers the whole view, from its left edge to its right edge or to
     * the head.
     */
    @Test
    void testWider()
    {
        // Base 320: 21 columns left of the original, so the picture starts 13 inside the view.
        assertCovered(GUARD + 13L, FAR, GUARD, GUARD + 320L);
        // Wide 384 (55 left) and 426 (78 left).
        assertCovered(GUARD + 47L, FAR, GUARD, GUARD + 384L);
        assertCovered(GUARD + 70L, FAR, GUARD, GUARD + 426L);
        final long[] slices = WideBeam.getSlices(GUARD + 70L, FAR, GUARD, GUARD + 426L);
        assertEquals(4, slices.length, "one slice at each side");
        // The head inside the wide view, 12 columns right of the picture.
        assertCovered(GUARD + 70L, WideBeam.WIDTH + 12, GUARD, GUARD + 426L);
        final long[] head = WideBeam.getSlices(GUARD + 70L, WideBeam.WIDTH + 12, GUARD, GUARD + 426L);
        assertEquals(12L, head[head.length - 1], "cut at the head");
        // The head near: the beam starts left of the view and ends at the head, nothing added right.
        assertEquals(0, WideBeam.getSlices(-40L, WideBeam.WIDTH, 0L, 426L).length);
    }

    /**
     * Test the drawing in the wide view of 426 with the sheet of the game: a beam that has not stepped yet (its head
     * next to its picture) gets one slice of the middle of the same cell at its left, to the left of the view; another
     * actor gets none.
     */
    @Test
    void testDrawn()
    {
        final Resources resources = Game.createResources();
        final ImageCache cache = new ImageCache(resources, new RecordingBackend());
        final SheetGroup group = new SheetGroup(cache);
        final SpriteSheet sheet = new SheetLoader(resources).load(group, SHEET);
        final Sprite sprite = new Sprite(sheet, sheet.getImage());
        final CommandBuffer commands = new CommandBuffer(426, 240, 16);
        final int cell = 3;
        sprite.setFrame(cell);
        sprite.setLayer(1);
        sprite.render(commands, 70.0, 100.0);
        final RenderCommand picture = new RenderCommand();
        commands.readEntry(0, picture);
        final PlayerView view = new PlayerView(0, new ViewSize(426, 240));
        WideBeam.render(commands, new HeadBeam(), view, sprite, sheet, cell, 70L, 100L, CommandBuffer.NO_RASTER, 0);
        assertEquals(2, commands.size());
        final RenderCommand command = new RenderCommand();
        commands.readEntry(1, command);
        assertEquals(70.0F - WideBeam.SLICE, command.getX(), "left of the picture");
        assertTrue(command.getX() <= 0.0F, "to the left edge");
        assertEquals(100.0F, command.getY());
        assertEquals(WideBeam.SLICE, command.getSourceWidth());
        assertEquals(sheet.getCellHeight(cell), command.getSourceHeight());
        assertEquals(picture.getSourceX() + WideBeam.FROM, command.getSourceX(), "the middle of the same cell");
        assertEquals(picture.getSourceY(), command.getSourceY());

        final ActorBehaviour other = new ActorBehaviour()
        {
            @Override
            public void init(Actors actors, long id, Actor actor)
            {
                // Another actor
            }

            @Override
            public void step(Actors actors, long id, Actor actor)
            {
                // Another actor
            }
        };
        WideBeam.render(commands, other, view, sprite, sheet, cell, 70L, 100L, CommandBuffer.NO_RASTER, 0);
        assertEquals(2, commands.size(), "nothing for another actor");
    }
}
