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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The timeline of a cinematic, format {@value #FORMAT}: its parts, their scenes in order, the palettes they fade to
 * and the step where the music starts. Written by hand from specs/cinematics.md and the measured frames of
 * {@code original/timelines/} (rule of pace, specs/cinematics.md 1): each scene starts on its measured frame, or on its
 * point of the music.
 * 
 * <pre>
 * {"format": "lionheart.cinematic", "version": 1, "music": 168, "end": 10285,
 *  "palettes": [{"name": "white", "colors": "fff fff ..."}],
 *  "parts": [{"name": "x-1-int", "top": 76, "lines": 144, "skip": {"every": 2, "steps": 15},
 *             "scenes": [{"name": "gate", "kind": "gate", "first": 2472, "music": 3325, "after": 0,
 *                         "skip": [2472, 2595], "over": false, "pictures": ["gate"], "texts": [],
 *                         "targets": [],
 *                         "fades": [{"at": 2472, "to": "gate", "every": 1, "steps": 1, "first": 0,
 *                                    "count": 16}],
 *                         "screen": [{"at": 2472, "fade": "in", "every": 3, "steps": 15}],
 *                         "tables": {"durations": [61, 6]}, "effects": {"rays": [167, 90, 30, 125, 62]}}]}]}
 * </pre>
 * 
 * <p>
 * Frames are those of the recording of the original, from 0 at the start of the cinematic. A scene with a point of the
 * music starts when the music has played that many ticks, then its frames after the given number of frames; the
 * scenes after it keep their distance to it. The palettes are those of {@link #FORMAT} and those of the pictures of
 * the folder, by the name of the picture.
 * </p>
 * 
 * @param music The frame where the music starts.
 * @param end The frame where the cinematic ends, {@link #NONE} when it ends by a press only.
 * @param palettes The palettes, 12 bits per colour, by name.
 * @param parts The parts, in order.
 */
public record CinematicFile(int music, int end, Map<String, int[]> palettes, List<Part> parts)
{
    /** No value. */
    public static final int NONE = -1;
    /** Format of the file. */
    public static final String FORMAT = DataFiles.PREFIX + "cinematic";
    /** Version of the format. */
    public static final int VERSION = 1;
    /** File of the intro. */
    public static final ResourceKey INTRO = new ResourceKey("cinematics/intro/intro.json");
    /** The timeline of the extro. */
    public static final ResourceKey EXTRO = new ResourceKey("cinematics/extro/extro.json");
    /** Member of the frames between two steps. */
    private static final String EVERY_NAME = "every";
    /** Member of the steps. */
    private static final String STEPS_NAME = "steps";
    /** Member of a first frame or colour. */
    private static final String FIRST_NAME = "first";
    /** Member of a name. */
    private static final String NAME = "name";
    /** Member of the frame of a first step. */
    private static final String AT_NAME = "at";
    /** Member of the music. */
    private static final String MUSIC_NAME = "music";
    /** Member of a skip. */
    private static final String SKIP_NAME = "skip";
    /** Description of a frame. */
    private static final String FRAME = "Frame of the recording of the original, from 0.";
    /** Description of a name. */
    private static final String NAME_TEXT = "Name, for the logs and the tests.";

    /** Members of a fade. */
    private static final Schema FADE = new Schema();
    /** Frame of the first step. */
    private static final Parameter<Integer> AT = FADE.integer(AT_NAME)
                                                     .description(FRAME)
                                                     .min(Integer.valueOf(0))
                                                     .required();
    /** Target. */
    private static final Parameter<String> TO = FADE.text("to")
                                                    .description("Palette of the target, or of the last palette.")
                                                    .minLength(1)
                                                    .required();
    /** Start of the palettes applied backwards. */
    private static final Parameter<String> FROM = FADE.text("from")
                                                      .description("Palette whose steps toward the target are applied"
                                                                   + " from the last to the first.")
                                                      .minLength(1)
                                                      .optional();
    /** Frames between two steps. */
    private static final Parameter<Integer> EVERY = FADE.integer(EVERY_NAME)
                                                        .description("Frames between two steps.")
                                                        .min(Integer.valueOf(1))
                                                        .required();
    /** Number of steps. */
    private static final Parameter<Integer> STEPS = FADE.integer(STEPS_NAME)
                                                        .description("Steps; 1 sets the target at once.")
                                                        .min(Integer.valueOf(1))
                                                        .required();
    /** First colour changed. */
    private static final Parameter<Integer> FIRST_COLOR = FADE.integer(FIRST_NAME)
                                                              .description("First colour changed.")
                                                              .min(Integer.valueOf(0))
                                                              .defaultValue(Integer.valueOf(0));
    /** Number of colours changed. */
    private static final Parameter<Integer> COUNT = FADE.integer("count")
                                                        .description("Colours changed, all those of the target"
                                                                     + " when absent.")
                                                        .min(Integer.valueOf(1))
                                                        .optional();

    /** A fade of the screen from black. */
    public static final String IN = "in";
    /** A fade of the screen to black. */
    public static final String OUT = "out";
    /** Members of a fade of the screen. */
    private static final Schema COVER = new Schema();
    /** Frame of the first level. */
    private static final Parameter<Integer> COVER_AT = COVER.integer(AT_NAME)
                                                            .description(FRAME)
                                                            .min(Integer.valueOf(0))
                                                            .required();
    /** Way of the fade. */
    private static final Parameter<String> COVER_FADE = COVER.choice("fade", IN, OUT)
                                                             .description("in: from black to the colours; out: from"
                                                                          + " the colours to black.")
                                                             .required();
    /** Frames of a level. */
    private static final Parameter<Integer> COVER_EVERY = COVER.integer(EVERY_NAME)
                                                               .description("Frames between two levels.")
                                                               .min(Integer.valueOf(1))
                                                               .required();
    /** Number of levels. */
    private static final Parameter<Integer> COVER_STEPS = COVER.integer(STEPS_NAME)
                                                               .description("Levels; 1 is a cut.")
                                                               .min(Integer.valueOf(1))
                                                               .required();

    /** Members of a scene. */
    private static final Schema SCENE = new Schema();
    /** Name of the scene. */
    private static final Parameter<String> SCENE_NAME = SCENE.text(NAME).description(NAME_TEXT).required();
    /** Kind of the scene. */
    private static final Parameter<String> KIND = SCENE.choice("kind", Scripts.KINDS)
                                                       .description("What the scene draws.")
                                                       .required();
    /** First frame. */
    private static final Parameter<Integer> FIRST = SCENE.integer(FIRST_NAME)
                                                         .description(FRAME)
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Point of the music. */
    private static final Parameter<Integer> MUSIC_POINT = SCENE.integer(MUSIC_NAME)
                                                               .description("Tick of the music the scene waits for.")
                                                               .min(Integer.valueOf(0))
                                                               .optional();
    /** Frames after the point of the music. */
    private static final Parameter<Integer> AFTER = SCENE.integer("after")
                                                         .description("Frames from the tick to the first frame.")
                                                         .min(Integer.valueOf(0))
                                                         .defaultValue(Integer.valueOf(0));
    /** Frames where a press skips. */
    private static final Parameter<List<Integer>> SKIP_FRAMES = SCENE.integer(SKIP_NAME)
                                                                     .description("First frame where a press skips,"
                                                                                  + " and the frame after the last.")
                                                                     .list()
                                                                     .minCount(2)
                                                                     .maxCount(2)
                                                                     .optional();
    /** Previous scene kept under. */
    private static final Parameter<Boolean> OVER = SCENE.bool("over")
                                                        .description("Draws over the last picture of the scene"
                                                                     + " before.")
                                                        .defaultValue(Boolean.FALSE);
    /** Pictures. */
    private static final Parameter<List<String>> PICTURES = SCENE.text("pictures")
                                                                 .description("Pictures, by name, in the order of"
                                                                              + " the kind.")
                                                                 .list()
                                                                 .optional();
    /** Texts. */
    private static final Parameter<List<String>> TEXTS = SCENE.text("texts")
                                                              .description("Keys of the strings, empty for none.")
                                                              .list()
                                                              .optional();
    /** Palettes the scene fades to. */
    private static final Parameter<List<String>> TARGETS = SCENE.text("targets")
                                                                .description("Palettes the scene fades to itself.")
                                                                .list()
                                                                .optional();
    /** Fades. */
    private static final Parameter<List<Configuration>> FADES = SCENE.object("fades", FADE)
                                                                     .description("Steps of the palette, in order.")
                                                                     .list()
                                                                     .optional();
    /** Fades of the screen. */
    private static final Parameter<List<Configuration>> SCREEN = SCENE.object("screen", COVER)
                                                                      .description("Fades of the whole screen to"
                                                                                   + " black and back, in order.")
                                                                      .list()
                                                                      .optional();
    /** Flag of the play. */
    private static final Parameter<String> WHEN = SCENE.text("when")
                                                       .description("Flag of the play the scene needs (amulet or"
                                                                    + " no-amulet for the endings of the extro).")
                                                       .minLength(1)
                                                       .optional();
    /** Song started. */
    private static final Parameter<Integer> SONG = SCENE.integer("song")
                                                        .description("Song of the music started with the scene.")
                                                        .min(Integer.valueOf(0))
                                                        .optional();
    /** Tables. */
    private static final Parameter<Map<String, List<Integer>>> TABLES = SCENE.integer("tables")
                                                                             .description("Numbers of the kind, by"
                                                                                          + " name.")
                                                                             .list()
                                                                             .map(Parameter.Type.TEXT)
                                                                             .optional();
    /** Dynamic effects. */
    private static final Parameter<Map<String, List<Integer>>> EFFECTS = SCENE.integer("effects")
                                                                              .description("Dynamic effects of"
                                                                                           + " the remake over the"
                                                                                           + " scene: the numbers"
                                                                                           + " of each one.")
                                                                              .list()
                                                                              .map(Parameter.Type.TEXT)
                                                                              .optional();

    /** Members of the skip of a part. */
    private static final Schema SKIP = new Schema();
    /** Frames between two steps of the fade of a skip. */
    private static final Parameter<Integer> SKIP_EVERY = SKIP.integer(EVERY_NAME)
                                                             .description("Frames between two steps to black.")
                                                             .min(Integer.valueOf(1))
                                                             .required();
    /** Steps of the fade of a skip. */
    private static final Parameter<Integer> SKIP_STEPS = SKIP.integer(STEPS_NAME)
                                                             .description("Steps to black.")
                                                             .min(Integer.valueOf(1))
                                                             .required();

    /** Members of a part. */
    private static final Schema PART = new Schema();
    /** Name of the part. */
    private static final Parameter<String> PART_NAME = PART.text(NAME).description(NAME_TEXT).required();
    /** First raster line. */
    private static final Parameter<Integer> TOP = PART.integer("top")
                                                      .description("First raster line shown.")
                                                      .min(Integer.valueOf(0))
                                                      .required();
    /** Lines shown. */
    private static final Parameter<Integer> LINES = PART.integer("lines")
                                                        .description("Lines shown.")
                                                        .min(Integer.valueOf(1))
                                                        .required();
    /** Skip of the part. */
    private static final Parameter<Configuration> PART_SKIP = PART.object(SKIP_NAME, SKIP)
                                                                  .description("Fade to black after a press.")
                                                                  .required();
    /** Scenes. */
    private static final Parameter<List<Configuration>> SCENES = PART.object("scenes", SCENE)
                                                                     .description("Scenes, in order.")
                                                                     .list()
                                                                     .minCount(1)
                                                                     .required();

    /** Members of a palette. */
    private static final Schema PALETTE = new Schema();
    /** Name of the palette. */
    private static final Parameter<String> PALETTE_NAME = PALETTE.text(NAME)
                                                                 .description("Name of the palette.")
                                                                 .minLength(1)
                                                                 .required();
    /** Colours of the palette. */
    private static final Parameter<String> COLORS = PALETTE.text("colors")
                                                           .description("Colours of 12 bits, in hexadecimal.")
                                                           .minLength(1)
                                                           .required();

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Start of the music. */
    private static final Parameter<Integer> MUSIC_START = SCHEMA.integer(MUSIC_NAME)
                                                          .description("Frame where the music starts.")
                                                          .min(Integer.valueOf(0))
                                                          .required();
    /** End. */
    private static final Parameter<Integer> END_FRAME = SCHEMA.integer("end")
                                                        .description("Frame where the cinematic ends; absent, it"
                                                                     + " ends by a press only.")
                                                        .min(Integer.valueOf(1))
                                                        .optional();
    /** Palettes. */
    private static final Parameter<List<Configuration>> PALETTE_LIST = SCHEMA.object("palettes", PALETTE)
                                                                         .description("Palettes of the scenes.")
                                                                         .list()
                                                                         .required();
    /** Parts. */
    private static final Parameter<List<Configuration>> PART_LIST = SCHEMA.object("parts", PART)
                                                                      .description("Parts, in order.")
                                                                      .list()
                                                                      .minCount(1)
                                                                      .required();

    static
    {
        FADE.close();
        COVER.close();
        SCENE.close();
        SKIP.close();
        PART.close();
        PALETTE.close();
        SCHEMA.close();
    }

    /**
     * Check the file.
     * 
     * @param music The frame where the music starts.
     * @param end The frame where the cinematic ends, {@link #NONE} when it ends by a press only.
     * @param palettes The palettes, 12 bits per colour, by name.
     * @param parts The parts, in order.
     */
    public CinematicFile
    {
        palettes = Map.copyOf(palettes);
        parts = List.copyOf(parts);
    }

    /**
     * Get the schema of the format.
     * 
     * @return The schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Load a timeline.
     * 
     * @param resources The resources.
     * @param key The file.
     * @return The timeline.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is not a valid timeline.
     */
    public static CinematicFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read a timeline.
     * 
     * @param root The root of the document.
     * @return The timeline.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is not a valid timeline.
     */
    public static CinematicFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final Map<String, int[]> palettes = new HashMap<>();
        for (final Configuration palette : PALETTE_LIST.read(configuration))
        {
            final String name = PALETTE_NAME.read(palette);
            final String colors = COLORS.read(palette);
            try
            {
                palettes.put(name, Palettes.parse(colors));
            }
            catch (final IllegalArgumentException exception)
            {
                final DefinitionException error = palette.createError(COLORS.getName(), exception.getMessage());
                error.addSuppressed(exception);
                throw error;
            }
        }
        final List<Part> parts = new ArrayList<>();
        for (final Configuration part : PART_LIST.read(configuration))
        {
            parts.add(readPart(part));
        }
        final CinematicFile file = new CinematicFile(MUSIC_START.readInt(configuration),
                                                     readEnd(configuration),
                                                     palettes,
                                                     parts);
        configuration.checkAllRead();
        return file;
    }

    /**
     * Read the frame where the cinematic ends.
     * 
     * @param configuration The root.
     * @return The frame, {@link #NONE} when it ends by a press only.
     */
    private static int readEnd(Configuration configuration)
    {
        return END_FRAME.isPresent(configuration) ? END_FRAME.readInt(configuration) : NONE;
    }

    /**
     * Read a part.
     * 
     * @param part The part.
     * @return The part.
     */
    private static Part readPart(Configuration part)
    {
        final Configuration skip = PART_SKIP.read(part);
        final List<SceneData> scenes = new ArrayList<>();
        for (final Configuration scene : SCENES.read(part))
        {
            scenes.add(readScene(scene));
        }
        return new Part(PART_NAME.read(part),
                        TOP.readInt(part),
                        LINES.readInt(part),
                        SKIP_EVERY.readInt(skip),
                        SKIP_STEPS.readInt(skip),
                        scenes);
    }

    /**
     * Read the fades of a scene.
     * 
     * @param scene The scene.
     * @return The fades, in order.
     */
    private static List<Fade> readFades(Configuration scene)
    {
        final List<Fade> fades = new ArrayList<>();
        for (final Configuration fade : FADES.isPresent(scene) ? FADES.read(scene) : List.<Configuration>of())
        {
            fades.add(new Fade(AT.readInt(fade),
                               TO.read(fade),
                               FROM.isPresent(fade) ? FROM.read(fade) : null,
                               EVERY.readInt(fade),
                               STEPS.readInt(fade),
                               FIRST_COLOR.readInt(fade),
                               COUNT.isPresent(fade) ? COUNT.readInt(fade) : NONE));
        }
        return fades;
    }

    /**
     * Read the fades of the screen of a scene.
     * 
     * @param scene The scene.
     * @return The fades of the screen, in order.
     */
    private static List<Cover> readCovers(Configuration scene)
    {
        final List<Cover> covers = new ArrayList<>();
        for (final Configuration cover : SCREEN.isPresent(scene) ? SCREEN.read(scene) : List.<Configuration>of())
        {
            covers.add(new Cover(COVER_AT.readInt(cover),
                                 IN.equals(COVER_FADE.read(cover)),
                                 COVER_EVERY.readInt(cover),
                                 COVER_STEPS.readInt(cover)));
        }
        return covers;
    }

    /**
     * Read tables of numbers of a scene.
     * 
     * @param parameter The tables: those of the kind, or those of the effects.
     * @param scene The scene.
     * @return The tables, by name, none when absent.
     */
    private static Map<String, int[]> readTables(Parameter<Map<String, List<Integer>>> parameter, Configuration scene)
    {
        final Map<String, int[]> tables = new HashMap<>();
        if (parameter.isPresent(scene))
        {
            parameter.read(scene)
                     .forEach((name, values) -> tables.put(name,
                                                           values.stream().mapToInt(Integer::intValue).toArray()));
        }
        return tables;
    }

    /**
     * Read a scene.
     * 
     * @param scene The scene.
     * @return The scene.
     */
    private static SceneData readScene(Configuration scene)
    {
        final List<Fade> fades = readFades(scene);
        final Map<String, int[]> tables = readTables(TABLES, scene);
        final List<Integer> skip = SKIP_FRAMES.isPresent(scene) ? SKIP_FRAMES.read(scene) : List.of();
        final int musicPoint = MUSIC_POINT.isPresent(scene) ? MUSIC_POINT.readInt(scene) : NONE;
        final int skipFrom = skip.isEmpty() ? NONE : skip.get(0).intValue();
        final int skipTo = skip.isEmpty() ? NONE : skip.get(1).intValue();
        final String when = WHEN.isPresent(scene) ? WHEN.read(scene) : "";
        final int song = SONG.isPresent(scene) ? SONG.readInt(scene) : NONE;
        return new SceneData(SCENE_NAME.read(scene),
                             KIND.read(scene),
                             FIRST.readInt(scene),
                             musicPoint,
                             AFTER.readInt(scene),
                             skipFrom,
                             skipTo,
                             OVER.read(scene).booleanValue(),
                             list(PICTURES, scene),
                             list(TEXTS, scene),
                             list(TARGETS, scene),
                             fades,
                             readCovers(scene),
                             tables,
                             when,
                             song,
                             readTables(EFFECTS, scene));
    }

    /**
     * Read an optional list of texts.
     * 
     * @param parameter The list.
     * @param configuration The object.
     * @return The texts, empty when absent.
     */
    private static List<String> list(Parameter<List<String>> parameter, Configuration configuration)
    {
        return parameter.isPresent(configuration) ? parameter.read(configuration) : List.of();
    }

    /**
     * Get a palette of the file.
     * 
     * @param name The name.
     * @return The colours, {@code null} if the file has no palette of that name.
     */
    public int[] getPalette(String name)
    {
        final int[] colors = palettes.get(name);
        return colors == null ? null : colors.clone();
    }

    /**
     * A part: one program of the original, with its own screen.
     * 
     * @param name The name.
     * @param top The first raster line shown.
     * @param lines The lines shown.
     * @param skipEvery The frames between two steps to black after a press.
     * @param skipSteps The steps to black after a press.
     * @param scenes The scenes, in order.
     */
    public record Part(String name, int top, int lines, int skipEvery, int skipSteps, List<SceneData> scenes)
    {
        /**
         * Check the part.
         * 
         * @param name The name.
         * @param top The first raster line shown.
         * @param lines The lines shown.
         * @param skipEvery The frames between two steps to black after a press.
         * @param skipSteps The steps to black after a press.
         * @param scenes The scenes, in order.
         */
        public Part
        {
            scenes = List.copyOf(scenes);
        }
    }

    /**
     * A step of the palette, or a series of steps toward a palette.
     * 
     * @param at The frame of the first step.
     * @param to The palette of the target.
     * @param from The palette whose steps toward the target are applied from the last to the first, {@code null} to
     *            step the colours shown.
     * @param every The frames between two steps.
     * @param steps The number of steps, 1 to set the target at once.
     * @param first The first colour changed.
     * @param count The number of colours changed, {@link #NONE} for all those of the target.
     */
    public record Fade(int at, String to, String from, int every, int steps, int first, int count)
    {
        // Values only.
    }

    /**
     * A fade of the whole screen to black or from black, drawn as a black over the frame
     * ({@link com.b3dgs.lionheart.view.ScreenFade}); the colours do not change. Level k of n is k / n of the way, the
     * first at the frame {@code at}, the next ones every {@code every} frames.
     * 
     * @param at The frame of the first level.
     * @param in {@code true} from black to the colours, {@code false} from the colours to black.
     * @param every The frames between two levels.
     * @param steps The number of levels, 1 for a cut.
     */
    public record Cover(int at, boolean in, int every, int steps)
    {
        // Values only.
    }
}
