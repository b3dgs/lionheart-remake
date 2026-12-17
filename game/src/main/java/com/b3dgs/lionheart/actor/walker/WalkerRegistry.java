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
package com.b3dgs.lionheart.actor.walker;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: creatures of the ground: they walk, crawl or wait on it. Owner: batch G08. Specs:
 * docs/reference/specs/objects-common.md, one section per type.
 */
public final class WalkerRegistry implements ActorRegistry
{
    /** Type 3: walks between two columns and jumps over holes (section "Type 3: Jabberwalky"). */
    public static final int HOLE_JUMPER = 3;
    /** Type 4: crawls around blocks, can be walked on, never hurts (section "Type 4: moon bug"). */
    public static final int BLOCK_CRAWLER = 4;
    /** Type 7: turns at walls, slides down steep slopes and falls into holes (section "Type 7: Godzilla"). */
    public static final int SLOPE_WALKER = 7;
    /** Type 8: eats the hero who stands on it, harmless from the side (section "Type 8: Mampfer"). */
    public static final int EATER = 8;
    /** Class of the behaviour HoleJumper. */
    private static final String HOLE_JUMPER_CLASS = "HoleJumper";
    /** Class of the behaviour BlockCrawler. */
    private static final String BLOCK_CRAWLER_CLASS = "BlockCrawler";
    /** Class of the behaviour SlopeWalker. */
    private static final String SLOPE_WALKER_CLASS = "SlopeWalker";
    /** Class of the behaviour Eater. */
    private static final String EATER_CLASS = "Eater";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(HOLE_JUMPER), HOLE_JUMPER_CLASS);
        classes.put(Integer.valueOf(BLOCK_CRAWLER), BLOCK_CRAWLER_CLASS);
        classes.put(Integer.valueOf(SLOPE_WALKER), SLOPE_WALKER_CLASS);
        classes.put(Integer.valueOf(EATER), EATER_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public WalkerRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
