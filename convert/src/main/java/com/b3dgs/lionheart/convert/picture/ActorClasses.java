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
package com.b3dgs.lionheart.convert.picture;

import java.util.HashMap;
import java.util.Map;

/**
 * The class of each type of actor: the column {@code tactic} of {@code original/enemies.tsv} to the name of its class
 * in the table of the actors of {@code docs/architecture.md}, lowercase and hyphenated. It names the sheets of the
 * sprites.
 */
final class ActorClasses
{
    /** Types written as {@code type:class}. */
    private static final String[] TYPES =
    {
        "0:path-platform", "2:freezable-platform", "3:hole-jumper", "4:block-crawler",
        "5:pickup", "6:target", "7:slope-walker", "8:eater",
        "10:explosion", "11:explosion", "12:checkpoint", "13:generator",
        "14:breakable-tiles", "15:breakable-part", "16:debris", "17:spike",
        "18:timed-shooter", "19:shot", "20:nest", "21:jumping-shooter",
        "22:sinking-platform", "23:straight-flyer", "24:tongue-riser", "25:passive-part",
        "26:shuttle-flyer", "27:dropping-climber", "28:hunting-climber", "29:ball-launcher",
        "30:bouncing-ball", "31:lid-shooter", "32:arc-shot", "33:wall-cannon",
        "34:rotating-chain", "35:chain-link", "36:swinging-platform", "37:chain-link",
        "38:pickup", "39:pickup", "40:pickup", "41:duelist",
        "42:barrier", "43:hiding-thrower", "44:thrown-stone", "45:brood-boss",
        "46:egg", "47:hatchling", "48:fountain", "49:fountain-piece",
        "50:fountain-stone", "51:flutterer", "52:following-box", "53:rising-explosion",
        "54:pickup", "55:burning-platform", "56:fire-arc", "57:arc-ball",
        "58:segmented-boss", "59:floating-stone", "60:pickup", "61:charger",
        "62:stream-marker", "63:spitting-head", "64:leaper", "65:turret-head",
        "66:catapult", "67:catapult-stone", "68:barrel-thrower", "69:barrel",
        "70:blast", "71:laser", "72:laser-flash", "73:laser-flash",
        "74:laser-dust", "75:diving-flyer", "76:area-guard", "77:phased-boss",
        "78:boss-flyer", "79:wall-lander", "80:lander-shot", "81:post",
        "82:mount", "83:aiming-flyer", "84:circling-shooter", "85:dropped-ball",
        "86:mount-fire-ball", "87:thrown-platform", "88:scatter-ball", "89:neck-head",
        "90:wave-flyer", "91:magic-caster", "92:fire-spitter", "93:turning-fire-spitter",
        "94:crossing-flyer", "95:drifting-mine", "96:delayed-explosion", "97:magic-fire",
        "98:head-beam", "99:grenade-thrower", "100:grenade", "101:weak-point",
    };
    /** The classes by type. */
    private static final Map<Integer, String> CLASSES = new HashMap<>();

    static
    {
        for (final String type : TYPES)
        {
            final int colon = type.indexOf(':');
            CLASSES.put(Integer.valueOf(type.substring(0, colon)), type.substring(colon + 1));
        }
    }

    /**
     * Get the class of a type.
     * 
     * @param type The type, the column {@code tactic}.
     * @return The name of the class, lowercase and hyphenated.
     * @throws IllegalArgumentException If the type is not in the table of the actors.
     */
    static String of(int type)
    {
        final String name = CLASSES.get(Integer.valueOf(type));
        if (name == null)
        {
            throw new IllegalArgumentException("Type of actor without a class: " + type);
        }
        return name;
    }

    /**
     * Create the helper, never used.
     */
    private ActorClasses()
    {
        throw new UnsupportedOperationException();
    }
}
