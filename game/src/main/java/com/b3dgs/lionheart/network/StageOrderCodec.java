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
 * Wire form of the order of a stage: every number in its range, else the message is refused.
 */
final class StageOrderCodec implements MessageCodec<StageOrder>
{
    /** Stages at most in a session. */
    private static final int EPOCHS = 1 << 20;
    /** Stories, difficulties and stages at most. */
    private static final int MOST = 255;
    /** Highest order of a checkpoint. */
    private static final int CHECKPOINTS = 65_535;
    /** Passages at most. */
    private static final int PASSAGES = 15;

    /**
     * Create the wire form.
     */
    StageOrderCodec()
    {
        super();
    }

    @Override
    public void write(NetWriter writer, StageOrder order)
    {
        writer.writeVarInt(order.epoch());
        writer.writeVarInt(order.kind().ordinal());
        writer.writeVarInt(order.story());
        writer.writeVarInt(order.difficulty());
        writer.writeVarInt(order.stage());
        writer.writeVarInt(order.checkpoint() + 1);
        writer.writeBoolean(order.amulet());
        writer.writeVarInt(order.passage());
        writer.writeBoolean(order.debug());
    }

    @Override
    public StageOrder read(NetReader reader)
    {
        final int epoch = readNumber(reader, EPOCHS);
        final int kind = readNumber(reader, GameKind.values().length - 1);
        final int story = readNumber(reader, MOST);
        final int difficulty = readNumber(reader, MOST);
        final int stage = readNumber(reader, MOST);
        final int checkpoint = readNumber(reader, CHECKPOINTS) - 1;
        final boolean amulet = reader.readBoolean();
        final int passage = readNumber(reader, PASSAGES);
        final boolean debug = reader.readBoolean();
        final GameKind game = GameKind.values()[kind];
        return new StageOrder(epoch, game, story, difficulty, stage, checkpoint, amulet, passage, debug);
    }

    /**
     * Read a number.
     * 
     * @param reader The reader, which fails on a number out of the range.
     * @param most The highest number.
     * @return The number, 0 when refused.
     */
    private static int readNumber(NetReader reader, int most)
    {
        final int value = reader.readVarInt();
        if (value < 0 || value > most)
        {
            reader.fail();
            return 0;
        }
        return value;
    }
}
