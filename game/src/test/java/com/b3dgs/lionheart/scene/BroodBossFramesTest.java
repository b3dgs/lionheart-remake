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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.brood.BroodBoss;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.BossColours;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The drawn frames of the boss of 1-e in the three views, played by its playtest: after a real stroke of the hero its
 * whole body turns to the flash palette every second step of the earthquake (docs/reference/specs/bosses.md, "Colours
 * of boss 1", "Boss 1", 1), and its knob, the object {@code brood-boss}, blinks one step out of two. A step is drawn
 * the same at any part of it, and a display of 50 Hz or more shows a frame of every step, so each display shows both.
 * With the system property {@value StageFramesTest#FRAMES} naming a folder, the frames are written there as PNG.
 */
final class BroodBossFramesTest
{
    /** The playtest that beats the boss. */
    private static final String FILE = "stage-1-e.json";
    /** Colours that only the flash palette has, words of 12 bits. */
    private static final Set<Integer> FLASH = Set.of(0xEFC, 0xCEA, 0xCCA, 0xBBA);
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;
    /** Steps drawn after the stroke: the earthquake, and two more. */
    private static final int DRAWN = BroodBoss.EARTHQUAKE + 2;
    /** Least pixels of a body in the flash palette. */
    private static final int BODY = 5000;
    /** Most pixels of these colours without the flash: those of the clouds. */
    private static final int NONE = 1000;
    /** Columns of the knob. */
    private static final int KNOB_WIDTH = 16;
    /** Lines of the knob. */
    private static final int KNOB_HEIGHT = 10;
    /** Steps the boss lies before its knob is drawn. */
    private static final int LYING = 40;
    /** Least pixels of the knob that differ from the body behind it. */
    private static final int SEEN = 60;

    /**
     * Give the input of a step to a stage.
     * 
     * @param stage The stage.
     * @param input The input.
     */
    private static void press(DrawnStage stage, ActionFrame input)
    {
        stage.getInput().clear();
        for (final Action action : Actions.LIST)
        {
            stage.getInput()
                 .setDigital(action, input.isDown(action), input.wasPressed(action), input.wasReleased(action));
        }
    }

    /**
     * Get the boss.
     * 
     * @param stage The stage.
     * @return The boss, {@code null} before the switch and after its death.
     */
    private static BroodBoss getBoss(DrawnStage stage)
    {
        final Actors actors = stage.getPlay().getActors();
        final long id = BossPart.get(actors).getBoss();
        return actors.exists(id) ? (BroodBoss) actors.get(id).getBehaviour() : null;
    }

    /**
     * Count the pixels of the colours of the flash palette alone.
     * 
     * @param pixels The pixels.
     * @return The count.
     */
    private static int countFlash(int[] pixels)
    {
        final List<Integer> colours = FLASH.stream()
                                           .map(word -> Integer.valueOf(BossColours.toArgb(word.intValue()) & RGB))
                                           .toList();
        return Math.toIntExact(Arrays.stream(pixels).filter(pixel -> colours.contains(pixel & RGB)).count());
    }

    /**
     * Get the pixels of the frame at the place of the knob.
     * 
     * @param stage The stage.
     * @param pixels The pixels of the frame.
     * @return The pixels, row by row.
     */
    private static int[] getKnob(DrawnStage stage, int[] pixels)
    {
        final Actors actors = stage.getPlay().getActors();
        final long id = BossPart.get(actors).getBoss();
        final Actor actor = actors.get(id);
        final Transformable place = actors.getTransformable(id);
        final PlayerView view = stage.getPlay().getView(0);
        final int left = Math.toIntExact(Math.round(view.getScreenX(place, 1.0) + Scale.toPixels(actor.getOffsetX())));
        final int top = Math.toIntExact(Math.round(view.getScreenY(place, 1.0) - Scale.toPixels(actor.getOffsetY())));
        final int[] knob = new int[KNOB_WIDTH * KNOB_HEIGHT];
        for (int i = 0; i < knob.length; i++)
        {
            knob[i] = pixels[(top + i / KNOB_WIDTH) * view.getWidth() + left + i % KNOB_WIDTH];
        }
        return knob;
    }

    /**
     * Count the pixels that differ.
     * 
     * @param first The pixels.
     * @param second The other ones.
     * @return The count.
     */
    private static int countDifferent(int[] first, int[] second)
    {
        int count = 0;
        for (int i = 0; i < first.length; i++)
        {
            count += first[i] == second[i] ? 0 : 1;
        }
        return count;
    }

    /**
     * Test the drawn frames of the boss: its flash after the first stroke of the hero, step by step and between two
     * steps, then its knob while it lies.
     * 
     * @param width The width of the view.
     * @param height The height of the view.
     * @throws IOException If a frame cannot be written.
     */
    @ParameterizedTest
    @CsvSource({ "280, 208", "320, 240", "426, 240" })
    void testBlinks(int width, int height) throws IOException
    {
        final PlaytestTrace trace = new PlaytestTrace(Game.createResources(), FILE);
        try (DrawnStage stage = new DrawnStage("1-e", new ViewSize(width, height), UnaryOperator.identity()))
        {
            int step = 0;
            while (getBoss(stage) == null || getBoss(stage).getHitPoints() == BroodBoss.HIT_POINTS)
            {
                press(stage, trace.input(step).get(0));
                stage.step(1);
                step++;
            }
            for (int i = 0; i < DRAWN; i++)
            {
                final int[] pixels = stage.draw(1.0);
                stage.write(pixels, "1-e-hit-" + width + "-" + i + ".png");
                final boolean flash = i < BroodBoss.EARTHQUAKE && i % 2 == 1;
                for (final int count : List.of(countFlash(pixels), countFlash(stage.draw(0.0))))
                {
                    final String message = width + ": " + count + " pixels, step " + i;
                    assertTrue(flash ? count > BODY : count < NONE, message);
                }
                press(stage, trace.input(step).get(0));
                stage.step(1);
                step++;
            }
            int lying = 0;
            while (lying < LYING)
            {
                press(stage, trace.input(step).get(0));
                stage.step(1);
                step++;
                final BroodBoss boss = getBoss(stage);
                assertNotNull(boss);
                lying += boss.getAttack() == BroodBoss.GROUND && boss.getStep() == BroodBoss.LIE ? 1 : 0;
            }
            checkKnob(stage, trace, step);
        }
    }

    /**
     * Check that the knob is drawn every second step.
     * 
     * @param stage The stage, the boss lying.
     * @param trace The input.
     * @param first The next step.
     * @throws IOException If a frame cannot be written.
     */
    private static void checkKnob(DrawnStage stage, PlaytestTrace trace, int first) throws IOException
    {
        final List<int[]> knobs = new ArrayList<>();
        for (int i = 0; i < 6; i++)
        {
            press(stage, trace.input(first + i).get(0));
            stage.step(1);
            final int[] pixels = stage.draw(1.0);
            stage.write(pixels, "1-e-knob-" + stage.getSize().width() + "-" + i + ".png");
            knobs.add(getKnob(stage, pixels));
        }
        for (int i = 0; i + 2 < knobs.size(); i++)
        {
            assertEquals(0, countDifferent(knobs.get(i), knobs.get(i + 2)), "the same two steps later");
            final int seen = countDifferent(knobs.get(i), knobs.get(i + 1));
            assertTrue(seen > SEEN, () -> "pixels of the knob: " + seen);
        }
    }
}
