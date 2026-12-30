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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.boss.phased.PhasedFight;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.boss.weakpoint.WeakPoint;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.BossColours;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the colours the bosses write, drawn with the renderer of the desktop in the view of the original, the base view
 * and the wide view: the flash of the scenery of 6_e when the lantern of the metal dragon is hit
 * (docs/reference/specs/objects-castle-flight.md, "101 Laterne", 5) and the last palette of boss 7
 * (docs/reference/specs/bosses.md, "Colours of boss 7", "Edge cases"). With the system property
 * {@value StageFramesTest#FRAMES} naming a folder, the frames are written there as PNG.
 */
final class BossDrawingTest
{
    /** Width of the screen of the wide view. */
    private static final int SCREEN_WIDTH = 1920;
    /** Height of the screen of the wide view. */
    private static final int SCREEN_HEIGHT = 1080;
    /** Most steps to reach a moment of a fight. */
    private static final int LIMIT = 9000;
    /**
     * Column of the screen that shows the lantern and the deck of 6_e, pixels: a hero left alone is stopped by his
     * dragon near the metal dragon, hurt there, and lands on the deck, where the screen stops at the column 352.
     */
    private static final int DECK_X = 20 * 16;
    /** Registers of the playfields. */
    private static final int REGISTERS = 16;
    /** Lines of the panel at the top of the view. */
    private static final int PANEL_LINES = 17;
    /** Most pixels of the sprites of the hero that have a colour of the stage. */
    private static final int HERO_PIXELS = 400;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;
    /** Strength of a stroke of Lionhard with the first sword, 15 / 2. */
    private static final int WEAK_STROKE = 38;
    /** Column of the map where the view of the original shows the whole demon, pixels. */
    private static final int DEMON_X = 200;
    /** Hits of it that leave 3 points of 269. */
    private static final int WEAK_HITS = 7;

    /**
     * Get the colour of a word of 12 bits.
     *
     * @param word The word.
     * @return The colour, {@code 0xRRGGBB}.
     */
    private static int rgb(int word)
    {
        return BossColours.toArgb(word) & RGB;
    }

    /**
     * Keep the hero alive and run a step.
     *
     * @param stage The stage.
     */
    private static void step(DrawnStage stage)
    {
        stage.getPlay().getStock(0).setHitPoints(stage.getPlay().getStock(0).getHearts());
        stage.step(1);
    }

    /**
     * Run 6_e until the lantern is on the screen.
     *
     * @param stage The stage.
     * @return The lantern.
     */
    private static long findLantern(DrawnStage stage)
    {
        final Actors actors = stage.getPlay().getActors();
        for (int steps = 0; steps < LIMIT; steps++)
        {
            step(stage);
            for (int i = 0; stage.getPlay().getCamera(0).getScreenX() >= DECK_X && i < actors.getCount(); i++)
            {
                final long id = actors.getOrdered(i);
                if (actors.exists(id) && actors.get(id).getBehaviour() instanceof WeakPoint)
                {
                    return id;
                }
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Get the colours of the registers of the tiles on each line, as drawn last.
     *
     * @param stage The stage.
     * @return The colours, by line then by register from 1.
     */
    private static int[][] getRegisters(DrawnStage stage)
    {
        final Copper copper = stage.getDrawing().getPicture(0).getCopper();
        final int[][] registers = new int[copper.getHeight()][Copper.FOREGROUND_COLORS];
        for (int line = 0; line < registers.length; line++)
        {
            for (int i = 0; i < Copper.FOREGROUND_COLORS; i++)
            {
                registers[line][i] = copper.getForeground(line, i + 1);
            }
        }
        return registers;
    }

    /**
     * Count the pixels under the panel that have the colour of one of the registers 1 to 15 on their line, and none of
     * the colours of the flash.
     *
     * @param pixels The pixels, ARGB.
     * @param width The width of the frame.
     * @param registers The colours of the registers of each line, from 1.
     * @param flash The colours of the flash, {@code 0xRRGGBB}.
     * @return The count.
     */
    private static int count(int[] pixels, int width, int[][] registers, Set<Integer> flash)
    {
        int count = 0;
        for (int i = PANEL_LINES * width; i < pixels.length; i++)
        {
            final int pixel = pixels[i] & RGB;
            boolean found = false;
            for (int register = 1; register < REGISTERS; register++)
            {
                found |= registers[i / width][register - 1] == pixel;
            }
            if (found && !flash.contains(Integer.valueOf(pixel)))
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Count the pixels under the panel that have the colours 7, 8 or 9 of the palette 5 of boss 7.
     *
     * @param pixels The pixels, ARGB.
     * @param width The width of the frame.
     * @return The count.
     */
    private static int countLastPalette(int[] pixels, int width)
    {
        int count = 0;
        for (int i = PANEL_LINES * width; i < pixels.length; i++)
        {
            final int pixel = pixels[i] & RGB;
            if (pixel == rgb(0xF80) || pixel == rgb(0xF30) || pixel == rgb(0xC00))
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Test the flash of the lantern in a view: the registers 1 to 15 of every line are those of the flash, the others
     * and the sky stay; the scenery has no pixel left in the colours of the stage that the flash replaces, the sprites
     * of the hero apart; two steps later the colours of the stage are back.
     *
     * @param size The size of the view.
     * @param name The name of the view in the files.
     * @throws IOException If a frame cannot be written.
     */
    private static void checkFlash(ViewSize size, String name) throws IOException
    {
        try (DrawnStage stage = new DrawnStage("6-e", size, UnaryOperator.identity()))
        {
            final long lantern = findLantern(stage);
            assertNotEquals(World.NO_OBJECT, lantern, "the lantern on the screen");
            final Actors actors = stage.getPlay().getActors();
            stage.drawWithoutHints(1.0);
            final int[][] before = getRegisters(stage);
            assertTrue(actors.get(lantern).strike(1, Actor.RIGHT));
            final DragonFight fight = DragonFight.get(actors);
            for (int steps = 0; !fight.isFlashColors() && steps < 2 * REGISTERS; steps++)
            {
                step(stage);
            }
            assertTrue(fight.isFlashColors());
            final int[] colours = fight.getFlashColours(actors);
            assertEquals(REGISTERS, colours.length);
            final int[] flash = stage.drawWithoutHints(1.0);
            stage.write(flash, "6-e-flash-" + name + ".png");
            final int[][] written = getRegisters(stage);
            final Set<Integer> shown = new HashSet<>();
            for (int line = 0; line < written.length; line++)
            {
                for (int register = 1; register <= Copper.FOREGROUND_COLORS; register++)
                {
                    final int expected = register < REGISTERS ? rgb(colours[register]) : before[line][register - 1];
                    assertEquals(expected, written[line][register - 1], "register " + register);
                }
            }
            for (int register = 1; register < REGISTERS; register++)
            {
                shown.add(Integer.valueOf(rgb(colours[register])));
            }
            step(stage);
            step(stage);
            assertTrue(!fight.isFlashColors(), "2 steps on, 2 steps off");
            final int[] normal = stage.drawWithoutHints(1.0);
            stage.write(normal, "6-e-normal-" + name + ".png");
            final int[][] after = getRegisters(stage);
            for (int register = 0; register < Copper.FOREGROUND_COLORS; register++)
            {
                assertEquals(before[size.height() - 1][register], after[size.height() - 1][register]);
            }
            final int left = count(flash, size.width(), before, shown);
            final int back = count(normal, size.width(), after, shown);
            assertTrue(left < HERO_PIXELS, () -> "Pixels in the colours of the stage during the flash: " + left);
            assertTrue(back > 20 * HERO_PIXELS, () -> "Pixels in the colours of the stage after it: " + back);
        }
    }

    /**
     * Test the flash in the view of the original.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testFlashOriginal() throws IOException
    {
        checkFlash(ViewMode.ORIGINAL.size(SCREEN_WIDTH, SCREEN_HEIGHT), "original");
    }

    /**
     * Test the flash in the base view.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testFlashBase() throws IOException
    {
        checkFlash(ViewMode.BASE.size(SCREEN_WIDTH, SCREEN_HEIGHT), "base");
    }

    /**
     * Test the flash in the wide view.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testFlashWide() throws IOException
    {
        checkFlash(ViewMode.WIDE.size(SCREEN_WIDTH, SCREEN_HEIGHT), "wide");
    }

    /**
     * Strike what the fight of 7-2 needs: the flyer, the statue, then the demon by strokes of {@value #WEAK_STROKE}.
     *
     * @param actors The actors.
     * @param steps The steps run.
     */
    private static void strike(Actors actors, int steps)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        final long boss = BossPart.get(actors).getBoss();
        if (fight.getState() == PhasedBoss.RISE && actors.exists(fight.getFlyer()))
        {
            actors.get(fight.getFlyer()).strike(200, Actor.RIGHT);
        }
        else if (fight.getState() == PhasedBoss.WAITING && actors.exists(fight.getStatue()) && steps % 20 == 0)
        {
            fight.hitStatue();
        }
        else if (fight.getState() >= PhasedBoss.UP
                 && actors.exists(boss)
                 && ((PhasedBoss) actors.get(boss).getBehaviour()).getHits() < WEAK_HITS)
        {
            actors.get(boss).strike(WEAK_STROKE, Actor.RIGHT);
        }
    }

    /**
     * Test the demon with 3 points left, seven strokes of Lionhard with the first sword: the original has no palette 6,
     * so it stays in the colours of the palette 5, drawn on the demon.
     *
     * @param size The size of the view.
     * @param name The name of the view in the files.
     * @throws IOException If a frame cannot be written.
     */
    private static void checkLastPalette(ViewSize size, String name) throws IOException
    {
        try (DrawnStage stage = new DrawnStage("7-2", size, UnaryOperator.identity()))
        {
            final Actors actors = stage.getPlay().getActors();
            HeroSight.get(actors).setLook(new Downward());
            PhasedBoss demon = null;
            for (int steps = 0; steps < LIMIT && (demon == null || demon.getHits() < WEAK_HITS); steps++)
            {
                strike(actors, steps);
                step(stage);
                final long boss = BossPart.get(actors).getBoss();
                demon = actors.exists(boss) ? (PhasedBoss) actors.get(boss).getBehaviour() : null;
            }
            assertNotNull(demon, "the demon");
            assertEquals(3, demon.getHitPoints());
            assertEquals(6, demon.getPalette());
            final long boss = BossPart.get(actors).getBoss();
            for (int steps = 0;
                 (actors.get(boss).getFlashSteps() > 0 || Scale.toPixels(actors.getTransformable(boss).getX()) > DEMON_X)
                                 && steps < LIMIT;
                 steps++)
            {
                step(stage);
            }
            final int[] pixels = stage.drawWithoutHints(1.0);
            stage.write(pixels, "7-2-last-palette-" + name + ".png");
            final int shown = countLastPalette(pixels, size.width());
            assertTrue(shown > HERO_PIXELS, () -> "Pixels of the palette 5: " + shown);
        }
    }

    /**
     * Test the last palette of boss 7 in the view of the original.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testLastPaletteOriginal() throws IOException
    {
        checkLastPalette(ViewMode.ORIGINAL.size(SCREEN_WIDTH, SCREEN_HEIGHT), "original");
    }

    /**
     * Test the last palette of boss 7 in the base view.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testLastPaletteBase() throws IOException
    {
        checkLastPalette(ViewMode.BASE.size(SCREEN_WIDTH, SCREEN_HEIGHT), "base");
    }

    /**
     * Test the last palette of boss 7 in the wide view.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testLastPaletteWide() throws IOException
    {
        checkLastPalette(ViewMode.WIDE.size(SCREEN_WIDTH, SCREEN_HEIGHT), "wide");
    }

    /**
     * A look of the heroes that always gives the downward stroke of a jump.
     */
    private static final class Downward implements HeroLook
    {
        /**
         * Create the look.
         */
        Downward()
        {
            super();
        }

        @Override
        public boolean isFacingRight(long hero)
        {
            return true;
        }

        @Override
        public int getFightType(long hero)
        {
            return PhasedBoss.DOWNWARD;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }
    }
}
