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
package com.b3dgs.lionheart.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.network.ContentHash;
import com.b3dgs.lionengine.network.NetReader;
import com.b3dgs.lionengine.network.NetWriter;

/**
 * Test the states shown and their wire form.
 */
final class ShownTest
{
    /** Size of the messages. */
    private static final int SIZE = 1024;

    /**
     * Create the test.
     */
    ShownTest()
    {
        super();
    }

    /**
     * Test that every kind is written and read back, at its limits too.
     */
    @Test
    void testRoundTrip()
    {
        for (final ShownKind kind : NetworkSchema.KINDS)
        {
            for (final boolean high : new boolean[]
            {
                false, true
            })
            {
                final Shown shown = new Shown(kind);
                for (final ShownField field : kind.getFields())
                {
                    shown.set(field, high ? Integer.MAX_VALUE : Integer.MIN_VALUE);
                    assertEquals(high ? field.high() : field.low(), shown.get(field));
                }
                final Shown other = new Shown(kind);
                final NetReader reader = write(shown, kind);
                kind.getTrait().codec().read(reader, other);
                assertFalse(reader.hasFailed());
                assertEquals(0, reader.getRemaining());
                kind.getFields().forEach(field -> assertEquals(shown.get(field), other.get(field)));
                other.reset();
                kind.getFields().forEach(field -> assertTrue(field.accepts(other.get(field))));
            }
        }
    }

    /**
     * Test that a value out of the range of its field refuses the message.
     */
    @Test
    void testOutOfRange()
    {
        for (final ShownKind kind : NetworkSchema.KINDS)
        {
            for (final ShownField wrong : kind.getFields())
            {
                final NetWriter writer = new NetWriter(SIZE);
                for (final ShownField field : kind.getFields())
                {
                    writer.writeSignedVarInt(field == wrong ? field.low() - 1 : field.low());
                }
                final NetReader reader = new NetReader(SIZE);
                reader.load(writer);
                final Shown shown = new Shown(kind);
                kind.getTrait().codec().read(reader, shown);
                assertTrue(reader.hasFailed());
                kind.getFields().forEach(field -> assertTrue(field.accepts(shown.get(field))));
            }
        }
    }

    /**
     * Test the values between two states: a place moves, a jump and the other fields do not.
     */
    @Test
    void testInterpolate()
    {
        final Shown from = new Shown(ShownActor.PLACE);
        final Shown to = new Shown(ShownActor.PLACE);
        final Shown out = new Shown(ShownActor.PLACE);
        to.set(ShownActor.COLUMN, 10);
        to.set(ShownActor.LINE, ShownCodec.LEAP + 1);
        assertTrue(ShownActor.PLACE.getTrait().codec().interpolate(from, to, 0.5, out));
        assertEquals(5, out.get(ShownActor.COLUMN));
        assertEquals(0, out.get(ShownActor.LINE));
        assertFalse(ShownPlay.PLAY.getTrait()
                                  .codec()
                                  .interpolate(new Shown(ShownPlay.PLAY),
                                               new Shown(ShownPlay.PLAY),
                                               0.5,
                                               new Shown(ShownPlay.PLAY)));
    }

    /**
     * Test the flags and that two kinds do not give the same version.
     */
    @Test
    void testKinds()
    {
        final Shown shown = new Shown(ShownHero.LOOK);
        shown.set(ShownHero.FLAGS, ShownHero.RIGHT | ShownHero.IN);
        assertTrue(shown.has(ShownHero.FLAGS, ShownHero.IN));
        assertFalse(shown.has(ShownHero.FLAGS, ShownHero.HIDDEN));
        final Set<Integer> hashes = new HashSet<>();
        for (final ShownKind kind : NetworkSchema.KINDS)
        {
            final ContentHash hash = new ContentHash();
            kind.addTo(hash);
            hashes.add(Integer.valueOf(hash.get()));
        }
        assertEquals(NetworkSchema.KINDS.size(), hashes.size());
        assertNotEquals(0, ShownHero.LOOK.getFields().size());
    }

    /**
     * Write a state.
     * 
     * @param shown The state.
     * @param kind The kind.
     * @return The message.
     */
    private static NetReader write(Shown shown, ShownKind kind)
    {
        final NetWriter writer = new NetWriter(SIZE);
        kind.getTrait().codec().write(shown, writer);
        final NetReader reader = new NetReader(SIZE);
        reader.load(writer);
        return reader;
    }
}
