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
 * Kind of game two machines play. Its name on the network is its lower case name, the only text a guest reads of a
 * host.
 */
public enum GameKind
{
    /** The story, together. */
    COOP,
    /** The duel. */
    VERSUS;

    /** Start of the names on the network. */
    private static final String PREFIX = "lionheart ";

    /**
     * Get the kind of a name on the network.
     * 
     * @param name The name of a server.
     * @return The kind, <code>null</code> for any other name.
     */
    static GameKind of(String name)
    {
        GameKind found = null;
        for (final GameKind kind : values())
        {
            if (kind.getServerName().equals(name))
            {
                found = kind;
            }
        }
        return found;
    }

    /**
     * Get the name on the network.
     * 
     * @return The name of the server.
     */
    String getServerName()
    {
        return PREFIX + getKey();
    }

    /**
     * Get the name in the strings files.
     * 
     * @return The end of the key.
     */
    public String getKey()
    {
        return this == COOP ? "coop" : "versus";
    }
}
