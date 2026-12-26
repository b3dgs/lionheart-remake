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

import com.b3dgs.lionengine.network.DisconnectReason;
import com.b3dgs.lionengine.network.RejectReason;

/**
 * Why a session is over or could not start. Each has its text in the strings files; no text of the other machine is
 * ever shown.
 */
public enum SessionEnd
{
    /** The story ended. */
    FINISHED,
    /** The story ended, the amulet found. */
    FINISHED_AMULET,
    /** No try is left. */
    GAME_OVER,
    /** The other player left. */
    LEFT,
    /** Nothing was heard of the other machine for too long. */
    LOST,
    /** The host plays another version of the game. */
    VERSION,
    /** Two players are already there, or the game has begun. */
    FULL,
    /** No game answers at the address. */
    NO_ANSWER,
    /** The network cannot be used: the port is taken, or the system refuses it. */
    UNAVAILABLE,
    /** The other machine sent what the game does not understand. */
    BROKEN;

    /**
     * Get the end of a refused join.
     * 
     * @param reason The reason of the host.
     * @return The end.
     */
    static SessionEnd of(RejectReason reason)
    {
        return switch (reason)
        {
            case PROTOCOL_MISMATCH, GAME_MISMATCH, CONTENT_MISMATCH -> VERSION;
            default -> FULL;
        };
    }

    /**
     * Get the end of a session.
     * 
     * @param reason The reason.
     * @param text The text with it: the name of one of the first ends, else ignored.
     * @param joined <code>true</code> once the guest was in the game.
     * @return The end.
     */
    static SessionEnd of(DisconnectReason reason, String text, boolean joined)
    {
        final SessionEnd end;
        if (reason == DisconnectReason.KICKED)
        {
            end = ofText(text);
        }
        else if (reason == DisconnectReason.TIMEOUT)
        {
            end = joined ? LOST : NO_ANSWER;
        }
        else if (reason == DisconnectReason.PROTOCOL_ERROR || reason == DisconnectReason.OVERFLOW)
        {
            end = BROKEN;
        }
        else
        {
            end = LEFT;
        }
        return end;
    }

    /**
     * Get the end the host tells.
     * 
     * @param text The text.
     * @return The end, {@link #LEFT} for any other text.
     */
    private static SessionEnd ofText(String text)
    {
        SessionEnd told = LEFT;
        for (final SessionEnd end : values())
        {
            if (end.isTold() && end.name().equals(text))
            {
                told = end;
            }
        }
        return told;
    }

    /**
     * Check if the host tells this end to the guest, which plays its own end of the game.
     * 
     * @return <code>true</code> for the ends of a story.
     */
    public boolean isTold()
    {
        return this == FINISHED || this == FINISHED_AMULET || this == GAME_OVER;
    }
}
