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
package com.b3dgs.lionheart.actor.part;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorOffsets;
import com.b3dgs.lionheart.actor.ActorSheet;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the passive part (docs/reference/specs/objects-swamp-tower.md, "Type 25: passive part").
 */
final class PartTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-9;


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
     * Make a part kind.
     * 
     * @return The kind.
     */
    private static ActorKind part()
    {
        return ActorFixture.kind(PartRegistry.PASSIVE_PART, 16, 16, 0, null, "move 4 1 loop");
    }

    /**
     * Test the sine table ({@code sinus}, "Root and sine"): 16384 x sin(2 pi i / 512), cut towards 0.
     */
    @Test
    void testSine()
    {
        assertEquals(0, PassivePart.sine(0));
        assertEquals(16_384, PassivePart.sine(128));
        assertEquals(11_585, PassivePart.sine(64));
        assertEquals(-16_384, PassivePart.sine(384));
        assertEquals(-11_585, PassivePart.sine(320));
    }

    /**
     * Test a part without mark (point 7): no animation, no bit chosen by itself; it stays where its owner puts it, its
     * flash goes down by 1 per step (point 5).
     */
    @Test
    void testStill()
    {
        final ActorKind kind = part();
        final ActorFixture play = new ActorFixture(kind);
        final long id = flush(play, play.create(kind, 5.0, 6.0));
        final Actor actor = play.getActors().get(id);
        assertEquals(0, actor.getBits());
        assertNull(actor.getAnimation().getChunk(), "the creator chooses the animation");
        actor.setFlashSteps(10);
        play.step(4);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(5.0, transformable.getX(), EPSILON);
        assertEquals(6.0, transformable.getY(), EPSILON);
        assertEquals(6, actor.getFlashSteps());
    }

    /**
     * Test a part without mark at the offset of its frame (point 7; objects.md, "GetOffset"): a piece of the tongue of
     * type 24 (1_x 32, {@code STAR} offset 0, 2) is drawn and touched 2 pixels under its place, on the line of the bar
     * of the tip, its place unchanged.
     */
    @Test
    void testStillFrameOffset()
    {
        final ActorKind plain = ActorFixture.kind(PartRegistry.PASSIVE_PART, 16, 3, 0, null, "star 1 1 once");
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
                                                                                    new int[] { 2 }))),
                                             plain.getFactory());
        final ActorFixture play = new ActorFixture(kind);
        final long id = flush(play, play.create(kind, 5.0, 6.0));
        final Actor actor = play.getActors().get(id);
        actor.getAnimation().start(Chunks.STAR);
        play.step(1);
        assertEquals(0.0, actor.getOffsetX(), EPSILON);
        assertEquals(-Scale.toMeters(2.0), actor.getOffsetY(), EPSILON, "2 pixels down");
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(6.0, transformable.getY(), EPSILON, "its place unchanged");
    }

    /**
     * Test the marks 0, 2 and 3 (points 2, 3 and 6): driven by the speed and the vertical offset its owner gives; the
     * animation every second step; disappears in the next step.
     */
    @Test
    void testMarks()
    {
        final ActorKind kind = part();
        final ActorFixture play = new ActorFixture(kind);
        final long id = flush(play, play.create(kind, 5.0, 6.0));
        final PassivePart part = play.behaviour(id, PassivePart.class);
        final Actor actor = play.getActors().get(id);
        actor.getAnimation().start(Chunks.MOVE);
        part.setMarks(PassivePart.DRIVEN | PassivePart.HALF_RATE);
        part.setSpeed(Scale.toMeters(1.0), -Scale.toMeters(2.0));
        part.setPartOffset(Scale.toMeters(3.0), -Scale.toMeters(4.0));
        play.step(4);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(5.0 + Scale.toMeters(4.0), transformable.getX(), EPSILON);
        assertEquals(6.0 - Scale.toMeters(8.0), transformable.getY(), EPSILON);
        assertEquals(0.0, actor.getOffsetX(), EPSILON, "the mark 2 reads only the vertical offset");
        assertEquals(-Scale.toMeters(4.0), actor.getOffsetY(), EPSILON);
        assertEquals(2, actor.getAnimation().getIndex(), "two advances in four steps");

        part.setMarks(PassivePart.DISAPPEAR);
        play.step(1);
        assertFalse(play.getSimulation().getWorld().isAlive(id));
    }

    /**
     * Test the trunk (mark 1, point 4): a hit makes the sound 7 and is told to its owner once; it wobbles by
     * {@code (sine >> 8) >> var14} pixels, the angle + 8 per step.
     */
    @Test
    void testTrunk()
    {
        final ActorKind kind = part();
        final ActorFixture play = new ActorFixture(kind);
        final long id = flush(play, play.create(kind, 5.0, 6.0));
        final PassivePart part = play.behaviour(id, PassivePart.class);
        final Actor actor = play.getActors().get(id);
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        part.setMarks(PassivePart.TRUNK);
        play.step(16);
        assertEquals(Scale.toMeters((PassivePart.sine(128) >> 8) >> 2), actor.getOffsetX(), EPSILON);
        assertEquals(ActorAnimation.END, part.getCode(), "no animation");
        play.takeEvents();
        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, 7));
        assertTrue(part.takeTrunkHit());
        assertFalse(part.takeTrunkHit());
    }
}
