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
package com.b3dgs.lionheart.editor.theme;

import java.util.Locale;

/**
 * The hour of a theme: the key colours of the theme generator, {@code 0xRRGGBB}.
 */
public enum Hour
{
    /** Dawn: a pale violet sky, a warm and pale horizon. */
    DAWN(0x7766BB, 0xFFDDAA, 0xFFEECC, 0x665577, false),
    /** Day: a bright blue sky, a white horizon. */
    DAY(0x0055CC, 0xBBEEFF, 0xFFFFEE, 0x559999, true),
    /** Dusk: a violet sky, an orange horizon. */
    DUSK(0x221144, 0xEE7733, 0xFFAA66, 0x332255, false);

    /** Top of the sky. */
    private final int skyTop;
    /** Horizon of the sky. */
    private final int skyHorizon;
    /** Light, at the top of the lists of colour changes. */
    private final int light;
    /** Shade, at their last line. */
    private final int shade;
    /** Tell if the light source is the sun. */
    private final boolean sun;

    /**
     * Create an hour.
     * 
     * @param skyTop The top of the sky.
     * @param skyHorizon The horizon of the sky.
     * @param light The light.
     * @param shade The shade.
     * @param sun {@code true} for the sun in the sky, {@code false} for the light source of the base.
     */
    Hour(int skyTop, int skyHorizon, int light, int shade, boolean sun)
    {
        this.skyTop = skyTop;
        this.skyHorizon = skyHorizon;
        this.light = light;
        this.shade = shade;
        this.sun = sun;
    }

    /**
     * Get the names of the hours, as a file and a command write them.
     * 
     * @return The names.
     */
    static String[] names()
    {
        final Hour[] hours = values();
        final String[] names = new String[hours.length];
        for (int i = 0; i < names.length; i++)
        {
            names[i] = hours[i].getName();
        }
        return names;
    }

    /**
     * Get an hour by its name.
     * 
     * @param name The name, {@link #getName()}.
     * @return The hour.
     * @throws IllegalArgumentException If no hour has this name.
     */
    static Hour of(String name)
    {
        for (final Hour hour : values())
        {
            if (hour.getName().equals(name))
            {
                return hour;
            }
        }
        throw new IllegalArgumentException("Not an hour: " + name + ", one of " + String.join(", ", names()));
    }

    /**
     * Get the name of the hour.
     * 
     * @return The name, in lower case.
     */
    public String getName()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Get the top of the sky.
     * 
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getSkyTop()
    {
        return skyTop;
    }

    /**
     * Get the horizon of the sky.
     * 
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getSkyHorizon()
    {
        return skyHorizon;
    }

    /**
     * Get the light.
     * 
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getLight()
    {
        return light;
    }

    /**
     * Get the shade.
     * 
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getShade()
    {
        return shade;
    }

    /**
     * Tell if the light source is the sun ({@link SunPicture}).
     * 
     * @return {@code true} for the sun, {@code false} for the light source of the base.
     */
    public boolean hasSun()
    {
        return sun;
    }
}
