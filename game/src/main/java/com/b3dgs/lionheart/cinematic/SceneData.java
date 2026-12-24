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
package com.b3dgs.lionheart.cinematic;

import java.util.List;
import java.util.Map;

/**
 * A scene of a timeline ({@link CinematicFile}).
 * 
 * @param name The name, for the logs and the tests.
 * @param kind The kind, one of {@link Scripts#KINDS}.
 * @param first The first frame, in the recording of the original.
 * @param music The tick of the music the scene waits for, {@link CinematicFile#NONE} for none.
 * @param after The frames from the tick to the first frame.
 * @param skipFrom The first frame where a press skips, {@link CinematicFile#NONE} for never.
 * @param skipTo The frame after the last where a press skips.
 * @param over {@code true} to draw over the last picture of the scene before.
 * @param pictures The pictures, by name, in the order of the kind.
 * @param texts The keys of the strings, empty for none.
 * @param targets The palettes the scene fades to itself.
 * @param fades The steps of the palette, in order.
 * @param screen The fades of the whole screen to black and back, in order.
 * @param tables The numbers of the kind, by name.
 * @param when The flag of the play the scene needs ({@link Timeline}), empty for always.
 * @param song The song of the music started with the scene, {@link CinematicFile#NONE} for none.
 * @param effects The numbers of the dynamic effects of the remake over the scene, by name ({@link SceneEffects}).
 */
public record SceneData(String name,
                        String kind,
                        int first,
                        int music,
                        int after,
                        int skipFrom,
                        int skipTo,
                        boolean over,
                        List<String> pictures,
                        List<String> texts,
                        List<String> targets,
                        List<CinematicFile.Fade> fades,
                        List<CinematicFile.Cover> screen,
                        Map<String, int[]> tables,
                        String when,
                        int song,
                        Map<String, int[]> effects)
{
    /**
     * Check the scene.
     * 
     * @param name The name, for the logs and the tests.
     * @param kind The kind, one of {@link Scripts#KINDS}.
     * @param first The first frame, in the recording of the original.
     * @param music The tick of the music the scene waits for, {@link CinematicFile#NONE} for none.
     * @param after The frames from the tick to the first frame.
     * @param skipFrom The first frame where a press skips, {@link CinematicFile#NONE} for never.
     * @param skipTo The frame after the last where a press skips.
     * @param over {@code true} to draw over the last picture of the scene before.
     * @param pictures The pictures, by name, in the order of the kind.
     * @param texts The keys of the strings, empty for none.
     * @param targets The palettes the scene fades to itself.
     * @param fades The steps of the palette, in order.
     * @param screen The fades of the whole screen to black and back, in order.
     * @param tables The numbers of the kind, by name.
     * @param when The flag of the play the scene needs ({@link Timeline}), empty for always.
     * @param song The song of the music started with the scene, {@link CinematicFile#NONE} for none.
     * @param effects The numbers of the dynamic effects of the remake over the scene, by name.
     */
    public SceneData
    {
        pictures = List.copyOf(pictures);
        texts = List.copyOf(texts);
        targets = List.copyOf(targets);
        fades = List.copyOf(fades);
        screen = List.copyOf(screen);
        tables = Map.copyOf(tables);
        effects = Map.copyOf(effects);
    }

    /**
     * Get the numbers of a dynamic effect of the remake over the scene.
     * 
     * @param effect The name of the effect.
     * @return The numbers, a copy; none if the scene has no such effect.
     */
    public int[] effect(String effect)
    {
        final int[] values = effects.get(effect);
        return values == null ? new int[0] : values.clone();
    }

    /**
     * Get a table of numbers.
     * 
     * @param table The name of the table.
     * @return The numbers, a copy.
     * @throws IllegalStateException If the scene has no such table.
     */
    public int[] table(String table)
    {
        final int[] values = tables.get(table);
        if (values == null)
        {
            throw new IllegalStateException(String.format("Scene %s has no table %s", name, table));
        }
        return values.clone();
    }

    /**
     * Get a number of a table.
     * 
     * @param table The name of the table.
     * @param index The index of the number.
     * @return The number.
     * @throws IllegalStateException If the scene has no such table or number.
     */
    public int value(String table, int index)
    {
        final int[] values = tables.get(table);
        if (values == null || index < 0 || index >= values.length)
        {
            throw new IllegalStateException("Scene " + name + " has no number " + index + " in " + table);
        }
        return values[index];
    }

    /**
     * Tell if a press skips at a frame.
     * 
     * @param frame The frame.
     * @return {@code true} if the button is tested at that frame.
     */
    public boolean isSkippable(int frame)
    {
        return skipFrom != CinematicFile.NONE && frame >= skipFrom && frame < skipTo;
    }
}
