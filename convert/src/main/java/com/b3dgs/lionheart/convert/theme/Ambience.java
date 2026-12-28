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
package com.b3dgs.lionheart.convert.theme;

import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.level.Stage;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeAmbience.Kind;

/**
 * The ambience of a stage as the member {@code ambience} of its theme (docs/remake/themes.md, "Ambience"), an addition
 * of the remake by world: leaves in the swamp, fog in the spider cave, rain on the ancient town, dust over the lava,
 * fireflies in the forest, breaths of wind around the airship and the dragonfly, drops of water in the citadel that
 * floods, embers in the hall of Norka, wisps in the secret stage, sand over the desert, drops of water in Underworld.
 * Its colours are registers of the palette of the tiles.
 */
public final class Ambience
{
    /** Leaves of the trees in the tones of the foliage, black edge first, few at once, carried by gusts. */
    private static final ThemeAmbience SWAMP = new ThemeAmbience(Kind.LEAVES,
                                                                 0.0063,
                                                                 List.of(7, 6, 4, 3, 2, 1),
                                                                 0.8,
                                                                 0.5);
    /** Banks of fog in the light tone of the stones. */
    private static final ThemeAmbience CAVE = new ThemeAmbience(Kind.FOG, 0.44, List.of(2), 0.0, 0.3);
    /** Rain by showers, with storms, in the two light tones of the stones. */
    private static final ThemeAmbience TOWN = new ThemeAmbience(Kind.RAIN, 0.6, List.of(2, 1), -4.0, 0.6);
    /** Puffs of dust over the lava: dark stone, the orange and the yellow of its light on the stones. */
    private static final ThemeAmbience LAVA = new ThemeAmbience(Kind.DUST, 1.5, List.of(6, 2, 1), 1.6, 0.5);
    /** Fireflies of the forest at dusk, in the sand of the stones and of the trunks. */
    private static final ThemeAmbience FOREST = new ThemeAmbience(Kind.FIREFLIES, 0.011, List.of(2), 0.0);
    /** Breaths against the flight, of the dragonfly and of the airship. */
    private static final ThemeAmbience FLIGHT = new ThemeAmbience(Kind.WIND, 0.033, List.of(1), -7.7, 0.7);
    /** Drops of water from the beams of the citadel, fewer than in a cave: its dark stones and their lights. */
    private static final ThemeAmbience CITADEL = new ThemeAmbience(Kind.DROPS, 0.0088, List.of(5, 4, 2, 1), 0.0);
    /** Embers of the lava of the last stage: a cooled stone, the orange of its tiles, their pale light. */
    private static final ThemeAmbience NORKA = new ThemeAmbience(Kind.EMBERS, 0.2, List.of(8, 14, 1), 0.0);
    /** The last stage, that has another ambience than its world. */
    private static final String LAST = "7_2";
    /** The airship, that flies over the forest of its world. */
    private static final String AIRSHIP = "5_e";
    /** Sand of the desert, a shadow and two lights of its stones, against the way of the stages. */
    private static final ThemeAmbience DESERT = new ThemeAmbience(Kind.SAND, 4.0, List.of(4, 2, 1), -4.0, 0.5);
    /** Drops of water from the ceilings of Underworld, no wind there. */
    private static final ThemeAmbience UNDERWORLD = new ThemeAmbience(Kind.DROPS, 0.015, List.of(5, 28, 30, 22), 0.0);
    /** Wisps of the secret stage: the green of the plants, the blue of the roots, the light on both. */
    private static final ThemeAmbience SECRET = new ThemeAmbience(Kind.WISPS, 0.00825, List.of(12, 2, 1), 0.0);
    /** The ambience of each world of the original, from world 1. */
    private static final List<ThemeAmbience> WORLDS = List.of(SWAMP,
                                                              CAVE,
                                                              TOWN,
                                                              LAVA,
                                                              FOREST,
                                                              FLIGHT,
                                                              CITADEL,
                                                              SECRET);

    /**
     * Write the ambience of a stage of the original: the one of its world, but for the airship and the last
     * stage.
     * 
     * @param writer The writer, in the root of the theme.
     * @param stage The stage.
     */
    static void write(JsonWriter writer, Stage stage)
    {
        if (LAST.equals(stage.id()))
        {
            write(writer, NORKA);
        }
        else if (AIRSHIP.equals(stage.id()))
        {
            write(writer, FLIGHT);
        }
        else
        {
            write(writer, stage.world());
        }
    }

    /**
     * Write the ambience of a world.
     * 
     * @param writer The writer, in the root of the theme.
     * @param world The number of the world.
     */
    public static void write(JsonWriter writer, int world)
    {
        write(writer, WORLDS.get(world - 1));
    }

    /**
     * Write the ambience of the desert, the same at dawn, by day and at dusk.
     * 
     * @param writer The writer, in the root of the theme.
     */
    public static void writeDesert(JsonWriter writer)
    {
        write(writer, DESERT);
    }

    /**
     * Write the ambience of Underworld, the same in each of its stages.
     * 
     * @param writer The writer, in the root of the theme.
     */
    public static void writeUnderworld(JsonWriter writer)
    {
        write(writer, UNDERWORLD);
    }

    /**
     * Write an ambience.
     * 
     * @param writer The writer.
     * @param ambience The ambience.
     */
    private static void write(JsonWriter writer, ThemeAmbience ambience)
    {
        writer.name("ambience").beginObject();
        writer.name("kind").value(ambience.kind().getName());
        writer.name("density").value(ambience.density());
        writer.name("registers").beginArray();
        for (final Integer register : ambience.registers())
        {
            writer.value(register.intValue());
        }
        writer.endArray();
        writer.name("wind").value(ambience.wind());
        writer.name("gusts").value(ambience.gusts());
        writer.endObject();
    }

    /**
     * No instance.
     */
    private Ambience()
    {
        throw new UnsupportedOperationException();
    }
}
