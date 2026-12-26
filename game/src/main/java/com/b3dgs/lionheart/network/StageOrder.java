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
 * Stage the host tells the guest to load, by numbers in the files that both have: no name and no path travels.
 * 
 * @param epoch The number of the stage in the session, from 0.
 * @param kind The kind of game.
 * @param story The number of the story in the list of the stories.
 * @param difficulty The number of the difficulty in the story.
 * @param stage The number of the stage in the story, for the version of the levels.
 * @param checkpoint The order of the checkpoint, -1 for the start.
 * @param amulet <code>true</code> when the amulet was found or the stage is a return to it.
 * @param passage The number of the passage to the stage, 0 for the loading picture.
 */
public record StageOrder(int epoch, GameKind kind, int story, int difficulty, int stage, int checkpoint, boolean amulet,
                         int passage)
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
     * Wire form of the order: every number in its range, else the message is refused.
     */
    static final class Codec implements MessageCodec<StageOrder>
    {
        /**
         * Create the wire form.
         */
        Codec()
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
            final GameKind game = GameKind.values()[kind];
            return new StageOrder(epoch, game, story, difficulty, stage, checkpoint, amulet, passage);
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
}
