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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * The ambiences that a generated theme may have, by name: one ambience of each kind, light enough to play through, to
 * be changed by hand in the theme file.
 */
final class ThemeAmbiences
{
    /** Registers of the tiles, the ones after being those of the hero. */
    private static final int REGISTERS = 16;
    /** The ambiences, each with the colours it would have, from the darkest tone to the lightest. */
    private static final List<Choice> CHOICES = List.of(
        // Snow, light, blown to the left
        new Choice(ThemeAmbience.Kind.SNOW, 0.25, -0.6, 0.0, 0xFFFFFF),
        // Embers of the water: cooled, the orange of a lava, a pale light
        new Choice(ThemeAmbience.Kind.EMBERS, 0.2, 0.0, 0.0, 0x774455, 0xAA5533, 0xDDDDCC),
        // Dust over the water, by puffs, blown to the right
        new Choice(ThemeAmbience.Kind.DUST, 1.5, 1.6, 0.5, 0x443322, 0xDDAA77, 0xEEDDBB),
        // Sand over the ground and breaths of wind, blown to the left
        new Choice(ThemeAmbience.Kind.SAND, 4.0, -4.0, 0.5, 0xAA8855, 0xEECC99, 0xFFEEDD),
        // Leaves, few at once, in the tones of the foliage of the swamp, blown to the right by gusts
        new Choice(ThemeAmbience.Kind.LEAVES,
                   0.0063,
                   0.8,
                   0.5,
                   0x000000,
                   0x222222,
                   0x444422,
                   0x446622,
                   0x669944,
                   0xCCCCCC),
        // Fog, pale
        new Choice(ThemeAmbience.Kind.FOG, 0.35, 0.0, 0.3, 0xCCDDDD),
        // Rain by showers, with storms, blown to the left
        new Choice(ThemeAmbience.Kind.RAIN, 0.6, -4.0, 0.6, 0x88AA99, 0xCCDDFF),
        // Drops from the ceilings: water, the lights in it, a gleam
        new Choice(ThemeAmbience.Kind.DROPS, 0.015, 0.0, 0.0, 0x000077, 0x555566, 0x888899, 0xCCCCCC),
        // Wisps, two tones of glow, green and blue, and a light heart
        new Choice(ThemeAmbience.Kind.WISPS, 0.00825, 0.0, 0.0, 0x445522, 0x335577, 0xCCCCCC),
        // Fireflies over the grounds, of the colour of sand
        new Choice(ThemeAmbience.Kind.FIREFLIES, 0.011, 0.0, 0.0, 0xCCAA88),
        // Breaths of wind to the left
        new Choice(ThemeAmbience.Kind.WIND, 0.033, -7.7, 0.7, 0xDDFFFF));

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
     * Get an ambience by its name, its tones being the registers of the tiles whose colours are the nearest to its own.
     * 
     * @param name The name, one of {@link #names()}.
     * @param palette The palette of the base of the theme, by register, {@code 0xRRGGBB}.
     * @return The ambience, {@code null} for {@value ThemeChoices#NO_AMBIENCE}.
     */
    static ThemeAmbience of(String name, int[] palette)
    {
        for (final Choice choice : CHOICES)
        {
            if (choice.kind().getName().equals(name))
            {
                final List<Integer> registers = new ArrayList<>();
                for (final int color : choice.colors())
                {
                    registers.add(Integer.valueOf(getNearest(palette, color)));
                }
                return new ThemeAmbience(choice.kind(),
                                         choice.density(),
                                         registers,
                                         choice.wind(),
                                         choice.gusts());
            }
        }
        return null;
    }

    /**
     * Get the register of the tiles whose colour is the nearest to another one. A register of the colour of the
     * register 0, the sky, is left out: the tiles have no use for it.
     * 
     * @param palette The palette, by register.
     * @param color The colour, {@code 0xRRGGBB}.
     * @return The register, 1 to 15.
     */
    private static int getNearest(int[] palette, int color)
    {
        int nearest = 1;
        int least = Integer.MAX_VALUE;
        for (int register = 1; register < Math.min(palette.length, REGISTERS); register++)
        {
            int distance = 0;
            for (int i = 0; i < ThemeColors.COMPONENTS; i++)
            {
                final int gap = ThemeColors.getComponent(palette[register], i) - ThemeColors.getComponent(color, i);
                distance += gap * gap;
            }
            if (palette[register] != palette[0] && distance < least)
            {
                nearest = register;
                least = distance;
            }
        }
        return nearest;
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
              .value(ambience.density())
              .name("registers")
              .beginArray();
        for (final Integer register : ambience.registers())
        {
            writer.value(register.intValue());
        }
        writer.endArray();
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

    /**
     * An ambience before the palette of its theme is known.
     * 
     * @param kind The kind.
     * @param density The density.
     * @param wind The wind.
     * @param gusts The gusts.
     * @param colors The colours of its tones, from the darkest one.
     */
    private record Choice(ThemeAmbience.Kind kind, double density, double wind, double gusts, List<Integer> colors)
    {
        /**
         * Create an ambience.
         * 
         * @param kind The kind.
         * @param density The density.
         * @param wind The wind.
         * @param gusts The gusts.
         * @param colors The colours of its tones, from the darkest one, {@code 0xRRGGBB}.
         */
        Choice(ThemeAmbience.Kind kind, double density, double wind, double gusts, Integer... colors)
        {
            this(kind, density, wind, gusts, List.of(colors));
        }
    }
}
