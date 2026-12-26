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
package com.b3dgs.lionheart.convert.underworld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.core.Rgb12;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The gradation of the tiles of a stage (docs/remake/underworld.md, "Gradation"): the list of colours by line of the
 * map, as {@code .FOR} of the original (docs/reference/formats/colors.md), made from the colours of the main registers
 * of its tiles at a few places of its height.
 * 
 * <p>
 * The list starts with the colour of each register at the first place, one by line. From a place to the next one, each
 * register goes to its colour by steps of one on one component. The steps of all the registers are in turn, at even
 * distances: one change on a line, never several registers together, so no line of the picture shows a stripe.
 * </p>
 */
enum TileGradation
{
    /**
     * The caves of the plants: lit moss under the ceiling, the colours of the artist in the corridor, violet stone in
     * the valley, a cold blue green in the cave under it.
     */
    CAVES(640,
          new int[]
          {
              0, 190, 390, 570
          },
          new int[][]
          {
              {0x003, 0x003, 0x103, 0x013},
              {0x005, 0x005, 0x105, 0x015},
              {0x222, 0x222, 0x223, 0x123},
              {0x432, 0x332, 0x333, 0x233},
              {0x452, 0x442, 0x443, 0x343},
              {0x562, 0x462, 0x462, 0x363},
              {0x555, 0x545, 0x646, 0x446},
              {0x7A4, 0x694, 0x694, 0x595},
              {0x767, 0x757, 0x758, 0x658},
              {0xA89, 0xA79, 0xA7A, 0x98A}
          }),
    /**
     * The red rock over the logs: ochre under the ceiling, wine red over the water, whose green stays apart from it.
     */
    ROCK(256,
         new int[]
         {
             40, 130, 210
         },
         new int[][]
         {
             {0x321, 0x311, 0x412},
             {0x542, 0x532, 0x533},
             {0x983, 0x974, 0xA65}
         }),
    /** The room of the boss: cold and violet at the top, the glow of embers around its pit. */
    ARENA(208,
          new int[]
          {
              20, 100, 185
          },
          new int[][]
          {
              {0x224, 0x223, 0x323},
              {0x212, 0x311, 0x411},
              {0x334, 0x333, 0x433},
              {0x433, 0x532, 0x642},
              {0x555, 0x554, 0x654},
              {0x875, 0x974, 0xA84}
          });

    /** Place whose colours are those of the palette: they name the registers. */
    private static final int DRAWN = 1;
    /** Bits of a component. */
    private static final int BITS = 4;
    /** Mask of a component. */
    private static final int COMPONENT = 0xF;
    /** Components of a colour. */
    private static final int COMPONENTS = 3;
    /** Half of a step: the steps of a register are in the middle of equal parts of its way. */
    private static final double HALF = 0.5;

    /** Height of the map the places are given for, pixels. */
    private final int height;
    /** Lines of the places, from the top of the map. */
    private final int[] places;
    /** Colours of each register at the places, {@code 0xRGB}, in the order of the registers. */
    private final int[][] colours;

    /**
     * Create a gradation.
     * 
     * @param height The height of the map the places are given for, pixels.
     * @param places The lines of the places, from the top of the map.
     * @param colours The colours of each register at the places, {@code 0xRGB}, in the order of the
     *            registers; those of the second place are the ones of the palette.
     */
    TileGradation(int height, int[] places, int[][] colours)
    {
        this.height = height;
        this.places = places;
        this.colours = colours;
    }

    /**
     * Get the gradation of a stage.
     * 
     * @param stage The stage.
     * @return The gradation, the same for the large and the small map.
     */
    static TileGradation of(UnderworldStage stage)
    {
        final TileGradation gradation;
        if (stage.hasBoss())
        {
            gradation = ARENA;
        }
        else
        {
            gradation = stage.name().startsWith(UnderworldStage.TILESET) ? CAVES : ROCK;
        }
        return gradation;
    }

    /**
     * Write the member of a theme.
     * 
     * @param writer The writer, in the root object.
     * @param palette The colours of the registers, {@code 0xRRGGBB}.
     * @param mapHeight The height of the map, pixels.
     */
    void write(JsonWriter writer, int[] palette, int mapHeight)
    {
        writer.name("gradation").beginObject();
        writer.name("foreground").beginObject();
        for (final var register : getChanges(palette, mapHeight).entrySet())
        {
            writer.name(register.getKey().toString()).beginArray();
            for (final Change change : register.getValue())
            {
                writer.beginObject();
                writer.name("line").value(change.line());
                writer.name("color").value(ThemeColor.name(Rgb12.toRgb(change.color())));
                writer.endObject();
            }
            writer.endArray();
        }
        writer.endObject();
        writer.endObject();
    }

    /**
     * Get the changes of each register.
     * 
     * @param palette The colours of the registers, {@code 0xRRGGBB}.
     * @param mapHeight The height of the map, pixels.
     * @return The changes, by register.
     */
    private SortedMap<Integer, List<Change>> getChanges(int[] palette, int mapHeight)
    {
        final SortedMap<Integer, List<Change>> changes = new TreeMap<>();
        for (int i = 0; i < colours.length; i++)
        {
            final List<Change> list = new ArrayList<>();
            list.add(new Change(i, colours[i][0]));
            changes.put(Integer.valueOf(ThemeFiles.find(palette, Rgb12.toRgb(colours[i][DRAWN]))), list);
        }
        final List<Integer> registers = List.copyOf(changes.keySet());
        for (int place = 1; place < places.length; place++)
        {
            final int from = Math.max(registers.size(), places[place - 1] * mapHeight / height);
            final int lines = places[place] * mapHeight / height - from;
            final List<Step> steps = getSteps(registers, place);
            for (int i = 0; i < steps.size(); i++)
            {
                final Step step = steps.get(i);
                changes.get(Integer.valueOf(step.register()))
                       .add(new Change(from + (i + 1) * lines / (steps.size() + 1), step.color()));
            }
        }
        return changes;
    }

    /**
     * Get the steps of all the registers from the place before to a place, in turn.
     * 
     * @param registers The registers, in the order of their colours.
     * @param place The index of the place.
     * @return The steps, in their order down the map.
     */
    private List<Step> getSteps(List<Integer> registers, int place)
    {
        final List<Step> steps = new ArrayList<>();
        for (int i = 0; i < colours.length; i++)
        {
            int color = colours[i][place - 1];
            final int wanted = colours[i][place];
            final int count = getDistance(color, wanted);
            for (int j = 0; j < count; j++)
            {
                color = approach(color, wanted);
                steps.add(new Step((j + HALF) / count, registers.get(i).intValue(), color));
            }
        }
        steps.sort(Comparator.comparingDouble(Step::part));
        return steps;
    }

    /**
     * Get the number of steps between two colours.
     * 
     * @param color A colour, {@code 0xRGB}.
     * @param other Another one.
     * @return The sum of the differences of the components.
     */
    private static int getDistance(int color, int other)
    {
        int distance = 0;
        for (int i = 0; i < COMPONENTS; i++)
        {
            distance += Math.abs(getDifference(color, other, i));
        }
        return distance;
    }

    /**
     * Get the difference of a component.
     * 
     * @param from The first colour, {@code 0xRGB}.
     * @param to The second one.
     * @param component The component, 0 for blue, 1 for green, 2 for red.
     * @return The component of the second colour less the one of the first.
     */
    private static int getDifference(int from, int to, int component)
    {
        final int shift = component * BITS;
        return (to >> shift & COMPONENT) - (from >> shift & COMPONENT);
    }

    /**
     * Move a colour by one on the component that is the farthest from another colour, red first, then green.
     * 
     * @param color The colour, {@code 0xRGB}.
     * @param wanted The other one, different.
     * @return The colour moved.
     */
    private static int approach(int color, int wanted)
    {
        int farthest = COMPONENTS - 1;
        for (int i = farthest - 1; i >= 0; i--)
        {
            if (Math.abs(getDifference(color, wanted, i)) > Math.abs(getDifference(color, wanted, farthest)))
            {
                farthest = i;
            }
        }
        return color + Integer.signum(getDifference(color, wanted, farthest)) * (1 << farthest * BITS);
    }

    /**
     * A step of a register on its way from a place to the next one.
     * 
     * @param part The part of the way, 0 to 1.
     * @param register The register.
     * @param color The colour, {@code 0xRGB}.
     */
    private record Step(double part, int register, int color)
    {
    }

    /**
     * A change of the list.
     * 
     * @param line The line of the map.
     * @param color The colour, {@code 0xRGB}.
     */
    private record Change(int line, int color)
    {
    }
}
