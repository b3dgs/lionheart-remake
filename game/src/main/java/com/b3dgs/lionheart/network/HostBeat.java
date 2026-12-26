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
 * What the host says again and again beside the states of a stage: that it is there, between two stages and before the
 * first one too. A lost one is replaced by the next.
 * 
 * @param epoch The number of the last stage told, -1 for none.
 */
record HostBeat(int epoch)
{
    /**
     * Wire form of the beat.
     */
    static final class Codec implements MessageCodec<HostBeat>
    {
        /**
         * Create the wire form.
         */
        Codec()
        {
            super();
        }

        @Override
        public void write(NetWriter writer, HostBeat beat)
        {
            writer.writeVarInt(beat.epoch() + 1);
        }

        @Override
        public HostBeat read(NetReader reader)
        {
            final int epoch = reader.readVarInt();
            if (epoch < 0)
            {
                reader.fail();
            }
            return new HostBeat(Math.max(0, epoch) - 1);
        }
    }
}
