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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.b3dgs.lionheart.core.Scale;

/**
 * The step where each scene of a timeline starts (specs/cinematics.md 1, 7). A scene starts on its measured frame
 * shifted as the scene before it; a scene with a point of the music starts when the music of the remake has played
 * that many ticks, then its frames after the tick, and shifts the scenes after it the same way. The ticks are those
 * of the music of the remake, {@link #MUSIC_RATE} per second, not those of the original, {@link #ORIGINAL_RATE} per
 * second: a tick is converted to the nearest step. The scenes keep their measured pace and meet the music of the remake
 * on its own points (requirement S3, specs/cinematics.md 1, "Rule of pace" 3).
 */
public final class Timeline
{
    /**
     * Ticks of the music of the original per second: the CIA timer counts 14,321 clocks of 709,379 Hz, 49.534 ticks per
     * second (specs/audio.md, "Tick rate"). The measured frames of the recording meet the music at this rate (about
     * 1.01 frame per tick, specs/cinematics.md 2.1).
     */
    public static final double ORIGINAL_RATE = 709_379.0 / 14_321.0;
    /**
     * Ticks of the music of the remake per second: the decoder of the engine calls the player at the tempo of the
     * song, 50 in every module of the game (specs/audio.md, "Timer": the original ignores this field and plays at
     * {@link #ORIGINAL_RATE}). Measured on the decoded intro: a pattern of 96 ticks lasts 1.920 seconds, not 1.938.
     * The music of the remake is thus 0.94 % faster than the original, and the scenes start on its own ticks.
     */
    public static final double MUSIC_RATE = 50.0;

    /** The scenes, in order, with their part. */
    private final List<Entry> entries = new ArrayList<>();
    /** The step where the music starts. */
    private final int music;
    /** The step where the cinematic ends. */
    private final int end;

    /**
     * Compute the steps of a timeline, all its scenes played.
     * 
     * @param file The timeline.
     */
    public Timeline(CinematicFile file)
    {
        this(file, Set.of());
    }

    /**
     * Compute the steps of a timeline: a scene that needs a flag is played only when the flags hold it (the endings of
     * the extro, with and without the amulet, specs/cinematics.md 2.2, 11).
     * 
     * @param file The timeline.
     * @param flags The flags of the play.
     */
    public Timeline(CinematicFile file, Set<String> flags)
    {
        super();

        music = file.music();
        int shift = 0;
        for (final CinematicFile.Part part : file.parts())
        {
            for (final SceneData scene : part.scenes())
            {
                if (scene.when().isEmpty() || flags.contains(scene.when()))
                {
                    shift = add(part, scene, shift);
                }
            }
        }
        end = file.end() == CinematicFile.NONE ? Integer.MAX_VALUE : file.end() + shift;
    }

    /**
     * Add a scene played.
     * 
     * @param part The part of the scene.
     * @param scene The scene.
     * @param before The shift of the scenes before it.
     * @return The shift of the scenes after it.
     */
    private int add(CinematicFile.Part part, SceneData scene, int before)
    {
        int shift = before;
        if (scene.music() != CinematicFile.NONE)
        {
            shift = getTickStep(scene.music()) + scene.after() - scene.first();
        }
        entries.add(new Entry(part, scene, scene.first() + shift, shift));
        return shift;
    }

    /**
     * Get the step of a tick of the music.
     * 
     * @param tick The tick, from 0 at the start of the music.
     * @return The step.
     */
    public int getTickStep(int tick)
    {
        return music + (int) Math.round(tick * Scale.RATE / MUSIC_RATE);
    }

    /**
     * Get the scenes.
     * 
     * @return The scenes, in order.
     */
    public List<Entry> getEntries()
    {
        return List.copyOf(entries);
    }

    /**
     * Get the step where the music starts.
     * 
     * @return The step.
     */
    public int getMusicStep()
    {
        return music;
    }

    /**
     * Get the step where the cinematic ends.
     * 
     * @return The step.
     */
    public int getEnd()
    {
        return end;
    }

    /**
     * A scene and its first step.
     * 
     * @param part The part of the scene.
     * @param scene The scene.
     * @param start The first step.
     * @param shift The step of a frame of the scene minus the frame.
     */
    public record Entry(CinematicFile.Part part, SceneData scene, int start, int shift)
    {
        // Values only.
    }
}
