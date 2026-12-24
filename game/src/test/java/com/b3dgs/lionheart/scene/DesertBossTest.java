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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.crumbling.CrumblingBoss;
import com.b3dgs.lionheart.actor.boss.crumbling.CrumblingRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.SoundBank;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the boss of bones in the play of {@code d-e} (docs/remake/desert.md, "Boss"; original/desert/BOSS.md, "Which
 * kind of boss"): the fight from the first step, its effects in the module of the boss music, the strokes of the hero
 * that reach the skull when the boss stands and when it is bent after the slam, the parts that hurt him, the pits.
 */
final class DesertBossTest
{
    /** The stage. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/desert/levels/d-e/stage.json");
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** The ground of the table, meters. */
    private static final double GROUND = 4.0;
    /** Places of the hero from the middle of the skull, pixels. */
    private static final int[] BESIDE =
    {
        -64, -48, -32, -16, 0, 16, 32, 48, 64
    };
    /** Frames of the slam when a stroke at the bent skull starts. */
    private static final int[] BENT_STARTS =
    {
        14, 20, 26, 32
    };
    /** Steps of the hero after a stroke. */
    private static final int AFTER = 12;
    /** The hero on the skull as it rises. */
    private static final int RISE = 0;
    /** The hero at the feet. */
    private static final int FEET = 1;
    /** The hero where the hand strikes the ground. */
    private static final int HAND = 2;
    /** The hero under a thrown bone. */
    private static final int BONE = 3;
    /** Height of a thrown bone above the ground from which the hero goes under it, pixels. */
    private static final double LOW = 40.0;
    /** Most steps of a wait. */
    private static final int WAIT = 2000;

    /**
     * Get the keys of actions.
     *
     * @param actions The actions.
     * @return The keys.
     */
    private static int keys(Action... actions)
    {
        int keys = 0;
        for (final Action action : actions)
        {
            keys |= RouteSearch.bit(action);
        }
        return keys;
    }

    /**
     * Get the boss of a play.
     *
     * @param play The play.
     * @return Its behaviour, {@code null} before it is created.
     */
    private static CrumblingBoss getBoss(StagePlay play)
    {
        final long id = BossPart.get(play.getActors()).getBoss();
        if (play.getActors().exists(id) && play.getActors().get(id).getBehaviour() instanceof final CrumblingBoss boss)
        {
            return boss;
        }
        return null;
    }

    /**
     * Run a step with the hero at a place, his hearts full.
     *
     * @param run The run.
     * @param x His middle, pixels.
     * @param feet His feet, meters.
     */
    private static void hold(RouteSearch.Run run, double x, double feet)
    {
        final StagePlay play = run.getPlay();
        play.getStock(0).setHitPoints(play.getStock(0).getHearts());
        play.place(0, Scale.toMeters(x), feet);
        run.step(0);
    }

    /**
     * Test the start: the fight from the first step, without a cage nor a music of its own, the music of the bosses of
     * worlds 1 and 4; the boss rises at 400, its hit points 120 a level of the sword of the hero; each effect it plays
     * is in the module of the music.
     */
    @Test
    void testStart()
    {
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(STAGE, SIZE)))
        {
            final StagePlay play = run.getPlay();
            play.getStock(0).setSword(3);
            assertTrue(play.getBossSwitch().isWholeFight());
            run.step(0);
            run.step(0);
            assertTrue(play.getBossSwitch().isSwitched());
            assertNull(play.getBossSwitch().getMusic(), "the music of the stage goes on");
            assertEquals(new Track("1-e", 0), PlaySetup.getMusic(play.getStage().getFile()));
            final CrumblingBoss boss = getBoss(play);
            assertNotNull(boss);
            assertEquals(400.0, boss.getX(), 1.0E-9);
            assertEquals(CrumblingBoss.RISE, boss.getMode());
            assertEquals(360, boss.getHitPoints());
            final SoundBank bank = SoundBank.load(Game.createResources());
            for (final int effect : new int[]
            {
                2, 8, 10, 12, 21, 22, 24, 46
            })
            {
                assertNotNull(bank.get("1-e", effect), "effect " + effect);
            }
        }
    }

    /**
     * Test which strokes reach the skull (BOSS.md, "Which kind of boss"): when the boss stands, the skull from 79 to
     * 125 lines up, only the jump and the downward stroke from above; bent after the slam, the skull from 42 to 88
     * lines up, also the stroke up and the spin; never the forward stroke nor the leg sweep. A stroke counts only if
     * the hero was not hurt before it.
     *
     * @param bent {@code true} after the slam.
     * @param stroke The stroke: 0 forward, 1 spin, 2 up, 3 leg sweep, 4 jump, 5 downward from above.
     * @param reaches {@code true} if it reaches the skull.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "false, 0, false", "false, 1, false", "false, 2, false", "false, 3, false", "false, 4, true", "false, 5, true",
        "true, 0, false", "true, 1, true", "true, 2, true", "true, 3, false", "true, 4, true", "true, 5, true"
    })
    void testStrokes(boolean bent, int stroke, boolean reaches)
    {
        boolean hit = false;
        for (final int start : bent ? BENT_STARTS : new int[]
        {
            0
        })
        {
            for (final int beside : BESIDE)
            {
                hit |= isHit(bent, stroke, beside, start);
            }
        }
        assertEquals(reaches, hit);
    }

    /**
     * Tell if a stroke reaches the skull before anything hurts the hero.
     *
     * @param bent {@code true} after the slam.
     * @param stroke The stroke.
     * @param beside The place of the hero from the middle of the skull, pixels.
     * @param start The frame of the slam when the stroke starts.
     * @return {@code true} if it reaches it.
     */
    private static boolean isHit(boolean bent, int stroke, int beside, int start)
    {
        final List<String> hits = new ArrayList<>();
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(STAGE, SIZE)))
        {
            final StagePlay play = run.getPlay();
            HitProbes.listen(play, hits::add);
            run.step(0);
            for (int i = 0; i < WAIT && !isReady(getBoss(play), bent, start); i++)
            {
                hold(run, 300.0, GROUND);
            }
            final Actors actors = play.getActors();
            final long head = BossPart.get(actors).getBoss();
            final double middle = Scale.toPixels(actors.getCenterX(head)) + beside;
            final boolean right = beside < 0;
            play.place(0,
                       Scale.toMeters(middle),
                       stroke == 5 ? actors.getTop(head) + Scale.toMeters(8.0) : GROUND);
            play.getHeroes().get(play.getHero(0)).setRight(right);
            hits.clear();
            for (final int[] hold : getScript(stroke, right))
            {
                for (int i = 0; i < hold[0]; i++)
                {
                    play.getStock(0).setHitPoints(play.getStock(0).getHearts());
                    run.step(hold[1]);
                }
            }
            for (int i = 0; i < AFTER; i++)
            {
                run.step(0);
            }
        }
        for (final String seen : hits)
        {
            if (seen.startsWith(HitProbes.HURT))
            {
                return false;
            }
            if (seen.equals(HitProbes.HIT + CrumblingRegistry.CRUMBLING_BOSS))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell if the boss is ready for a stroke: standing after its first assemble, or at a frame of the slam.
     *
     * @param boss The boss.
     * @param bent {@code true} for the slam.
     * @param start The frame of the slam.
     * @return {@code true} if ready.
     */
    private static boolean isReady(CrumblingBoss boss, boolean bent, int start)
    {
        if (boss == null)
        {
            return false;
        }
        if (bent)
        {
            return boss.getMode() == CrumblingBoss.SLAM && boss.getFrame() == start;
        }
        return boss.getMode() == CrumblingBoss.STAND && boss.getDelay() < 50;
    }

    /**
     * Get the keys of a stroke.
     *
     * @param stroke The stroke.
     * @param right {@code true} if the hero looks right.
     * @return The holds: steps, keys.
     */
    private static int[][] getScript(int stroke, boolean right)
    {
        final Action toward = right ? Actions.RIGHT : Actions.LEFT;
        final Action away = right ? Actions.LEFT : Actions.RIGHT;
        return switch (stroke)
        {
            case 0 -> new int[][]
            {
                {
                    24, keys(toward, Actions.ATTACK)
                }
            };
            case 1 -> new int[][]
            {
                {
                    28, keys(away, Actions.ATTACK)
                }
            };
            case 2 -> new int[][]
            {
                {
                    24, keys(Actions.UP, Actions.ATTACK)
                }
            };
            case 3 -> new int[][]
            {
                {
                    4, keys(Actions.DOWN)
                },
                {
                    26, keys(Actions.DOWN, toward, Actions.ATTACK)
                }
            };
            case 4 -> new int[][]
            {
                {
                    1, keys(Actions.JUMP)
                },
                {
                    29, keys(Actions.JUMP, Actions.ATTACK)
                }
            };
            default -> new int[][]
            {
                {
                    30, keys(Actions.DOWN, Actions.ATTACK)
                }
            };
        };
    }

    /**
     * Test what hurts the hero: the skull as it rises, a foot, the claws of the hand on the ground, a thrown bone.
     */
    @Test
    void testHurts()
    {
        assertEquals(List.of(Integer.valueOf(7)), getHurts(RISE), "the skull");
        final List<Integer> feet = getHurts(FEET);
        assertTrue(List.of(8, 17).contains(feet.get(0)), "a foot first: " + feet);
        final List<Integer> hand = getHurts(HAND);
        assertTrue(List.of(22, 23).contains(hand.get(0)), "a claw first: " + hand);
        assertEquals(List.of(Integer.valueOf(24)), getHurts(BONE), "a thrown bone");
    }

    /**
     * Get the enemies that hurt the hero, in the order of the first hurt of each.
     *
     * @param where {@link #RISE} the hero on the skull as it rises, {@link #FEET} at the feet in the stand,
     *            {@link #HAND} where the hand strikes the ground, {@link #BONE} under a thrown bone.
     * @return The enemy indexes.
     */
    private static List<Integer> getHurts(int where)
    {
        final List<Integer> enemies = new ArrayList<>();
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(STAGE, SIZE)))
        {
            final StagePlay play = run.getPlay();
            final Actors actors = play.getActors();
            play.getSimulation().getEvents().addListener(event ->
            {
                if (event.getKind() == EventKind.HIT
                    && event.getTarget() == play.getHero(0)
                    && actors.exists(event.getSource()))
                {
                    final Integer enemy = Integer.valueOf(actors.get(event.getSource()).getRecord().getEnemy());
                    if (!enemies.contains(enemy))
                    {
                        enemies.add(enemy);
                    }
                }
            });
            run.step(0);
            switch (where)
            {
                case RISE -> holdSteps(run, 130, 388.0);
                case FEET ->
                {
                    holdSteps(run, 175, 150.0);
                    holdSteps(run, 25, 400.0);
                }
                case HAND ->
                {
                    for (int i = 0; i < WAIT && !isReady(getBoss(play), true, 20); i++)
                    {
                        hold(run, 300.0, GROUND);
                    }
                    holdSteps(run, 20, getBoss(play).getX() - 66.0);
                }
                default -> fightFromFirstFall(run);
            }
        }
        return enemies;
    }

    /**
     * Run steps with the hero at a place, his hearts full.
     *
     * @param run The run.
     * @param steps The steps.
     * @param x His middle, pixels.
     */
    private static void holdSteps(RouteSearch.Run run, int steps, double x)
    {
        for (int i = 0; i < steps; i++)
        {
            hold(run, x, GROUND);
        }
    }

    /**
     * Play from the first fall, the hero 150 pixels away from the boss, until it throws a bone; then the hero under the
     * bone once it is low, until it lands.
     *
     * @param run The run.
     */
    private static void fightFromFirstFall(RouteSearch.Run run)
    {
        final StagePlay play = run.getPlay();
        for (int i = 0; i < WAIT && (getBoss(play) == null || getBoss(play).getMode() != CrumblingBoss.STAND); i++)
        {
            hold(run, 150.0, GROUND);
        }
        final Actors actors = play.getActors();
        final long head = BossPart.get(actors).getBoss();
        actors.get(head).strike(getBoss(play).getHitPoints() / 3 + 1, Actor.LEFT);
        long bone = -1L;
        for (int i = 0; i < WAIT && bone < 0L; i++)
        {
            final double x = getBoss(play).getX();
            hold(run, x - 150.0 < 48.0 ? x + 150.0 : x - 150.0, GROUND);
            for (int j = 0; j < actors.getCount(); j++)
            {
                final long id = actors.getOrdered(j);
                if (actors.exists(id) && actors.get(id).getType() == CrumblingRegistry.LOBBED_SHOT)
                {
                    bone = id;
                }
            }
        }
        final double far = play.getSimulation().getTransformables().get(play.getHero(0)).getX();
        for (int i = 0; i < 60 && actors.exists(bone) && !actors.get(bone).isErased(); i++)
        {
            final boolean low = actors.getBottom(bone) < GROUND + Scale.toMeters(LOW);
            hold(run, Scale.toPixels(low ? actors.getCenterX(bone) : far), GROUND);
        }
    }

    /**
     * Test the pits: the hero who falls in the quicksand of a pit dies, while the boss stays on the table.
     */
    @Test
    void testPits()
    {
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(STAGE, SIZE)))
        {
            final StagePlay play = run.getPlay();
            run.step(0);
            play.place(0, 1.0, 6.0);
            for (int i = 0; i < 600 && play.getRestarts(0) == 0; i++)
            {
                run.step(0);
            }
            assertEquals(1, play.getRestarts(0), "drowned in the left pit");
            assertNotNull(getBoss(play));
        }
    }
}
