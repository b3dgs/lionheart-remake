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
package com.b3dgs.lionheart.fight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.actor.chain.ChainRegistry;
import com.b3dgs.lionheart.actor.chain.SwingingPlatform;
import com.b3dgs.lionheart.actor.duel.DuelRegistry;
import com.b3dgs.lionheart.actor.duel.Duelist;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test of what the fight gives the actors of world 3 through the play ({@link Fights}): the look of the hero to the
 * duelist (docs/reference/specs/objects-swamp-tower.md, "Type 41: hooded fighter", "Defence") and his kneeling to the
 * swinging platform of mode 2 ("Type 36: swinging platform or ball", point 5).
 */
final class HeroLookPlayTest
{
    /** Index of the duelist in the set (3_x 28). */
    private static final int DUELIST = 28;
    /** Index of the post in the set (3_x 32). */
    private static final int POST = 32;
    /** Index of the swinging platform in the set. */
    private static final int SWING = 24;
    /** Middle of the hero, pixels. */
    private static final double HERO_X = 300.0;
    /** Left of the duelist, pixels: {@code d = heroX - 8 - x} is -40, in reach of the defence, out of the punch. */
    private static final double DUELIST_X = HERO_X - 16.0 - 8.0 + 40.0;
    /** Height of the duelist over its feet, pixels ({@code b} = 66). */
    private static final double DUELIST_HEIGHT = 66.0;
    /** Area of the duelist, pixels (parameter 1). */
    private static final int AREA = 160;
    /** Hit points of the duelist (parameter 2). */
    private static final int POINTS = 50;
    /** Centre of the swing, pixels. */
    private static final double SWING_X = 600.0;
    /** Top of the swing, pixels, y upwards. */
    private static final double SWING_TOP = 200.0;
    /** Left of the post alone, pixels. */
    private static final double POST_X = 400.0;
    /** Steps of a walk to the post. */
    private static final int WALK = 150;
    /** Steps of the sword raised before the guard. */
    private static final int RAISE = 6;
    /** Picture of a hero who stands (hero.md, "19. Picture", case 8: 11). */
    private static final int STAND = 11;

    /**
     * Load the kind of a type file of world 3.
     * 
     * @param name The name of the type file, without the folder.
     * @param type The type of its behaviour.
     * @return The kind.
     */
    private static ActorKind kind(String name, int type)
    {
        return ActorKind.load(DataExamples.resources(),
                              new ResourceKey("worlds/world-3/sprites/" + name),
                              new ActorCatalog().getFactory(type));
    }

    /**
     * Make the stage with a duelist and its post, the hero on the floor at its left.
     * 
     * @return The stage.
     */
    private static FightStage duelStage()
    {
        return new FightStage(Map.of(Integer.valueOf(DUELIST),
                                     kind("duelist-type.json", DuelRegistry.DUELIST),
                                     Integer.valueOf(POST),
                                     kind("barrier-type.json", DuelRegistry.BARRIER)),
                              Map.of(),
                              HERO_X,
                              FightStage.FLOOR);
    }

    /**
     * Create the duelist on the floor.
     * 
     * @param stage The stage.
     * @return Its behaviour.
     */
    private static Duelist duelist(FightStage stage)
    {
        final ActorKind kind = stage.actors().getSet().getEnemy(DUELIST);
        final double x = Scale.toMeters(DUELIST_X);
        final double top = Scale.toMeters(FightStage.FLOOR + DUELIST_HEIGHT);
        final Placed placed = new Placed(3,
                                         DUELIST,
                                         DuelRegistry.DUELIST,
                                         new PlacedArea(x, top - 4.0, 3.0, 4.0),
                                         0,
                                         0,
                                         0,
                                         new int[]
                                         {
                                             AREA, POINTS
                                         });
        final long id = stage.actors().create(kind, placed, x, top, 0, false);
        stage.simulation().getWorld().flush();
        return (Duelist) stage.actors().get(id).getBehaviour();
    }

    /**
     * Put the hero on guard: fire held for the steps of the sword raised, then one step of guard.
     * 
     * @param stage The stage.
     */
    private static void guard(FightStage stage)
    {
        stage.hold(Actions.ATTACK, true).step(RAISE + 1);
        assertEquals(FightRules.GUARD, stage.fighter().getCounter());
    }

    /**
     * A stroke of the hero who looks at the duelist makes it block (fightType not 0, "Defence").
     */
    @Test
    void testDuelistBlocks()
    {
        final FightStage stage = duelStage();
        stage.step(2);
        final Duelist duelist = duelist(stage);
        guard(stage);
        assertEquals(Duelist.WALK, duelist.getMode(), "no stroke yet");
        assertTrue(stage.hero().isRight());
        stage.hold(Actions.RIGHT, true).step(2);
        assertEquals(Strokes.FORWARD, stage.fighter().getType());
        assertEquals(Duelist.BLOCK, duelist.getMode(), "the play gives the stroke of the hero");
        assertEquals(25, duelist.getTimer());
        stage.close();
    }

    /**
     * The leg sweep (fightType 16) of the hero who looks at the duelist makes it jump ("Defence").
     */
    @Test
    void testDuelistJumpsTheSweep()
    {
        final FightStage stage = duelStage();
        stage.step(2);
        final Duelist duelist = duelist(stage);
        guard(stage);
        stage.hold(Actions.DOWN, true).step(1).hold(Actions.DOWN, false).step(1);
        assertTrue(stage.hero().isKneeling());
        assertEquals(Duelist.WALK, duelist.getMode());
        stage.hold(Actions.RIGHT, true).step(2);
        assertEquals(Strokes.SWEEP, stage.fighter().getType());
        assertEquals(Duelist.JUMP, duelist.getMode(), "the play gives the leg sweep");
        stage.close();
    }

    /**
     * The hero kneeling on the end piece of a swinging platform of mode 2 pumps it: the gravity of a kneeling hero.
     */
    @Test
    void testKneelingPumpsTheSwing()
    {
        final ActorKind swing = kind("swinging-platform-type.json", ChainRegistry.SWINGING_PLATFORM);
        final FightStage stage = new FightStage(Map.of(Integer.valueOf(SWING), swing),
                                                Map.of(SwingingPlatform.ROLE_CHAIN,
                                                       kind("chain-link-2-type.json", ChainRegistry.CHAIN_END),
                                                       SwingingPlatform.ROLE_PLATFORM,
                                                       kind("chain-link-5-type.json", ChainRegistry.CHAIN_END)),
                                                HERO_X,
                                                FightStage.FLOOR);
        final double x = Scale.toMeters(SWING_X);
        final double top = Scale.toMeters(SWING_TOP);
        final Placed placed = new Placed(3,
                                         SWING,
                                         ChainRegistry.SWINGING_PLATFORM,
                                         new PlacedArea(x, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         0,
                                         new int[]
                                         {
                                             200, 200, 0, 16, SwingingPlatform.PUMP, 1
                                         });
        final long id = stage.actors().create(swing, placed, x, top, 0, false);
        stage.simulation().getWorld().flush();
        final SwingingPlatform platform = (SwingingPlatform) stage.actors().get(id).getBehaviour();
        stage.step(1);
        final long end = platform.getParts()[1];
        for (int i = 0; i < 4; i++)
        {
            ride(stage, end);
        }
        assertTrue(stage.actors().get(end).getContacts().isStoodOn(), "the hero stands on the end piece");
        stage.hold(Actions.DOWN, true);
        for (int i = 0; i < 3; i++)
        {
            ride(stage, end);
        }
        assertTrue(stage.hero().isKneeling());
        assertTrue(stage.actors().get(end).getContacts().isStoodOn());
        final int before = platform.getSpeed();
        ride(stage, end);
        final int whole = platform.getAngle() >> 16;
        assertEquals(SwingingPlatform.accelerate(before, whole, SwingingPlatform.PUMP, true),
                     platform.getSpeed(),
                     "the play gives the kneeling of the hero");
        stage.close();
    }

    /**
     * The post behind the duelist stops the hero at its side and does not hurt him ("Type 42: post", BLOCKING;
     * collisions.md, "Contacts with the objects", second pass): his middle 4 pixels left of it, the right of his body
     * 1 pixel from it ({@code heroX = x1 - 20}). Its box is a trigger, not a solid.
     */
    @Test
    void testPostStopsTheHero()
    {
        final FightStage stage = new FightStage(HERO_X, FightStage.FLOOR);
        stage.step(2);
        final long post = stage.addActor("worlds/world-3/sprites/barrier-type.json",
                                         Placed.at(DuelRegistry.BARRIER,
                                                   Scale.toMeters(POST_X),
                                                   Scale.toMeters(FightStage.FLOOR), 0));
        stage.step(1);
        assertEquals(CollisionRole.NONE, stage.simulation().getCollidables().get(post).getRole());
        final int hearts = stage.fighter().stock.getHitPoints();
        stage.hold(Actions.RIGHT, true).step(WALK);
        final double left = Scale.toPixels(stage.actors().getLeft(post));
        assertEquals(left - 4.0, stage.x(), 1.0E-6, "stopped left of the post");
        assertEquals(hearts, stage.fighter().stock.getHitPoints(), "it never hurts");
        stage.close();
    }

    /**
     * The hero who walks into the post stands (regression of the owner play of world 3: he went on walking slowly):
     * the side of a blocking object puts his speed x at 0 before the picture of the step (hero.md, "18. Collisions",
     * 28284-28285), so the picture is the one of a hero without speed, 11 (hero.md, "19. Picture", case 8), at each
     * step the stick is held against it.
     */
    @Test
    void testPostStopsTheWalk()
    {
        final FightStage stage = new FightStage(HERO_X, FightStage.FLOOR);
        stage.step(2);
        stage.addActor("worlds/world-3/sprites/barrier-type.json",
                       Placed.at(DuelRegistry.BARRIER, Scale.toMeters(POST_X), Scale.toMeters(FightStage.FLOOR), 0));
        stage.step(1);
        stage.hold(Actions.RIGHT, true).step(WALK);
        assertStands(stage);
        stage.release().drop(POST_X + 40.0, FightStage.FLOOR).step(2);
        stage.hold(Actions.LEFT, true).step(WALK);
        assertStands(stage);
        stage.close();
    }

    /**
     * Check that the hero stands still against a blocking object, the stick held toward it, for a walk: his picture is
     * the one of a hero without speed, his column does not change (he creeps by less than a pixel between two
     * contacts).
     * 
     * @param stage The stage.
     */
    private static void assertStands(FightStage stage)
    {
        final double x = Math.floor(stage.x());
        for (int i = 0; i < WALK; i++)
        {
            stage.step(1);
            assertEquals(STAND, stage.hero().getPicture(), "he stands against the post");
            assertEquals(x, Math.floor(stage.x()), "he stays on the same column");
        }
    }

    /**
     * The post has no top to stand on (collisions.md, "Contacts with the objects", second pass: the top of a blocking
     * object is not a contact, the hero inside it is put at the side of his middle): dropped on it right of its
     * center, he ends right of it on the ground.
     */
    @Test
    void testPostHasNoTop()
    {
        final FightStage stage = new FightStage(HERO_X, FightStage.FLOOR);
        stage.step(2);
        final long post = stage.addActor("worlds/world-3/sprites/barrier-type.json",
                                         Placed.at(DuelRegistry.BARRIER,
                                                   Scale.toMeters(POST_X),
                                                   Scale.toMeters(FightStage.FLOOR), 0));
        stage.step(1);
        final double right = Scale.toPixels(stage.actors().getRight(post));
        final double center = Scale.toPixels(stage.actors().getCenterX(post));
        final double top = Scale.toPixels(stage.actors().getTop(post));
        stage.drop(center + 1.0, top + 2.0).step(WALK);
        assertEquals(right + 5.0, stage.x(), 1.0E-6, "put right of the post");
        assertTrue(stage.feet() < top - 1.0, () -> "on the ground beside the post, not on it: " + stage.feet());
        stage.close();
    }

    /**
     * Put the hero on the end piece and play one step.
     * 
     * @param stage The stage.
     * @param end The end piece.
     */
    private static void ride(FightStage stage, long end)
    {
        stage.drop(Scale.toPixels(stage.actors().getCenterX(end)), Scale.toPixels(stage.actors().getTop(end)));
        stage.step(1);
    }
}
