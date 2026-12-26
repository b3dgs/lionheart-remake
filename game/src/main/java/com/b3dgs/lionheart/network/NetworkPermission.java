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

/**
 * Permission of the player to reach the local network, on a system which asks him for it. He answers when he wants,
 * while the menu goes on: {@link #getAnswer()} is read at each step until then.
 */
public interface NetworkPermission
{
    /** The permission of a system which does not ask. */
    NetworkPermission FREE = new NetworkPermission()
    {
        @Override
        public void ask()
        {
            // Nothing to ask.
        }

        @Override
        public Answer getAnswer()
        {
            return Answer.GRANTED;
        }
    };

    /**
     * The answer of the player.
     */
    enum Answer
    {
        /** The local network can be used. */
        GRANTED,
        /** The question is shown. */
        AWAITED,
        /** The player refused, or the system without asking him again. */
        REFUSED
    }

    /**
     * Ask the player, unless he already gave the permission. A refusal of before is asked again.
     */
    void ask();

    /**
     * Get the answer to the last question.
     * 
     * @return The answer, {@link Answer#AWAITED} until the player gives one.
     */
    Answer getAnswer();
}
