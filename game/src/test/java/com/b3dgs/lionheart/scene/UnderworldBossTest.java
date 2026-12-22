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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.deep.AimedBubble;
import com.b3dgs.lionheart.actor.boss.deep.DeepRegistry;
import com.b3dgs.lionheart.actor.boss.deep.PitBoss;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
import com.b3dgs.lionheart.actor.swimmer.SwimmerRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.SoundBank;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the stage of the boss of the Underworld (docs/remake/underworld.md, "Boss"): the fight that starts with the
 * stage, what stays after a death of the hero, the victory, and the bubbles in the ground of the arena.
 */
final class UnderworldBossTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stage. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/underworld/levels/u-e/stage.json");
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of the wait and of the rise of the boss. */
    private static final int RISEN = 300 + 144;
    /** Steps of a turn of the boss. */
    private static final int TURN = 938;
    /** Strength of a stroke of the first sword. */
    private static final int STROKE = 10;
    /** Steps of the pose of the end: 5 s. */
    private static final int POSE = 250;
    /** The highest ledge near the pit, a place where nobody drowns, tiles. */
    private static final double LEDGE = 23.5;
    /** The top of the ledges, tiles. */
    private static final double LEDGE_TOP = 7.0;

    /** Tolerance of the end of a bubble, tiles: a step of its flight. */
    private static final double NEAR = 0.2;

    /** The input of the player, no key pressed. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Create the play.
     * 
     * @param levels The levels.
     * @return The play.
     */
    private static StagePlay create(String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(STAGE, levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without action.
     * 
     * @param play The play.
     * @param count The steps.
     */
    private void step(StagePlay play, int count)
    {
        for (int i = 0; i < count; i++)
        {
            play.step(inputs);
        }
    }

    /**
     * Run steps with the hero held at a place, his hearts full.
     * 
     * @param play The play.
     * @param count The steps.
     * @param x His middle, tiles.
     * @param y His feet.
     */
    private void hold(StagePlay play, int count, double x, double y)
    {
        for (int i = 0; i < count; i++)
        {
            play.getStock(0).setHitPoints(play.getStock(0).getHearts());
            play.place(0, x, y);
            step(play, 1);
        }
    }

    /**
     * Find the actors of a type.
     * 
     * @param play The play.
     * @param type The type.
     * @return The actors.
     */
    private static List<Long> find(StagePlay play, int type)
    {
        final Actors actors = play.getActors();
        final List<Long> found = new ArrayList<>();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type)
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Get the boss.
     * 
     * @param play The play.
     * @return Its actor.
     */
    private static Actor getBoss(StagePlay play)
    {
        return play.getActors().get(BossPart.get(play.getActors()).getBoss());
    }

    /**
     * Strike the boss with the first sword, then wait until another stroke counts.
     * 
     * @param play The play.
     * @param strokes The strokes.
     */
    private void strike(StagePlay play, int strokes)
    {
        for (int i = 0; i < strokes; i++)
        {
            assertTrue(getBoss(play).strike(STROKE, Actor.RIGHT));
            hold(play, i + 1 < strokes ? PitBoss.SAFE + 1 : 1, LEDGE, LEDGE_TOP);
        }
    }

    /**
     * Test the start of the fight, in both versions of the levels: from the first step, without a cage nor a change of the
     * music, the boss in its pit; every effect of the actors is in the module of the music.
     * 
     * @param levels The levels.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "normal", "hard"
    })
    void testStart(String levels)
    {
        try (StagePlay play = create(levels))
        {
            assertTrue(play.getBossSwitch().isWholeFight());
            hold(play, 1, LEDGE, LEDGE_TOP);
            assertTrue(play.getBossSwitch().isSwitched());
            assertNull(play.getBossSwitch().getMusic(), "the music of the stage goes on");
            assertEquals(new Track("1-e", 0), PlaySetup.getMusic(play.getStage().getFile()));
            assertEquals(1, find(play, DeepRegistry.PIT_BOSS).size());
            assertEquals(200, getBoss(play).getHitPoints());
            final Transformable place = play.getActors().getTransformable(BossPart.get(play.getActors()).getBoss());
            assertEquals(13.0, place.getX());
            assertEquals(0.0, place.getY(), "its feet 80 pixels under the map");

            final SoundBank bank = SoundBank.load(RESOURCES);
            final ActorKind boss = getBoss(play).getKind();
            for (final String value : List.of("hitSound", "bubbleSound", "swimmerSound"))
            {
                assertNotNull(bank.get("1-e", boss.getInt(value, -1)), value);
            }
            final ActorKind bubble = play.getActors().getSet().getEnemy(boss.getInt("bubbleEnemy", -1));
            assertNotNull(bank.get("1-e", bubble.getInt(AimedBubble.AIM_SOUND, -1)));
            assertFalse(play.isEnded());
        }
    }

    /**
     * Test a death of the hero in the middle of a fight: the boss starts again at its wait with the points it had left,
     * its bubbles and its swimmers are gone, the water is raised again; the next strokes go on from there.
     */
    @Test
    void testDeath()
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            hold(play, RISEN + TURN, LEDGE, LEDGE_TOP);
            assertEquals(3, find(play, SwimmerRegistry.TIDE_SWIMMER).size());
            strike(play, 5);
            assertEquals(150, getBoss(play).getHitPoints());
            final int raised = WaterLine.get(play.getActors()).getRealLine();
            play.getFights().kill(0);
            for (int i = 0; i < 1000 && play.getRestarts(0) == 0; i++)
            {
                step(play, 1);
            }
            assertEquals(1, play.getRestarts(0));
            hold(play, 2, LEDGE, LEDGE_TOP);
            assertEquals(150, getBoss(play).getHitPoints());
            assertEquals(PitBoss.Phase.WAIT, ((PitBoss) getBoss(play).getBehaviour()).getPhase());
            assertEquals(1, find(play, DeepRegistry.PIT_BOSS).size());
            assertEquals(List.of(), find(play, SwimmerRegistry.TIDE_SWIMMER));
            assertTrue(WaterLine.get(play.getActors()).getRealLine() > raised + 50, "the raise starts again");
            strike(play, 14);
            assertFalse(BossPart.get(play.getActors()).isVictory());
            hold(play, PitBoss.SAFE, LEDGE, LEDGE_TOP);
            strike(play, 1);
            assertTrue(BossPart.get(play.getActors()).isVictory());
        }
    }

    /**
     * Test the victory: 19 strokes of the first sword are not enough, 20 are. From then on the tide is stopped, the jingle
     * plays, the hero loses nothing under the deepest water, among the swimmers and the bubbles, nor in the pit, takes his
     * pose for 250 steps, then the stage ends.
     * 
     * @param x The place of the hero at the victory, tiles.
     * @param y His feet.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "18, 0.5", "14, 1.0", "23.5, 7"
    })
    void testVictory(double x, double y)
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            hold(play, RISEN + TURN + 220, LEDGE, LEDGE_TOP);
            strike(play, 19);
            final BossPart part = BossPart.get(play.getActors());
            assertEquals(10, getBoss(play).getHitPoints());
            assertFalse(part.isVictory());
            hold(play, PitBoss.SAFE, LEDGE, LEDGE_TOP);
            strike(play, 1);
            assertTrue(part.isVictory());
            assertEquals(new Track("1-e", 2), play.getStage().getFile().rules().victoryMusic());
            assertEquals(2, find(play, PlatformRegistry.PATH_PLATFORM).size(), "the bridge");

            final WaterLine water = WaterLine.get(play.getActors());
            water.setRest(0);
            step(play, 1);
            final int line = water.getRealLine();
            final Actors actors = play.getActors();
            for (final Long swimmer : find(play, SwimmerRegistry.TIDE_SWIMMER))
            {
                final Transformable place = actors.getTransformable(swimmer.longValue());
                place.setPosition(x - 1.0, y + 2.0);
                place.setPreviousPosition(x - 1.0, y + 2.0);
            }
            play.place(0, x, y);
            final Stock stock = play.getStock(0);
            stock.setHitPoints(1);
            final int lives = stock.getLives();
            int steps = 0;
            boolean happy = false;
            while (!play.isEnded() && steps < 1000)
            {
                step(play, 1);
                steps++;
                happy |= Heroes.isHappy(play.getHeroes().get(play.getHero(0)));
                assertEquals(1, stock.getHitPoints(), "step " + steps);
                assertEquals(line, water.getRealLine());
            }
            assertTrue(happy, "his pose");
            assertTrue(play.isBossVictory());
            assertNull(play.getExit());
            assertEquals(lives, stock.getLives());
            assertEquals(0, play.getRestarts(0));
            assertTrue(steps >= POSE - 1 && steps < POSE + 60, "steps " + steps);
        }
    }

    /**
     * Test the victory while the hero dies: he starts again without a life lost, the beaten boss does not come back, and
     * his pose ends the stage.
     */
    @Test
    void testVictoryDying()
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            hold(play, RISEN, LEDGE, LEDGE_TOP);
            strike(play, 19);
            hold(play, PitBoss.SAFE, LEDGE, LEDGE_TOP);
            final int lives = play.getStock(0).getLives();
            play.getFights().kill(0);
            getBoss(play).strike(STROKE, Actor.RIGHT);
            for (int i = 0; i < 1500 && !play.isEnded(); i++)
            {
                step(play, 1);
            }
            assertTrue(play.isBossVictory());
            assertEquals(1, play.getRestarts(0));
            assertEquals(lives, play.getStock(0).getLives());
            assertEquals(List.of(), find(play, DeepRegistry.PIT_BOSS));
        }
    }

    /**
     * Test that the bridge holds the hero over the pit.
     */
    @Test
    void testBridge()
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            hold(play, RISEN, LEDGE, LEDGE_TOP);
            getBoss(play).strike(200, Actor.RIGHT);
            hold(play, 10, LEDGE, LEDGE_TOP);
            play.place(0, 14.0, 1.0);
            step(play, 100);
            final Transformable hero = play.getPlace(0);
            assertEquals(Scale.toMeters(11.0), hero.getY() - hero.getHeight() / 2.0, Scale.toMeters(1.0));
        }
    }

    /**
     * Test where a bubble of the arena ends: in a wall, a slope, a floor or under a ledge, for a hero who is not there any
     * more when it comes.
     * 
     * @param x The place of the hero when it leaves, tiles.
     * @param y His feet.
     * @param endX The place where it bursts, tiles.
     * @param endY Its middle there.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "31, 5, 33, 6.05", "5, 3.5, 3, 5.18", "28.5, 7, 24.5, 6", "24, 0.5, 30, 1.23"
    })
    void testBubbles(double x, double y, double endX, double endY)
    {
        try (StagePlay play = create(StageStart.NORMAL))
        {
            hold(play, RISEN + 51 + 100, x, y);
            final long id = find(play, DeepRegistry.AIMED_BUBBLE).get(0).longValue();
            final Actors actors = play.getActors();
            hold(play, 2, x, y);
            assertTrue(((AimedBubble) actors.get(id).getBehaviour()).isAimed());
            double lastX = 0.0;
            double lastY = 0.0;
            for (int i = 0; i < 400 && actors.exists(id); i++)
            {
                lastX = actors.getCenterX(id);
                lastY = (actors.getTop(id) + actors.getBottom(id)) / 2.0;
                hold(play, 1, 8.5, 12.0);
            }
            assertFalse(actors.exists(id));
            assertEquals(endX, lastX, NEAR);
            assertEquals(endY, lastY, NEAR);
        }
    }
}
