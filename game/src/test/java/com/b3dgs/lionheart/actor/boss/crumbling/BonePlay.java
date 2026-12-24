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
package com.b3dgs.lionheart.actor.boss.crumbling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;

/**
 * A play of the boss of bones with the kinds of the stage {@code d-e}: the boss at its record, the hero held where a
 * test puts him (docs/remake/desert.md, "Boss").
 */
final class BonePlay
{
    /** The stage of the boss. */
    static final ResourceKey STAGE = new ResourceKey("worlds/desert/levels/d-e/stage.json");
    /** The enemy of the head. */
    static final int HEAD = 7;
    /** The enemy of the claw of the near hand. */
    static final int CLAW = 23;
    /** The enemy of the near hand. */
    static final int HAND = 21;
    /** The enemy of the near foot. */
    static final int FOOT = 17;
    /** The enemy of the skull. */
    static final int SKULL = 19;
    /** The middle of the feet of the record, pixels. */
    static final double START = 400.0;
    /** The ground line, meters. */
    static final double GROUND = 4.0;
    /** The type of the parts. */
    static final int PART = 25;
    /** Most bytes of the stage file. */
    private static final int MAX_BYTES = 1 << 16;
    /** The kinds of the stage, loaded once. */
    private static ActorSet set;

    /** The play. */
    private final ActorFixture play;
    /** The head. */
    private final long head;

    /**
     * Create the play and the boss at its record.
     *
     * @param sword The sword of the hero.
     * @param kept The hit points kept from a try, {@link BossPart#NONE} for none.
     */
    BonePlay(int sword, int kept)
    {
        play = new ActorFixture(1, getSet());
        play.getSimulation().getStock(0).setSword(sword);
        play.view(0, 0.0, 0.0);
        hero(START - 250.0);
        BossPart.get(play.getActors()).keep(kept);
        final ActorKind kind = getSet().getEnemy(HEAD);
        final double x = Scale.toMeters(START);
        final Placed placed = new Placed(1,
                                         HEAD,
                                         kind.getType(),
                                         new PlacedArea(x, GROUND - 1.0, 1.0, 1.0),
                                         Placed.NO_RECORD,
                                         0,
                                         0,
                                         new int[0]);
        head = play.getActors().create(kind, placed, x, GROUND, 0, false);
        play.getSimulation().getWorld().flush();
    }

    /**
     * Get the kinds of the stage of the boss.
     *
     * @return The kinds.
     */
    static synchronized ActorSet getSet()
    {
        if (set == null)
        {
            final Resources resources = Game.createResources();
            final JsonObject stage = new JsonReader().read(resources.readBytes(STAGE, MAX_BYTES), STAGE.path())
                                                     .asObject();
            final Map<Integer, ResourceKey> enemies = new TreeMap<>();
            final JsonObject actors = stage.get("actors").asObject();
            for (int i = 0; i < actors.size(); i++)
            {
                enemies.put(Integer.valueOf(actors.getKey(i)), new ResourceKey(actors.getValue(i).asString()));
            }
            final Map<String, ResourceKey> roles = new TreeMap<>();
            final JsonObject objects = stage.get("objects").asObject();
            for (int i = 0; i < objects.size(); i++)
            {
                roles.put(objects.getKey(i), new ResourceKey(objects.getValue(i).asString()));
            }
            set = ActorSet.load(resources, enemies, roles, new ActorCatalog()::getFactory);
        }
        return set;
    }

    /**
     * Put the hero on the ground line.
     *
     * @param x His middle, pixels.
     */
    void hero(double x)
    {
        play.hero(0, Scale.toMeters(x), GROUND);
    }

    /**
     * Run steps, the hearts of the hero full.
     *
     * @param count The steps.
     */
    void step(int count)
    {
        for (int i = 0; i < count; i++)
        {
            play.getSimulation().getStock(0).setHitPoints(play.getSimulation().getStock(0).getHearts());
            play.step(1);
        }
    }

    /**
     * Run at least one step, until the boss is in a mode at a frame.
     *
     * @param mode The mode.
     * @param frame The frame.
     * @param most The most steps.
     * @return The steps run.
     */
    int until(int mode, int frame, int most)
    {
        int steps = 0;
        do
        {
            step(1);
            steps++;
        }
        while (steps < most && !(getBoss().getMode() == mode && getBoss().getFrame() == frame));
        assertEquals(mode, getBoss().getMode(), "mode reached");
        return steps;
    }

    /**
     * Strike the skull.
     *
     * @param strength The strength.
     * @return {@code true} if the stroke counts.
     */
    boolean strike(int strength)
    {
        return play.getActors().get(head).strike(strength, Actor.LEFT);
    }

    /**
     * Get the behaviour of the head.
     *
     * @return The behaviour.
     */
    CrumblingBoss getBoss()
    {
        return play.behaviour(head, CrumblingBoss.class);
    }

    /**
     * Get the head.
     *
     * @return The object.
     */
    long getHead()
    {
        return head;
    }

    /**
     * Get the part of an enemy.
     *
     * @param enemy The enemy.
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    long getPart(int enemy)
    {
        final long[] parts = getBoss().getParts();
        final int index = enemy - HEAD - 1;
        return index < parts.length ? parts[index] : World.NO_OBJECT;
    }

    /**
     * Get the thrown bones alive.
     *
     * @return The objects.
     */
    List<Long> getShots()
    {
        final Actors actors = play.getActors();
        final List<Long> found = new ArrayList<>();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id)
                && !actors.get(id).isErased()
                && actors.get(id).getType() == CrumblingRegistry.LOBBED_SHOT)
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Get the box of an actor from the middle of the feet of the boss on the ground line.
     *
     * @param id The actor.
     * @return Left, right, bottom, top, pixels, y upwards.
     */
    double[] getBox(long id)
    {
        final Actors actors = play.getActors();
        final double x = getBoss().getX();
        return new double[]
        {
            Scale.toPixels(actors.getLeft(id)) - x,
            Scale.toPixels(actors.getRight(id)) - x,
            Scale.toPixels(actors.getBottom(id) - GROUND),
            Scale.toPixels(actors.getTop(id) - GROUND)
        };
    }

    /**
     * Get the play.
     *
     * @return The play.
     */
    ActorFixture getPlay()
    {
        return play;
    }

    /**
     * Get the actors.
     *
     * @return The actors.
     */
    Actors getActors()
    {
        return play.getActors();
    }

    /**
     * Tell if the boss won nothing yet: no victory.
     *
     * @return {@code true} before the victory.
     */
    boolean isFighting()
    {
        return !BossPart.get(play.getActors()).isVictory();
    }

    /**
     * Assert that an actor has bits or not.
     *
     * @param id The actor.
     * @param bits The bits.
     * @param has {@code true} if it has them.
     */
    void assertBits(long id, int bits, boolean has)
    {
        if (has)
        {
            assertTrue(play.getActors().get(id).has(bits));
        }
        else
        {
            assertFalse(play.getActors().get(id).has(bits));
        }
    }
}
