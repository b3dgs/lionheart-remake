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

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * The ambiences that a generated theme may have, by name: one ambience of each kind, light enough to play through, to
 * be changed by hand in the theme file.
 */
final class ThemeAmbiences
{
    /** Snow, light, blown to the left. */
    private static final ThemeAmbience SNOW = new ThemeAmbience(ThemeAmbience.Kind.SNOW, 0.25, 0xFFFFFF, -0.6);
    /** Embers. */
    private static final ThemeAmbience EMBERS = new ThemeAmbience(ThemeAmbience.Kind.EMBERS, 0.12, 0xFFAA44, 0.3);
    /** Dust, blown to the right. */
    private static final ThemeAmbience DUST = new ThemeAmbience(ThemeAmbience.Kind.DUST, 0.3, 0xEEDDBB, 1.5);
    /** Leaves in the colours of the sky, blown to the right by gusts. */
    private static final ThemeAmbience LEAVES = new ThemeAmbience(ThemeAmbience.Kind.LEAVES,
                                                                  0.12,
                                                                  ThemeAmbience.SKY,
                                                                  0.8,
                                                                  0.5);
    /** Fog, pale. */
    private static final ThemeAmbience FOG = new ThemeAmbience(ThemeAmbience.Kind.FOG, 0.35, 0xCCDDDD, 0.0, 0.3);
    /** Rain by showers, blown to the left. */
    private static final ThemeAmbience RAIN = new ThemeAmbience(ThemeAmbience.Kind.RAIN, 0.8, 0xCCDDFF, -4.0, 0.6);
    /** Breaths of wind to the left. */
    private static final ThemeAmbience WIND = new ThemeAmbience(ThemeAmbience.Kind.WIND, 0.03, 0xDDFFFF, -7.0, 0.7);

    /**
     * Get the names of the ambiences, as a file and a command write them.
     * 
     * @return The names, {@value ThemeChoices#NO_AMBIENCE} first.
     */
    static String[] names()
    {
        final ThemeAmbience.Kind[] kinds = ThemeAmbience.Kind.values();
        final String[] names = new String[kinds.length + 1];
        names[0] = ThemeChoices.NO_AMBIENCE;
        for (int i = 0; i < kinds.length; i++)
        {
            names[i + 1] = kinds[i].getName();
        }
        return names;
    }

    /**
     * Get an ambience by its name.
     * 
     * @param name The name, one of {@link #names()}.
     * @return The ambience, {@code null} for {@value ThemeChoices#NO_AMBIENCE}.
     */
    static ThemeAmbience of(String name)
    {
        for (final ThemeAmbience ambience : new ThemeAmbience[]
        {
            SNOW, EMBERS, DUST, LEAVES, FOG, RAIN, WIND
        })
        {
            if (ambience.kind().getName().equals(name))
            {
                return ambience;
            }
        }
        return null;
    }

    /**
     * Write an ambience.
     * 
     * @param writer The writer.
     * @param ambience The ambience.
     */
    static void write(JsonWriter writer, ThemeAmbience ambience)
    {
        writer.beginObject()
              .name("kind")
              .value(ambience.kind().getName())
              .name("density")
              .value(ambience.density());
        if (ambience.color() != ThemeAmbience.SKY)
        {
            writer.name("color").value(ThemeColors.format(ambience.color()));
        }
        writer.name("wind").value(ambience.wind());
        if (ambience.gusts() > 0.0)
        {
            writer.name("gusts").value(ambience.gusts());
        }
        writer.endObject();
    }

    /**
     * No instance.
     */
    private ThemeAmbiences()
    {
        throw new UnsupportedOperationException();
    }
}
