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
import com.b3dgs.lionheart.core.Rgb12;
import com.b3dgs.lionheart.theme.ThemePulse;
import com.b3dgs.lionheart.theme.ThemePulse.Stop;

/**
 * The red pulse of 7_2 as the member {@code pulse} of its theme (docs/reference/specs/camera-display.md, "Red pulse of
 * 7_2"): the colour 11 of the tiles and of the objects over the lava, a red of 1 to 4 of 15. The palette of the stage
 * keeps its own colour 11, {@code 300}, by which the pixels of the tiles are found and which the lava fades.
 */
final class Pulse
{
    // CHECKSTYLE OFF: MagicNumber
    /** The only stage of the original with a pulse. */
    private static final String STAGE = "7_2";
    /** The pulse: 1.25 places by step, so 102.4 steps for the 128 places. */
    private static final ThemePulse RED = new ThemePulse(11,
                                                         1.25,
                                                         128,
                                                         List.of(red(0, 1),
                                                                 red(72, 2),
                                                                 red(80, 3),
                                                                 red(88, 4),
                                                                 red(104, 3),
                                                                 red(112, 2),
                                                                 red(120, 1)));
    // CHECKSTYLE ON: MagicNumber

    /**
     * Create a stop of a red.
     * 
     * @param from The first place that has it.
     * @param level The red, 0 to 15.
     * @return The stop.
     */
    private static Stop red(int from, int level)
    {
        return new Stop(from, Rgb12.toRgb(level << Byte.SIZE));
    }

    /**
     * Check if a stage has a pulse.
     * 
     * @param stage The stage.
     * @return {@code true} if it has.
     */
    static boolean has(Stage stage)
    {
        return STAGE.equals(stage.id());
    }

    /**
     * Write the member {@code pulse} of a stage that has one.
     * 
     * @param writer The writer, in the root of the theme.
     */
    static void write(JsonWriter writer)
    {
        writer.name("pulse").beginObject();
        writer.name("register").value(RED.register());
        writer.name("pace").value(RED.pace());
        writer.name("length").value(RED.length());
        writer.name("stops").beginArray();
        for (final Stop stop : RED.stops())
        {
            writer.beginObject();
            writer.name("from").value(stop.from());
            writer.name("color").value(Layers.color(stop.color()));
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * No instance.
     */
    private Pulse()
    {
        throw new UnsupportedOperationException();
    }
}
