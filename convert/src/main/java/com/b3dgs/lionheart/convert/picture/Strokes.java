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

import java.util.ArrayList;
import java.util.List;

/**
 * The strokes of the hero: for each number of {@code fightType / 4}, its name, strength, length in steps, the steps it
 * hits and the picture of each step ({@code specs/hero-fight.md}, "Strokes" and "Pictures of each index"). The sheet of
 * the hero is numbered like the table of the pictures, so a picture is a cell.
 */
final class Strokes
{
    /** The strokes: name, strength, length, first and last step that hits, counter minus index, runs of pictures. */
    private static final String[] TABLE =
    {
        "up;10;17;8;13;6;60x3 61x3 62x3 62*x3 61*x2 60*x2",
        "spin;10;21;17;19;6;63x2 64x2 65x2 66x2 67x2 68x2 69x2 70x2 71x2 72x2",
        "forward;10;21;10;15;6;55x2 56x2 57x2 58x2 59x2 59*x2 58*x2 57*x2 56*x2 55*x2",
        "leg-sweep;10;21;9;15;6;82x2 83x2 84x2 85x2 86x4 85x2 84x2 83x2 82x2",
        "jump;10;15;7;13;0;76x2 77x2 78x2 79x2 80x2 81x3 81*x1",
        "downward;15;8;2;6;0;87x7",
        "slide;10;15;7;10;0;98x3 99x3 100x3 101x3 102x2",
        "edge;10;25;15;19;0;93x3 94x2 95x2 96x2 97x2 97*x2 96*x2 95*x2 94*x2 93*x4 39x1",
        "rope;10;13;6;11;0;88x2 89x2 90x2 91x2 92x2 35x2",
        "mount;10;17;8;13;0;113x2 114x2 115x2 116x2 116*x2 115*x2 114*x2 113*x2",
        "dragon;10;17;8;13;0;121x2 122x2 123x2 124x2 124*x2 123*x2 122*x2 121*x2",
    };
    /** Mark of a picture shown without the trail. */
    private static final String STAR = "*";
    /** Number of fields before the runs in a line of the table. */
    private static final int FIELDS = 6;
    /** Index of the field of the strength. */
    private static final int STRENGTH = 1;
    /** Index of the field of the length. */
    private static final int LENGTH = 2;
    /** Index of the field of the first step that hits. */
    private static final int HIT_FROM = 3;
    /** Index of the field of the last step that hits. */
    private static final int HIT_TO = 4;
    /** Index of the field of the counter. */
    private static final int COUNTER = 5;

    /**
     * Get the strokes.
     * 
     * @return The strokes, in the order of their numbers.
     */
    static List<Stroke> all()
    {
        final List<Stroke> strokes = new ArrayList<>();
        for (int i = 0; i < TABLE.length; i++)
        {
            final String[] fields = TABLE[i].split(";");
            final List<Run> runs = new ArrayList<>();
            for (final String run : fields[FIELDS].split(" "))
            {
                final int x = run.indexOf('x');
                final String picture = run.substring(0, x);
                final boolean star = picture.endsWith(STAR);
                runs.add(new Run(Integer.parseInt(picture.replace(STAR, "")),
                                 Integer.parseInt(run.substring(x + 1)),
                                 star));
            }
            strokes.add(new Stroke(i + 1,
                                   fields[0],
                                   Integer.parseInt(fields[STRENGTH]),
                                   Integer.parseInt(fields[LENGTH]),
                                   Integer.parseInt(fields[HIT_FROM]),
                                   Integer.parseInt(fields[HIT_TO]),
                                   Integer.parseInt(fields[COUNTER]),
                                   runs));
        }
        return strokes;
    }

    /**
     * Create the helper, never used.
     */
    private Strokes()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * A run of steps that show the same picture.
     * 
     * @param picture The number of the picture, a cell of the sheet.
     * @param steps The number of steps of 1/50 second.
     * @param star {@code true} for a picture shown without the sword trail.
     */
    record Run(int picture, int steps, boolean star)
    {
    }

    /**
     * A stroke.
     * 
     * @param number The number, from 1.
     * @param name The name.
     * @param strength The strength of a hit.
     * @param length The length in steps.
     * @param hitFrom The first step that hits.
     * @param hitTo The last step that hits.
     * @param counter The counter minus the index.
     * @param runs The pictures in order.
     */
    record Stroke(int number,
                  String name,
                  int strength,
                  int length,
                  int hitFrom,
                  int hitTo,
                  int counter,
                  List<Run> runs)
    {
    }
}
