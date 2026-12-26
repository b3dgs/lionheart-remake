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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.boss.phased.PhasedFight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the red pulse of 7-2 in its play (docs/reference/specs/camera-display.md, "Red pulse of 7_2"; the owner's
 * capture of the original): the colour 11 of the tiles and of the objects follows the steps of the play over the lava,
 * stands still in the pause and is the same on two machines. With the property {@value StageFramesTest#FRAMES}, the
 * same view at the four levels is written.
 */
final class TilePulseTest
{
    /** The register of the pulse. */
    private static final int REGISTER = 11;
    /** The colour of the register in the palette of the stage, never seen as it is. */
    private static final int PALETTE_RED = 0x330000;
    /** The red of a level. */
    private static final int LEVEL = 0x110000;
    /** The levels by 8 places of the pulse. */
    private static final int[] LEVELS =
    {
        1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 3, 4, 4, 3, 2, 1
    };
    /** Steps of two pulses, rounded up. */
    private static final int TWO_PULSES = 205;
    /** A step of the play at each level, from 1. */
    private static final int[] STEP_OF_LEVEL =
    {
        0, 60, 67, 75
    };
    /** Most steps to a state of the fight. */
    private static final int LIMIT = 5000;
    /** Pixels of the rise of the lava where it crosses the view and goes on. */
    private static final int LAVA = 40;
    /** Where the hero is kept, meters: the left of the hall. */
    private static final double HERO_X = 7.5;
    /** Least pixels of the figure that pulse. */
    private static final int LEAST_FIGURE = 40;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

    /**
     * Get the red of a step, from the table of the reference.
     * 
     * @param steps The steps of the play.
     * @return The colour, {@code 0xRRGGBB}.
     */
    private static int red(long steps)
    {
        return LEVELS[(int) (steps * 5L / 4L % 128L / 8L)] * LEVEL;
    }

    /**
     * Load 7-2 with an options file.
     * 
     * @param option The members of the options file.
     * @param size The size of the view.
     * @return The stage, to close.
     */
    private static DrawnStage load(String option, ViewSize size)
    {
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            final String text = "{\"format\": \"lionheart.options\", \"version\": 2, " + option + "}";
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
        final Saves saves = new Saves(storage, new Log());
        saves.loadOptions();
        return new DrawnStage("7-2",
                              size,
                              services -> new PlayServices(services.resources(),
                                                           services.textures(),
                                                           services.strings(),
                                                           AudioSetup.createSilent(services.resources()),
                                                           null,
                                                           null,
                                                           false,
                                                           saves));
    }

    /**
     * Load 7-2 without its embers, which are mixed over the colours of the tiles.
     * 
     * @param mode The view.
     * @return The stage, to close.
     */
    private static DrawnStage load(ViewMode mode)
    {
        return load("\"dynamicEffects\": false", mode.size(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT));
    }

    /**
     * Run a step with the hero alive.
     * 
     * @param stage The stage.
     */
    private static void step(DrawnStage stage)
    {
        stage.getPlay().getStock(0).setHitPoints(4);
        stage.step(1);
    }

    /**
     * Run the fight to a state.
     * 
     * @param stage The stage.
     * @param state The state, {@link PhasedBoss#RISE} for the lava high enough.
     */
    private static void fight(DrawnStage stage, int state)
    {
        final StagePlay play = stage.getPlay();
        final Actors actors = play.getActors();
        for (int steps = 0; steps < LIMIT; steps++)
        {
            step(stage);
            final PhasedFight fight = PhasedFight.get(actors);
            if (fight.getState() == state && (state != PhasedBoss.RISE || fight.getLava() >= LAVA))
            {
                return;
            }
            if (state != PhasedBoss.RISE
                && fight.getState() == PhasedBoss.RISE
                && actors.exists(fight.getFlyer()))
            {
                actors.get(fight.getFlyer()).strike(200, Actor.RIGHT);
            }
            else if (fight.getState() == PhasedBoss.WAITING && actors.exists(fight.getStatue()) && steps % 20 == 0)
            {
                fight.hitStatue();
            }
        }
        throw new IllegalStateException("The fight stays in the state " + PhasedFight.get(actors).getState());
    }

    /**
     * Check the colours of the tiles on each line of the last picture: the red of the step over the lava, the colours
     * of the stage changed by the fade under it, every other colour the one of the stage.
     * 
     * @param play The play.
     * @param copper The lines of the picture.
     * @return The lines over the lava.
     */
    private static int checkLines(StagePlay play, Copper copper)
    {
        final ThemeParts parts = play.getStage().getParts();
        final int red = red(play.getSteps());
        int over = 0;
        for (int line = 0; line < copper.getHeight(); line++)
        {
            final boolean above = line < copper.getWaterLine();
            over += above ? 1 : 0;
            for (int register = 1; register <= Copper.FOREGROUND_COLORS; register++)
            {
                final int color = parts.palette()[register];
                final int expected = register == REGISTER ? red : color;
                assertEquals(above ? expected : ThemeColor.fade(color, parts.water().fade()),
                             copper.getForeground(line, register),
                             "step " + play.getSteps() + " line " + line + " register " + register);
            }
        }
        return over;
    }

    /**
     * Test the colours of the tiles in two pulses while the lava rises, with the ambience, without it and in the
     * original game.
     * 
     * @param option The member of the options file.
     * @param value Its value.
     * @param mode The view.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "dynamicEffects, true, WIDE", "dynamicEffects, false, BASE", "originalGame, true, ORIGINAL"
    })
    void testTiles(String option, boolean value, ViewMode mode)
    {
        final ViewSize size = mode.size(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
        try (DrawnStage stage = load("\"" + option + "\": " + value, size))
        {
            fight(stage, PhasedBoss.RISE);
            final StagePlay play = stage.getPlay();
            final Copper copper = stage.getDrawing().getPicture(0).getCopper();
            for (int step = 0; step < TWO_PULSES; step++)
            {
                final long before = play.getSteps();
                step(stage);
                assertEquals(before + 1L, play.getSteps());
                stage.drawWithoutHints(step % 2 == 0 ? 0.5 : 1.0);
                final int over = checkLines(play, copper);
                assertTrue(over > 0 && over < copper.getHeight(), () -> over + " lines over the lava");
            }
        }
    }

    /**
     * Count the pixels of the boss that have the register of the pulse in its sheet and a colour in a picture.
     * 
     * @param stage The stage.
     * @param pixels The picture.
     * @param color The colour.
     * @return The number of pixels.
     */
    private static int countBoss(DrawnStage stage, int[] pixels, int color)
    {
        final Actors actors = stage.getPlay().getActors();
        final long id = BossPart.get(actors).getBoss();
        final Actor boss = actors.get(id);
        final ResourceKey key = boss.getKind().getSheet().key();
        final SheetGroup group = new SheetGroup(new ImageCache(Game.createResources(), new RecordingBackend()));
        final SpriteSheet sheet = new SheetLoader(Game.createResources()).load(group, key);
        final int cell = boss.getAnimation().getFrame();
        final int[] source = sheet.getImage().copyToBuffer().copyPixels();
        final int stride = sheet.getImage().getWidth();
        final PlayerView view = stage.getPlay().getView(0);
        final int left = (int) Math.round(view.getScreenX(actors.getTransformable(id), 1.0)
                                          + Scale.toPixels(boss.getOffsetX()));
        final int top = (int) Math.round(view.getScreenY(actors.getTransformable(id), 1.0)
                                         - Scale.toPixels(boss.getOffsetY()));
        int count = 0;
        for (int y = Math.max(0, -top); y < sheet.getCellHeight(cell) && top + y < view.getHeight(); y++)
        {
            for (int x = Math.max(0, -left); x < sheet.getCellWidth(cell) && left + x < view.getWidth(); x++)
            {
                final int place = (sheet.getCellY(cell) - sheet.getImage().getTextureY() + y) * stride
                                  + sheet.getCellX(cell) - sheet.getImage().getTextureX() + x;
                if ((source[place] & RGB) == PALETTE_RED
                    && (pixels[(top + y) * view.getWidth() + left + x] & RGB) == color)
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Test the objects: the figure of the throne, asleep in the colours of the stage then up in those that the boss
     * writes, has the red of the step in its pixels of the register of the pulse, as the tiles behind it, and never the
     * one of the palettes. Nothing else in the picture changes with the pulse.
     * 
     * @param state The state of the fight.
     * @param palette The palette of the boss, -1 for the colours of the stage.
     * @throws IOException If a picture cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        PhasedBoss.SLEEP + ", -1", PhasedBoss.STAND + ", 0"
    })
    void testObjects(int state, int palette) throws IOException
    {
        try (DrawnStage stage = load(ViewMode.WIDE))
        {
            fight(stage, state);
            final Actors actors = stage.getPlay().getActors();
            assertEquals(palette, ((PhasedBoss) actors.get(BossPart.get(actors).getBoss()).getBehaviour()).getPalette());
            int[] rest = null;
            int boss = 0;
            for (int level = 1; level <= STEP_OF_LEVEL.length; level++)
            {
                actors.showSteps(STEP_OF_LEVEL[level - 1]);
                final int red = level * LEVEL;
                assertEquals(red, red(stage.getPlay().getSteps()));
                final int[] pixels = stage.drawWithoutHints(1.0);
                stage.write(pixels, "7-2-objects-" + state + "-" + level + ".png");
                rest = rest == null ? pixels : rest;
                boss = level == 1 ? countBoss(stage, pixels, red) : boss;
                assertEquals(boss, countBoss(stage, pixels, red), "level " + level);
                for (int i = 0; i < pixels.length; i++)
                {
                    final boolean pulsing = (rest[i] & RGB) == LEVEL;
                    assertEquals(pulsing ? red : rest[i] & RGB, pixels[i] & RGB, "pixel " + i + " level " + level);
                    assertFalse(level != 3 && (pixels[i] & RGB) == PALETTE_RED, "the red of a palette");
                }
            }
            final int pulsing = boss;
            assertTrue(pulsing > LEAST_FIGURE, () -> pulsing + " pixels of the figure");
        }
    }

    /**
     * Test the pause: the red keeps the level of the last step, whatever the time and the part of a step drawn, then
     * goes on from it.
     */
    @Test
    void testPause()
    {
        try (DrawnStage stage = load(ViewMode.BASE))
        {
            final StagePlay play = stage.getPlay();
            final Copper copper = stage.getDrawing().getPicture(0).getCopper();
            stage.step(STEP_OF_LEVEL[2]);
            press(stage, Actions.PAUSE);
            assertEquals(Prompt.PAUSE, play.getPrompt());
            for (int step = 0; step < TWO_PULSES; step++)
            {
                stage.step(1);
                stage.drawWithoutHints(step % 4 / 4.0);
                assertEquals(3 * LEVEL, copper.getForeground(0, REGISTER));
            }
            assertEquals(STEP_OF_LEVEL[2], play.getSteps());
            press(stage, Actions.PAUSE);
            stage.step(STEP_OF_LEVEL[3] - (int) play.getSteps());
            stage.drawWithoutHints(1.0);
            assertEquals(4 * LEVEL, copper.getForeground(0, REGISTER));
        }
    }

    /**
     * Press a button in a step.
     * 
     * @param stage The stage.
     * @param action The button.
     */
    private static void press(DrawnStage stage, Action action)
    {
        stage.getInput().setDigital(action, true, true, false);
        stage.step(1);
        stage.getInput().clear();
    }

    /**
     * Test a network game: at each step the guest shows the red of the step he shows, and once he has the step of the
     * host the two pictures are the same.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testNetwork() throws IOException
    {
        final StageStart start = new StageStart(new ResourceKey("worlds/world-7/levels/7-2/stage.json"),
                                                StageStart.NORMAL,
                                                1.0,
                                                LevelProgress.NO_ORDER,
                                                false);
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), start, GameKind.COOP))
        {
            final Copper copper = stage.getPictures().get(0).getCopper();
            for (int step = 0; step < TWO_PULSES; step++)
            {
                stage.step(1, play -> play.getStock(0).setHitPoints(4));
                stage.draw(true);
                assertEquals(red(stage.getShown().getSteps()), copper.getForeground(0, REGISTER), "step " + step);
            }
            for (int level = 0; level < STEP_OF_LEVEL.length; level++)
            {
                while (red(stage.getPlayed().getSteps()) != (level + 1) * LEVEL)
                {
                    stage.step(1, play -> play.getStock(0).setHitPoints(4));
                }
                stage.settle(6);
                assertEquals(0, stage.compare("7-2-pulse-" + level));
                assertEquals((level + 1) * LEVEL, copper.getForeground(0, REGISTER));
            }
        }
    }

    /**
     * Write the hall at the four levels, the same picture but for the red, to put beside the capture of the original:
     * the levels up are over the same pixels.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testLevels() throws IOException
    {
        try (DrawnStage stage = load(ViewMode.ORIGINAL))
        {
            final int[][] pictures = new int[STEP_OF_LEVEL.length][];
            step(stage);
            stage.getPlay().place(0, HERO_X, stage.getPlay().getPlace(0).getY());
            fight(stage, PhasedBoss.RISE);
            for (int level = 0; level < pictures.length; level++)
            {
                stage.getPlay().getActors().showSteps(STEP_OF_LEVEL[level]);
                pictures[level] = stage.drawWithoutHints(1.0);
                stage.write(pictures[level], "7-2-level-" + (level + 1) + ".png");
            }
            int count = 0;
            for (int i = 0; i < pictures[0].length; i++)
            {
                count += (pictures[0][i] & RGB) == LEVEL ? 1 : 0;
            }
            for (int level = 1; level < pictures.length; level++)
            {
                int same = 0;
                for (int i = 0; i < pictures[level].length; i++)
                {
                    same += (pictures[level][i] & RGB) == (level + 1) * LEVEL
                            && (pictures[0][i] & RGB) == LEVEL ? 1 : 0;
                }
                assertEquals(count, same, "level " + (level + 1));
            }
            final int red = count;
            assertTrue(red > PlayerView.ORIGINAL_WIDTH, () -> red + " pixels");
        }
    }
}
