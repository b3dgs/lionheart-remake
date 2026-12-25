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
package com.b3dgs.lionheart.actor.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorOffsets;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorSheet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.part.PartRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the actors that rise from the ground or sink into it (docs/reference/specs/objects-swamp-tower.md, "Type 17:
 * spike", "Type 22: floating platform", "Type 24: alien with a tongue").
 */
final class GroundTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-9;
    /** Bits of a spike that hurts. */
    private static final int HURTS = Actor.CHECKING | Actor.DAMAGING;

    /**
     * Put an actor created by a test in the world at once, as the end of a step does.
     * 
     * @param play The play.
     * @param id The actor.
     * @return The actor.
     */
    private static long flush(ActorFixture play, long id)
    {
        play.getSimulation().getWorld().flush();
        return id;
    }
    /**
     * Make a record with an area.
     * 
     * @param type The type.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param width The width, meters.
     * @param height The height, meters.
     * @param params The parameters.
     * @return The record.
     */
    private static Placed placedRecord(int type, double x, double top, double width, double height, int... params)
    {
        return new Placed(1, type, type, new PlacedArea(x, top - height, width, height), 0, 0, 0, params);
    }

    /**
     * Test the spike ("Type 17: spike", timing): up 4 pixels in steps 1 and 2, still in steps 3 to 34, then 12 to 32
     * in steps 35 to 40 with the sound 17 in step 35; it hurts from 12 pixels; after the pause up, it sinks 1 pixel
     * per step and stops hurting in the step that starts at 16.
     */
    @Test
    void testSpike()
    {
        final ActorKind kind = ActorFixture.kind(GroundRegistry.SPIKE,
                                                 16,
                                                 32,
                                                 0,
                                                 "{\"peepSound\": 17}",
                                                 "star 1 1 once");
        final ActorFixture play = new ActorFixture(kind);
        final Placed placed = placedRecord(17, 5.0, 3.0, 1.0, 2.0, 50, 50);
        final long id = flush(play, play.getActors().create(kind, placed, 5.0, 3.0, 0, false));
        final Spike spike = play.behaviour(id, Spike.class);
        final Actor actor = play.getActors().get(id);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        play.step(1);
        assertEquals(3.0, actor.getClip(), EPSILON, "drawn only above the line y of its record");
        assertEquals(4, spike.getPos());
        play.step(1);
        assertEquals(Spike.PEEP, spike.getPos());
        assertEquals(0, actor.getBits());
        play.takeEvents();
        play.step(32);
        assertEquals(Spike.PEEP, spike.getPos(), "still in steps 3 to 34");
        assertEquals(0, play.countEvents(EventKind.SOUND, 17));
        play.step(1);
        assertEquals(12, spike.getPos(), "step 35");
        assertEquals(1, play.countEvents(EventKind.SOUND, 17));
        assertEquals(HURTS, actor.getBits());
        play.step(5);
        assertEquals(32, spike.getPos(), "step 40");
        assertEquals(3.0 + 2.0, transformable.getY(), EPSILON);

        play.step(49);
        assertEquals(32, spike.getPos(), "the pause up of 50 steps");
        play.step(1);
        assertEquals(31, spike.getPos());
        play.step(15);
        assertEquals(16, spike.getPos());
        assertEquals(HURTS, actor.getBits(), "hurts until the step that starts at 16");
        play.step(1);
        assertEquals(0, actor.getBits());
        play.step(15);
        assertEquals(0, spike.getPos(), "the descent takes 32 steps");
        assertEquals(3.0, transformable.getY(), EPSILON);
    }

    /**
     * Test the spike without the value of its effect: no sound (world 1 only).
     */
    @Test
    void testSpikeSilent()
    {
        final ActorKind kind = ActorFixture.kind(GroundRegistry.SPIKE, 16, 32, 0, null, "star 1 1 once");
        final ActorFixture play = new ActorFixture(kind);
        play.getActors().create(kind, placedRecord(17, 5.0, 3.0, 1.0, 2.0, 0, 0), 5.0, 3.0, 0, false);
        play.step(40);
        assertEquals(0, play.countEvents(EventKind.SOUND, 17));
    }

    /**
     * Test the floating platform ("Type 22: floating platform"): on the line of the water plus its base line; plus 1
     * per step with the hero, without limit (B14), minus 2 without; the picture down by half of it.
     */
    @Test
    void testSinkingPlatform()
    {
        final ActorKind kind = ActorFixture.kind(GroundRegistry.SINKING_PLATFORM, 32, 32, 1, null, "star 1 1 once");
        final ActorFixture play = new ActorFixture(kind);
        WaterLine.get(play.getActors()).set(2.0);
        final long id = flush(play, play.create(kind, 5.0, 6.0));
        play.step(1);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(2.0 + Scale.toMeters(1.0), transformable.getY(), EPSILON);

        final SinkingPlatform platform = play.behaviour(id, SinkingPlatform.class);
        final Actor actor = play.getActors().get(id);
        play.hero(0, 6.0, play.getActors().getTop(id));
        play.step(2);
        int sink = platform.getSink();
        for (int i = 0; i < 300; i++)
        {
            play.hero(0, 6.0, play.getActors().getTop(id));
            play.step(1);
            assertEquals(sink + 1, platform.getSink(), "step " + i);
            sink = platform.getSink();
        }
        assertTrue(sink > 300, "no limit");
        assertEquals(-Scale.toMeters(sink >> 1), actor.getOffsetY(), EPSILON);

        play.hero(0, -100.0, -100.0);
        play.step(2);
        sink = platform.getSink();
        play.step(1);
        assertEquals(sink - 2, platform.getSink());
        play.step(500);
        assertEquals(0, platform.getSink());
    }

    /**
     * Test the floating platform of world 3 ("Type 22: floating platform"): its picture is 8 pixels lower than its
     * place (objects.md, "GetOffset"), its box too, the sinking added below it.
     */
    @Test
    void testSinkingPlatformPictureOffset()
    {
        final ActorKind plain = ActorFixture.kind(GroundRegistry.SINKING_PLATFORM, 32, 16, 1, null, "star 1 1 once");
        final ActorSheet sheet = plain.getSheet();
        final ActorKind kind = new ActorKind(plain.getKey(),
                                             plain.getFile(),
                                             new ActorSheet(sheet.key(),
                                                            sheet.cellWidth(),
                                                            sheet.cellHeight(),
                                                            sheet.animations(),
                                                            Map.of("star",
                                                                   new ActorOffsets(0,
                                                                                    0,
                                                                                    new int[] { 0 },
                                                                                    new int[] { 8 }))),
                                             plain.getFactory());
        final ActorFixture play = new ActorFixture(kind);
        WaterLine.get(play.getActors()).set(2.0);
        final long id = flush(play, play.create(kind, 5.0, 6.0));
        play.step(1);
        final Actor actor = play.getActors().get(id);
        assertEquals(-Scale.toMeters(8.0), actor.getOffsetY(), EPSILON);

        play.hero(0, 6.0, play.getActors().getTop(id));
        play.step(3);
        final int sink = play.behaviour(id, SinkingPlatform.class).getSink();
        assertTrue(sink > 0);
        assertEquals(-Scale.toMeters(8.0 + (sink >> 1)), actor.getOffsetY(), EPSILON);
    }

    /**
     * Test the alien with a tongue looking left at the offsets of its frames ("Type 24: alien with a tongue", point 5;
     * objects.md, "GetOffset"): the pictures of the original looking left (1_x 31, {@code MOVE} part 2) are 14 pixels
     * right of those looking right, one line up once open, so that it rises from the same hole both ways; |depth| is
     * added down.
     */
    @Test
    void testTongueRiserLooksLeft()
    {
        final ActorKind plain = ActorFixture.kind(GroundRegistry.TONGUE_RISER,
                                                  48,
                                                  61,
                                                  0,
                                                  null,
                                                  "move 1 4 once",
                                                  "move-2 1 4 once",
                                                  "move-3 4 1 once",
                                                  "move-4 4 1 once",
                                                  "star 1 1 once",
                                                  "star-2 1 1 once");
        final ActorSheet sheet = plain.getSheet();
        final ActorOffsets left = new ActorOffsets(0, 0, new int[] { 14, 14, 14, 14 }, new int[] { 0, -1, -1, -1 });
        final ActorKind riser = new ActorKind(plain.getKey(),
                                              plain.getFile(),
                                              new ActorSheet(sheet.key(),
                                                             sheet.cellWidth(),
                                                             sheet.cellHeight(),
                                                             sheet.animations(),
                                                             Map.of("move-3", left, "move-4", left)),
                                              plain.getFactory());
        final ActorFixture play = new ActorFixture(1, new ActorSet(Map.of(Integer.valueOf(24), riser), Map.of()));
        final long id = flush(play, play.getActors()
                            .create(riser, placedRecord(24, 5.0, 6.0, 3.0, 4.0, 3, 20, 64, 4), 5.0, 6.0, 0, false));
        final TongueRiser alien = play.behaviour(id, TongueRiser.class);
        final Actor actor = play.getActors().get(id);
        play.step(2);
        assertEquals(0.0, actor.getOffsetX(), EPSILON, "hidden, the picture looking right");

        play.hero(0, 3.0, 2.0);
        play.step(1);
        assertEquals(TongueRiser.RISING, alien.getDepth());
        assertEquals(Scale.toMeters(14.0), actor.getOffsetX(), EPSILON, "looking left, 14 pixels right");
        assertEquals(-Scale.toMeters(TongueRiser.RISING), actor.getOffsetY(), EPSILON);
        play.step(17 + 3);
        assertEquals(0, alien.getDepth());
        assertEquals(Scale.toMeters(14.0), actor.getOffsetX(), EPSILON);
        assertEquals(Scale.toMeters(1.0), actor.getOffsetY(), EPSILON, "open, one line up");
    }

    /**
     * Test the alien with a tongue ("Type 24: alien with a tongue"): hidden, it comes when the hero is near, rises in
     * 17 steps, opens its mouth, puts out a tip and its pieces, waits, takes the hits on the tongue only; killed, the
     * tongue goes back and it goes down and stays hidden.
     */
    @Test
    void testTongueRiser()
    {
        final ActorKind riser = ActorFixture.kind(GroundRegistry.TONGUE_RISER,
                                                  48,
                                                  61,
                                                  0,
                                                  "{\"tipEnemy\": 33, \"pieceEnemy\": 32, \"tongueSound\": 19}",
                                                  "move 1 4 once",
                                                  "move-2 1 4 once",
                                                  "move-3 1 4 once",
                                                  "move-4 1 4 once",
                                                  "star 1 1 once",
                                                  "star-2 1 1 once");
        final ActorKind tip = ActorFixture.kind(PartRegistry.PASSIVE_PART, 16, 8, 0, null, "star 1 1 once");
        final ActorKind piece = ActorFixture.kind(PartRegistry.PASSIVE_PART, 16, 3, 0, null, "star 1 1 once");
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(24),
                                                                       riser,
                                                                       Integer.valueOf(33),
                                                                       tip,
                                                                       Integer.valueOf(32),
                                                                       piece),
                                                                Map.of()));
        final long id = flush(play, play.getActors()
                            .create(riser, placedRecord(24, 5.0, 6.0, 3.0, 4.0, 3, 20, 64, 4), 5.0, 6.0, 0, false));
        final TongueRiser alien = play.behaviour(id, TongueRiser.class);
        final Actor actor = play.getActors().get(id);
        play.step(2);
        assertEquals(TongueRiser.HIDDEN, alien.getDepth(), "the hero is far");
        assertEquals(6.0 - 4.0, actor.getClip(), EPSILON, "not drawn below the bottom of its area");

        play.hero(0, 5.0 + 1.5 + 2.0, 2.0);
        play.step(1);
        assertEquals(TongueRiser.RISING, alien.getDepth());
        play.step(17);
        assertEquals(0, alien.getDepth(), "coming up takes 17 steps");
        assertEquals(0, alien.getCount());
        play.step(4);
        assertEquals(1, alien.getCount(), "the mouth is open");
        assertNotEquals(0, actor.getBits() & Actor.DAMAGING);
        play.takeEvents();
        play.step(1);
        assertNotEquals(World.NO_OBJECT, alien.getTip());
        assertEquals(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE,
                     play.getActors().get(alien.getTip()).getBits(),
                     "the tip hurts from the step of its creation");
        assertEquals(1, play.countEvents(EventKind.SOUND, 19));
        play.step(10);
        assertEquals(-12, alien.getCount(), "out at 4n");
        assertEquals(20, alien.getPause());
        assertEquals(4, play.count(PartRegistry.PASSIVE_PART), "the tip and 3 pieces");
        final Transformable place = play.getSimulation().getTransformables().get(alien.getTip());
        assertEquals(5.0 + 3.0 + Scale.toMeters(4.0 * 9.0), place.getX(), EPSILON, "the tip at 4 (c - 2) of the base");

        actor.strike(2, Actor.RIGHT);
        play.step(2);
        assertEquals(4, actor.getHitPoints(), "a hit on the body does no damage");
        assertEquals(TongueRiser.FLASH_BODY - 1, actor.getFlashSteps());

        assertTrue(play.getActors().get(alien.getTip()).strike(4, Actor.RIGHT));
        play.step(2);
        assertEquals(0, actor.getHitPoints());
        assertEquals(-1, alien.getPause());
        play.step(100);
        assertEquals(0, play.count(PartRegistry.PASSIVE_PART), "the tongue went back");
        play.step(100);
        assertEquals(TongueRiser.HIDDEN, alien.getDepth(), "it stays hidden");
        assertEquals(0, actor.getBits() & Actor.DAMAGING);
    }

    /**
     * Test the height of the hero that makes the alien with a tongue come ("Type 24: alien with a tongue", point 2:
     * area bottom + 33 {@code >=} heroY): his feet 33 pixels under the bottom of its area do, 34 pixels do not.
     */
    @Test
    void testTongueRiserComesAtTheFeet()
    {
        for (final int under : new int[] { 33, 34 })
        {
            final ActorKind riser = ActorFixture.kind(GroundRegistry.TONGUE_RISER,
                                                      48,
                                                      61,
                                                      0,
                                                      null,
                                                      "move 1 4 once",
                                                      "move-2 1 4 once",
                                                      "move-3 4 1 once",
                                                      "move-4 4 1 once",
                                                      "star 1 1 once",
                                                      "star-2 1 1 once");
            final ActorFixture play = new ActorFixture(1, new ActorSet(Map.of(Integer.valueOf(24), riser), Map.of()));
            final long id = flush(play, play.getActors()
                                .create(riser, placedRecord(24, 5.0, 6.0, 3.0, 4.0, 3, 20, 64, 4), 5.0, 6.0, 0, false));
            play.step(2);
            play.hero(0, 3.0, 2.0 - Scale.toMeters(under));
            play.step(1);
            assertEquals(under == 33 ? TongueRiser.RISING : TongueRiser.HIDDEN,
                         play.behaviour(id, TongueRiser.class).getDepth(),
                         under + " pixels");
        }
    }
}
