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
package com.b3dgs.lionheart.actor.boss.phased;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * The play of the last fight for the tests: the kinds of the set of 7_2 with the values of their type files, a map of
 * 528 pixels high whose water is lava, one hero, a view over the arena.
 */
final class PhasedPlay
{
    /** Height of the map of 7_2, pixels. */
    static final int MAP_HEIGHT = 528;
    /** Enemy of the boss. */
    static final int BOSS = 0;
    /** Enemy of the flyer. */
    static final int FLYER = 9;
    /** Enemy of the statue. */
    static final int STATUE = 10;
    /** Enemy of the statue shot. */
    static final int LANDER_SHOT = 11;
    /** Enemy of a post. */
    static final int POST = 12;
    /** Enemy of a platform. */
    static final int PLATFORM = 13;
    /** Enemy of a ball. */
    static final int BALL = 14;
    /** Enemy of a homing shot. */
    static final int SHOT = 15;
    /** Type of a passive part. */
    static final int PART = 25;
    /** Type of the homing shot. */
    static final int SHOT_TYPE = 19;
    /** Values of the boss, as its type file. */
    static final String BOSS_VALUES = "{\"statue\": [12, 17, 4, 5, 563], \"empty\": [199, 26], \"statueEnemy\": 10,"
                                      + " \"statuePlace\": [200, 287], \"flyerEnemy\": 9, \"flyerPlace\": [208, 28],"
                                      + " \"parts\": [1, 8], \"platformEnemy\": 13, \"ballEnemy\": 14,"
                                      + " \"shotEnemy\": 15, \"happy\": 400, \"wholeFight\": true}";

    /** The fixture. */
    private final ActorFixture fixture;
    /** The fightType given by the look of the heroes. */
    private int fightType;
    /** The only hero who has this fight type, {@link World#NO_OBJECT} if each one has it. */
    private long fighter = World.NO_OBJECT;
    /** The strength of the last hitting step given by the look of the heroes, 0 for the one given with the hit. */
    private int strength;

    /**
     * Make a kind with its hit points.
     *
     * @param type The type.
     * @param width The width of its picture, pixels.
     * @param height The height, pixels.
     * @param hits The hit points.
     * @param values The values, JSON, {@code null} for none.
     * @param animations The animations.
     * @return The kind.
     */
    static ActorKind kind(int type, int width, int height, int hits, String values, String... animations)
    {
        final ActorKind kind = ActorFixture.kind(type, width, height, 0, values, animations);
        final ActorTypeFile file = kind.getFile();
        return new ActorKind(kind.getKey(),
                             new ActorTypeFile(type, file.sheet(), hits, file.box(), file.baseLine(), file.values()),
                             kind.getSheet(),
                             kind.getFactory());
    }

    /**
     * Create the play.
     */
    PhasedPlay()
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        enemies.put(Integer.valueOf(BOSS),
                    kind(PhasedRegistry.PHASED_BOSS,
                         64,
                         68,
                         269,
                         BOSS_VALUES,
                         "star 8 6 loop",
                         "warn 1 1 once",
                         "warn-2 18 1 once",
                         "warn-3 2 2 once",
                         "warn-4 2 2 once",
                         "warn-5 2 2 once",
                         "warn-6 21 1 once",
                         "gelo 34 2 once",
                         "die 47 1 loop",
                         "move 42 1 loop",
                         "jump 48 1 once",
                         "atck 8 2 loop"));
        for (int part = 1; part <= 8; part++)
        {
            enemies.put(Integer.valueOf(part), kind(PART, 16, 16, -1, null, "move 1 1 loop", "die 1 1 loop", "jump 1 1 once"));
        }
        enemies.put(Integer.valueOf(FLYER),
                    kind(PhasedRegistry.BOSS_FLYER,
                         48,
                         80,
                         120,
                         null,
                         "star 1 1 once",
                         "star-2 1 1 once",
                         "move 1 1 once",
                         "move-2 1 1 once",
                         "jump 4 5 once",
                         "jump-2 4 5 once",
                         "slid 1 1 once",
                         "slid-2 1 1 once",
                         "warn 1 1 once",
                         "warn-2 1 1 once",
                         "atck 1 1 once",
                         "atck-2 1 1 once",
                         "gehi 1 1 once",
                         "gehi-2 1 1 once"));
        enemies.put(Integer.valueOf(STATUE),
                    kind(PhasedRegistry.WALL_LANDER,
                         48,
                         64,
                         7,
                         "{\"shotEnemy\": 11}",
                         "warn 2 17 once",
                         "warn-2 1 10 once",
                         "warn-3 2 17 once",
                         "warn-4 1 10 once",
                         "move 1 1 once",
                         "star 1 1 once",
                         "star-2 1 1 once",
                         "slid 4 4 once",
                         "slid-2 4 4 once",
                         "turn 7 4 once",
                         "turn-2 7 4 once"));
        enemies.put(Integer.valueOf(LANDER_SHOT), kind(PhasedRegistry.LANDER_SHOT, 16, 16, -1, null, "move 3 4 loop"));
        enemies.put(Integer.valueOf(POST), kind(PhasedRegistry.POST, 16, 96, -1, null, "star 1 1 once"));
        enemies.put(Integer.valueOf(PLATFORM), kind(PhasedRegistry.THROWN_PLATFORM, 16, 16, -1, null, "move 3 8 loop"));
        enemies.put(Integer.valueOf(BALL), kind(PhasedRegistry.SCATTER_BALL, 16, 16, -1, null, "move 1 1 once"));
        enemies.put(Integer.valueOf(SHOT), kind(SHOT_TYPE, 9, 9, 1, null, "move 4 4 loop"));
        final ActorSet set = new ActorSet(enemies, Map.of());
        fixture = new ActorFixture(1, set);
        fixture.view(0, 0.0, Scale.toMeters(MAP_HEIGHT - 480.0));
        final Actors actors = fixture.getActors();
        LevelHeight.get(actors).set(Scale.toMeters(MAP_HEIGHT));
        WaterLine.get(actors).setWater(MAP_HEIGHT, MAP_HEIGHT, 5, 0);
        BossPart.get(actors).start(set, MAP_HEIGHT);
        PhasedBoss.setUp(actors);
        HeroSight.get(actors).setLook(new HeroLook()
        {
            @Override
            public boolean isFacingRight(long hero)
            {
                return true;
            }

            @Override
            public int getFightType(long hero)
            {
                return fighter == World.NO_OBJECT || hero == fighter ? fightType : 0;
            }

            @Override
            public int getStrength(long hero)
            {
                return strength;
            }

            @Override
            public boolean isPushed(long hero)
            {
                return false;
            }
        });
        hero(100, 447);
    }

    /**
     * Get the fixture.
     *
     * @return The fixture.
     */
    ActorFixture getFixture()
    {
        return fixture;
    }

    /**
     * Get the actors.
     *
     * @return The actors.
     */
    Actors getActors()
    {
        return fixture.getActors();
    }

    /**
     * Get the fight.
     *
     * @return The fight.
     */
    PhasedFight getFight()
    {
        return PhasedFight.get(fixture.getActors());
    }

    /**
     * Set the only hero who gives the stroke of {@link #setFightType(int)}.
     *
     * @param fighter The hero, {@link World#NO_OBJECT} for each one.
     */
    void setFighter(long fighter)
    {
        this.fighter = fighter;
    }

    /**
     * Set the stroke of the heroes.
     *
     * @param fightType The {@code fightType}.
     */
    void setFightType(int fightType)
    {
        this.fightType = fightType;
    }

    /**
     * Set the strength of the last hitting step of the heroes, 0 for the one given with the hit.
     *
     * @param strength The strength ({@code currHitStrength}).
     */
    void setStrength(int strength)
    {
        this.strength = strength;
    }

    /**
     * Place the hero.
     *
     * @param heroX His {@code heroX}, pixels.
     * @param feet His feet, pixels from the top of the map.
     */
    void hero(int heroX, int feet)
    {
        fixture.hero(0, Scale.toMeters(heroX + 16.0), Scale.toMetersY(feet, MAP_HEIGHT));
    }

    /**
     * Place a record of the set.
     *
     * @param enemy The enemy index.
     * @param x The left, pixels.
     * @param y The top, pixels from the top of the map.
     * @param params The parameters.
     * @return The object.
     */
    long place(int enemy, int x, int y, int... params)
    {
        final Actors actors = fixture.getActors();
        final ActorKind kind = actors.getSet().getEnemy(enemy);
        final double left = Scale.toMeters(x);
        final double top = Scale.toMetersY(y, MAP_HEIGHT);
        final Placed placed = new Placed(enemy + 1,
                                         enemy,
                                         kind.getType(),
                                         new PlacedArea(left, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         params);
        final long id = actors.create(kind, placed, left, top, 0, false);
        fixture.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Run steps.
     *
     * @param count The steps.
     */
    void step(int count)
    {
        fixture.step(count);
    }

    /**
     * Run steps until the fight is in a state.
     *
     * @param state The state.
     * @param max The most steps.
     * @return The steps run.
     */
    int until(int state, int max)
    {
        int steps = 0;
        while (getFight().getState() != state && steps < max)
        {
            fixture.step(1);
            steps++;
        }
        assertEquals(state, getFight().getState(), "state reached");
        return steps;
    }

    /**
     * Find the first object alive of a type.
     *
     * @param type The type.
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    long find(int type)
    {
        final Actors actors = fixture.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && !actors.get(id).isErased() && actors.get(id).getType() == type)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Kill the flyer by strikes of 200.
     *
     * @param max The most steps.
     * @return The steps run.
     */
    int killFlyer(int max)
    {
        final Actors actors = fixture.getActors();
        final long flyer = getFight().getFlyer();
        int steps = 0;
        while (actors.exists(flyer) && steps < max)
        {
            actors.get(flyer).strike(200, Actor.RIGHT);
            fixture.step(1);
            steps++;
        }
        assertFalse(actors.exists(flyer), "the flyer is dead");
        return steps;
    }

    /**
     * Give the statue its 7 points, one each 20 steps.
     */
    void killStatue()
    {
        int steps = 0;
        while (!getFight().isStatueDead() && steps < 1000)
        {
            if (steps % 20 == 0)
            {
                getFight().hitStatue();
            }
            fixture.step(1);
            steps++;
        }
        assertTrue(getFight().isStatueDead(), "the statue is dead");
    }

    /**
     * Tell if the earthquake was asked for since the last call.
     *
     * @return {@code true} if asked for.
     */
    boolean takeEarthquake()
    {
        return BossPart.get(fixture.getActors()).takeEarthquake();
    }

}
