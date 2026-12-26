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
package com.b3dgs.lionheart.theme;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The ambience of a theme, its optional part {@code ambience}: what falls or floats in the air of the scene, under the
 * panel. It is in the picture only: nothing of the play reads it. The music is a rule of the stage, not of its theme.
 * 
 * <pre>
 * "ambience": {"kind": "snow", "density": 0.3, "registers": [2, 1], "wind": -0.5}
 * "ambience": {"kind": "leaves", "density": 0.0063, "registers": [7, 6, 4, 3, 2, 1], "wind": 0.8}
 * </pre>
 * 
 * @param kind The kind.
 * @param density The particles by square meter, a square meter being a tile, above 0 to {@value #MAX_DENSITY}.
 *            For leaves, those in the air of a view with trees, on average; for a rain, those of the strongest
 *            one; for a dust or a sand, the grains just over their floor in each of two depths, where they are the
 *            thickest; for drops, the places that drip at once; for wisps, those that live
 *            at once where all is open air; for fireflies, those that shine at once in a view with a ground; for
 *            embers, those in the air, as if all were in the 10 meters over the lava; for a fog, the opacity of a
 *            cloud where it is the thickest.
 * @param registers The registers of the palette of the tiles that it is drawn with, from the darkest tone to the
 *            lightest: what it draws has the colours of the tiles on its lines, whatever changes them.
 * @param wind The speed of the air, meters per second, positive to the right, at most {@value #MAX_WIND} on both sides,
 *            0 by default.
 * @param gusts The part of the wind and of the particles that comes and goes, slowly and at random, from 0, a steady
 *            ambience, the default, to 1, calms without any.
 */
public record ThemeAmbience(Kind kind, double density, List<Integer> registers, double wind, double gusts)
{
    /** Largest density: a view of 400 x 240 pixels then holds 1,500 particles. */
    public static final double MAX_DENSITY = 4.0;
    /** Largest speed of the air. */
    public static final double MAX_WIND = 10.0;
    /** Smallest density: about one particle in a view. */
    private static final double MIN_DENSITY = 0.002;
    /** Member of the kind. */
    private static final String MEMBER_KIND = "kind";
    /** Member of the density. */
    private static final String MEMBER_DENSITY = "density";
    /** Member of the registers. */
    private static final String MEMBER_REGISTERS = "registers";
    /** Most registers. */
    private static final int MAX_REGISTERS = 8;
    /** Member of the wind. */
    private static final String MEMBER_WIND = "wind";
    /** Member of the gusts. */
    private static final String MEMBER_GUSTS = "gusts";

    /**
     * Create an ambience.
     * 
     * @param kind The kind.
     * @param density The particles by square meter.
     * @param registers The registers, from the darkest tone to the lightest, one or more.
     * @param wind The speed of the air, meters per second.
     * @param gusts The part of the wind and of the particles that comes and goes.
     */
    public ThemeAmbience
    {
        registers = List.copyOf(registers);
    }

    /**
     * Create a steady ambience.
     * 
     * @param kind The kind.
     * @param density The particles by square meter.
     * @param registers The registers, from the darkest tone to the lightest, one or more.
     * @param wind The speed of the air, meters per second.
     */
    public ThemeAmbience(Kind kind, double density, List<Integer> registers, double wind)
    {
        this(kind, density, registers, wind, 0.0);
    }

    /**
     * Read the ambience.
     * 
     * @param ambience The part of the theme file.
     * @return The ambience.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static ThemeAmbience read(JsonValue ambience)
    {
        final JsonObject object = ThemeJson.object(ambience);
        ThemeJson.checkMembers(object, MEMBER_KIND, MEMBER_DENSITY, MEMBER_REGISTERS, MEMBER_WIND, MEMBER_GUSTS);
        return new ThemeAmbience(readKind(object),
                                 ThemeJson.number(object, MEMBER_DENSITY, MIN_DENSITY, MAX_DENSITY),
                                 readRegisters(object),
                                 ThemeJson.number(object, MEMBER_WIND, 0.0, -MAX_WIND, MAX_WIND),
                                 ThemeJson.number(object, MEMBER_GUSTS, 0.0, 0.0, 1.0));
    }

    /**
     * Read the registers.
     * 
     * @param object The part of the theme file.
     * @return The registers, from 1: the register 0 is the sky, seen through the tiles.
     */
    private static List<Integer> readRegisters(JsonObject object)
    {
        final JsonArray array = ThemeJson.array(object, MEMBER_REGISTERS);
        if (array.size() == 0 || array.size() > MAX_REGISTERS)
        {
            throw ThemeJson.refuse(object.get(MEMBER_REGISTERS), "From 1 to " + MAX_REGISTERS + " registers expected");
        }
        final List<Integer> registers = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++)
        {
            final JsonValue value = array.get(i);
            if (value.getKind() != JsonValue.Kind.LONG
                || value.asLong() < 1
                || value.asLong() >= ThemeColor.REGISTER_COUNT)
            {
                throw ThemeJson.refuse(value, "A register from 1 to " + (ThemeColor.REGISTER_COUNT - 1) + " expected");
            }
            registers.add(Integer.valueOf(value.asInt()));
        }
        return registers;
    }

    /**
     * Get the register of a tone.
     * 
     * @param tone The tone, 0 for the darkest one.
     * @param tones The number of tones of the drawing: the registers of the theme are spread over them, and a drawing
     *            of one tone has the last register.
     * @return The register of the palette of the tiles.
     */
    public int getRegister(int tone, int tones)
    {
        final int last = registers.size() - 1;
        final int index = tones < 2 ? last : (int) Math.round((double) tone * last / (tones - 1));
        return registers.get(index).intValue();
    }

    /**
     * Read the kind.
     * 
     * @param object The part of the theme file.
     * @return The kind.
     */
    private static Kind readKind(JsonObject object)
    {
        final String name = ThemeJson.text(object, MEMBER_KIND);
        for (final Kind kind : Kind.values())
        {
            if (kind.getName().equals(name))
            {
                return kind;
            }
        }
        throw ThemeJson.refuse(object.get(MEMBER_KIND), "Unknown ambience: " + name);
    }

    /**
     * The kinds of ambience.
     */
    public enum Kind
    {
        /** Flakes that fall: a cold land. */
        SNOW,
        /** Sparks that a lava throws, alone or by bursts, that rise, cool and go out: the hall of a volcano. */
        EMBERS,
        /** Grains and low clouds by puffs over the water or the lava, the thinner the higher, the density over it. */
        DUST,
        /** The dust of a desert, that runs low over the ground, and breaths of wind. */
        SAND,
        /** Leaves of the trees that fall now and then, from side to side: a forest. */
        LEAVES,
        /** Banks of fog on the ground, here and there, the density being their opacity: a cave. */
        FOG,
        /** Drops by showers, the density being the one of the strongest, with lightnings at times: a town. */
        RAIN,
        /** Drops that fall from the ceilings now and then, the density being the places that drip at once: a cave. */
        DROPS,
        /** Small lights that wander in the open air and pulse, the density being those at once: a dark garden. */
        WISPS,
        /** Small lights over the grounds that shine now and then, dark in between: a forest at dusk. */
        FIREFLIES,
        /** Lines that run with the wind: a flight. */
        WIND;

        /**
         * Get the name of the kind, as a theme file writes it.
         * 
         * @return The name, in lower case.
         */
        public String getName()
        {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
