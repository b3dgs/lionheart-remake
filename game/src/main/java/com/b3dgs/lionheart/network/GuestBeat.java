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

import com.b3dgs.lionengine.network.MessageCodec;
import com.b3dgs.lionengine.network.NetReader;
import com.b3dgs.lionengine.network.NetWriter;

/**
 * What the guest says again and again beside its buttons: that it is there, the stage it has loaded and its options of
 * the joystick, and if it runs with the debug view. A lost one is replaced by the next.
 * 
 * @param loaded The number of the last stage loaded, -1 for none.
 * @param jumpWithUp <code>true</code> to jump with up.
 * @param assistedJump <code>true</code> for the assisted jump.
 * @param debug <code>true</code> if the debug view is allowed to the game of the guest.
 */
public record GuestBeat(int loaded, boolean jumpWithUp, boolean assistedJump, boolean debug)
{
    /** The beat before any other. */
    static final GuestBeat NONE = new GuestBeat(-1, true, false, false);

    /**
     * Wire form of the beat.
     */
    static final class Codec implements MessageCodec<GuestBeat>
    {
        /**
         * Create the wire form.
         */
        Codec()
        {
            super();
        }

        @Override
        public void write(NetWriter writer, GuestBeat beat)
        {
            writer.writeVarInt(beat.loaded() + 1);
            writer.writeBoolean(beat.jumpWithUp());
            writer.writeBoolean(beat.assistedJump());
            writer.writeBoolean(beat.debug());
        }

        @Override
        public GuestBeat read(NetReader reader)
        {
            final int loaded = reader.readVarInt();
            if (loaded < 0)
            {
                reader.fail();
            }
            return new GuestBeat(Math.max(0, loaded) - 1,
                                 reader.readBoolean(),
                                 reader.readBoolean(),
                                 reader.readBoolean());
        }
    }
}
