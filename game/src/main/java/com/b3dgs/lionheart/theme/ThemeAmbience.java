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

import java.util.Locale;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The ambience of a theme, its optional part {@code ambience}: what falls or floats in the air of the scene, under the
 * panel. It is in the picture only: nothing of the play reads it. The music is a rule of the stage, not of its theme.
 * 
 * <pre>
 * "ambience": {"kind": "snow", "density": 0.3, "color": "fff", "wind": -0.5}
 * "ambience": {"kind": "leaves", "density": 0.05, "wind": 0.8, "gusts": 0.6}
 * </pre>
 * 
 * @param kind The kind.
 * @param density The particles by square meter, a square meter being a tile, above 0 to {@value #MAX_DENSITY}.
 *            For a fog, its opacity where it is the thickest.
 * @param color The colour, {@code 0xRRGGBB}, {@link #SKY} for leaves without one.
 * @param wind The speed of the air, meters per second, positive to the right, at most {@value #MAX_WIND} on both sides,
 *            0 by default.
 * @param gusts The part of the wind and of the particles that comes and goes, slowly and at random, from 0, a steady
 *            ambience, the default, to 1, calms without any.
 */
public record ThemeAmbience(Kind kind, double density, int color, double wind, double gusts)
{
    /** The colour of the leaves that take the colour of the sky at their height: no colour in the file. */
    public static final int SKY = -1;
    /** Largest density: a view of 400 x 240 pixels then holds 375 particles. */
    public static final double MAX_DENSITY = 1.0;
    /** Largest speed of the air. */
    public static final double MAX_WIND = 10.0;
    /** Smallest density: about one particle in a view. */
    private static final double MIN_DENSITY = 0.002;
    /** Member of the kind. */
    private static final String MEMBER_KIND = "kind";
    /** Member of the density. */
    private static final String MEMBER_DENSITY = "density";
    /** Member of the colour. */
    private static final String MEMBER_COLOR = "color";
    /** Member of the wind. */
    private static final String MEMBER_WIND = "wind";
    /** Member of the gusts. */
    private static final String MEMBER_GUSTS = "gusts";

    /**
     * Create a steady ambience.
     * 
     * @param kind The kind.
     * @param density The particles by square meter.
     * @param color The colour, {@code 0xRRGGBB}.
     * @param wind The speed of the air, meters per second.
     */
    public ThemeAmbience(Kind kind, double density, int color, double wind)
    {
        this(kind, density, color, wind, 0.0);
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
        ThemeJson.checkMembers(object, MEMBER_KIND, MEMBER_DENSITY, MEMBER_COLOR, MEMBER_WIND, MEMBER_GUSTS);
        final Kind kind = readKind(object);
        return new ThemeAmbience(kind,
                                 ThemeJson.number(object, MEMBER_DENSITY, MIN_DENSITY, MAX_DENSITY),
                                 kind == Kind.LEAVES && !object.has(MEMBER_COLOR)
                                                                                  ? SKY
                                                                                  : ThemeJson.color(object,
                                                                                                    MEMBER_COLOR),
                                 ThemeJson.number(object, MEMBER_WIND, 0.0, -MAX_WIND, MAX_WIND),
                                 ThemeJson.number(object, MEMBER_GUSTS, 0.0, 0.0, 1.0));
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
        /** Sparks that rise: over a lava. */
        EMBERS,
        /** Grains that float, carried by the wind: a desert, a cave. */
        DUST,
        /** Leaves that fall from side to side, in the colours of the sky at their height: a forest. */
        LEAVES,
        /** Sheets of fog that drift over the tiles, the density being their opacity: a cave. */
        FOG,
        /** Drops behind the tiles, and before them where no roof is: a town. */
        RAIN,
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
