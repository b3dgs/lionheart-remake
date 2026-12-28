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
package com.b3dgs.lionheart.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The file of the options, {@code options.json} in the user data folder: strict JSON of the format
 * {@value #FORMAT}, every member optional with the value of {@link Options#DEFAULT}. The bindings of each player are a
 * bindings document of the engine ({@code lionengine.bindings}), one per player, over the actions of
 * {@link Actions#LIST}.
 * 
 * <pre>
 * {"format": "lionheart.options", "version": 4, "view": "wide", "originalGame": false,
 *  "filter": "lionengine:none", "swordLevel": true, "assistedJump": false, "language": "system",
 *  "musicVolume": 1.0, "effectsVolume": 1.0,
 *  "bindings": [{"format": "lionengine.bindings", "version": 1, "actions": {"left": ["KEY_LEFT"], ...}}]}
 * </pre>
 * 
 * <p>
 * The version 1 had one member for the dynamic effects of the cinematics, off by default, and one for the ambience of
 * the play, on by default: the one of today is on if either was, a missing one counting with its default. The versions
 * 1 and 2 were written with the stroke and the control of the cheat mode on the two control keys, or on the left one:
 * their default keys are the ones of today when read ({@code splitControls}). A file of the version 3 or newer keeps
 * its keys, so that a player who gives the left control key back to the stroke keeps it. The versions 1 to 3 were
 * written with the sword level off by default: their value is dropped, so that it takes the default of today, on.
 * </p>
 */
public final class OptionsFile
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "options";
    /** Newest version of the format. */
    public static final int VERSION = 4;
    /** The steps from each older version to the next ({@link Migrations}). */
    public static final List<UnaryOperator<JsonObject>> MIGRATIONS = List.of(OptionsFile::mergeEffects,
                                                                          UnaryOperator.identity(),
                                                                          OptionsFile::dropSwordLevel);
    /** The first version whose stroke is on the right control key and the cheat control on the left one. */
    private static final int SPLIT_CONTROLS_VERSION = 3;
    /** The member of the version 1 for the effects of the cinematics, off by default. */
    private static final String FIRST_CINEMATIC_EFFECTS = "cinematicEffects";
    /** The member of the version 1 for the ambience of the play, on by default. */
    private static final String FIRST_AMBIENCE = "ambience";

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** View. */
    private static final Parameter<String> VIEW = SCHEMA.choice("view", viewNames())
                                                        .description("View chosen: base or wide (V1).")
                                                        .defaultValue(fileName(Options.DEFAULT_VIEW));
    /** The option "Original game". */
    private static final Parameter<Boolean> ORIGINAL_GAME = SCHEMA.bool("originalGame")
                                                                  .description("Original game: its view, rules,"
                                                                               + " flicker and flight (V1, V4, V5).")
                                                                  .defaultValue(Boolean.FALSE);
    /** Output filter. */
    private static final Parameter<String> FILTER = SCHEMA.registryId("filter")
                                                          .description("Output filter of the engine (V7).")
                                                          .defaultValue(Options.DEFAULT.filter());
    /** Sword level. */
    private static final Parameter<Boolean> SWORD_LEVEL = SCHEMA.bool("swordLevel")
                                                                .description("Sword level in the panel (S1).")
                                                                .defaultValue(Boolean.TRUE);
    /** Assisted jump. */
    private static final Parameter<Boolean> ASSISTED_JUMP = SCHEMA.bool("assistedJump")
                                                                  .description("Assisted jump (P4).")
                                                                  .defaultValue(Boolean.FALSE);
    /** Language. */
    private static final Parameter<String> LANGUAGE = SCHEMA.choice("language", languages())
                                                            .description("Language of the texts, system by default.")
                                                            .defaultValue(Options.SYSTEM_LANGUAGE);
    /** Volume of the music. */
    private static final Parameter<Double> MUSIC = SCHEMA.real("musicVolume")
                                                         .description("Volume of the music.")
                                                         .min(Double.valueOf(0.0))
                                                         .max(Double.valueOf(1.0))
                                                         .defaultValue(Double.valueOf(1.0));
    /** Volume of the effects. */
    private static final Parameter<Double> EFFECTS = SCHEMA.real("effectsVolume")
                                                           .description("Volume of the effects.")
                                                           .min(Double.valueOf(0.0))
                                                           .max(Double.valueOf(1.0))
                                                           .defaultValue(Double.valueOf(1.0));
    /** Bindings of each player. */
    private static final Parameter<List<JsonValue>> BINDINGS = SCHEMA.value("bindings")
                                                                     .description("Bindings document of each player.")
                                                                     .list()
                                                                     .optional();

    /** The story played. */
    private static final Parameter<String> STORY = SCHEMA.text("story")
                                                         .description("Name of the story played (P2).")
                                                         .minLength(1)
                                                         .defaultValue(Options.DEFAULT_STORY);
    /** The difficulty played. */
    private static final Parameter<String> DIFFICULTY = SCHEMA.text("difficulty")
                                                              .description("Name of the difficulty played (P2).")
                                                              .minLength(1)
                                                              .defaultValue(Options.DEFAULT_DIFFICULTY);
    /** The scaling by whole multiples. */
    private static final Parameter<Boolean> WHOLE_SCALING = SCHEMA.bool("wholeScaling")
                                                                  .description("Scale by whole multiples only.")
                                                                  .defaultValue(Boolean.FALSE);
    /** The vertical synchronization. */
    private static final Parameter<Boolean> VERTICAL_SYNC =
        SCHEMA.bool("verticalSync").description("Vertical synchronization, where the platform can turn it off (V12).")
              .defaultValue(Boolean.TRUE);
    /** The hand of the touch controls. */
    private static final Parameter<Boolean> TOUCH_LEFT = SCHEMA.bool("touchLeftHanded")
                                                               .description("Touch controls for the left hand.")
                                                               .defaultValue(Boolean.FALSE);
    /** The size of the touch controls. */
    private static final Parameter<Integer> TOUCH_SIZE =
        SCHEMA.integer("touchSize")
              .description("Touch controls size, 0 to 2.")
              .min(Integer.valueOf(0))
              .max(Integer.valueOf(Options.TOUCH_SIZES - 1))
              .defaultValue(Integer.valueOf(Options.DEFAULT_TOUCH_SIZE));
    /** The jump with the stick up. */
    private static final Parameter<Boolean> JUMP_WITH_UP =
        SCHEMA.bool("jumpWithUp").description("The stick up jumps, else only the jump button does.")
              .defaultValue(Boolean.TRUE);
    /** The dynamic effects of the cinematics and of the play. */
    private static final Parameter<Boolean> DYNAMIC_EFFECTS =
        SCHEMA.bool("dynamicEffects").description("Dynamic effects of the remake in the cinematics and in the play.")
              .defaultValue(Boolean.TRUE);
    /** The mode of the game. */
    private static final Parameter<String> MODE = SCHEMA.text("mode")
                                                        .description("Mode of the game chosen in the launcher menu.")
                                                        .minLength(1)
                                                        .defaultValue(Options.DEFAULT_MODE);
    /** The stage of the stage modes. */
    private static final Parameter<String> STAGE = SCHEMA.text("stage")
                                                         .description("Stage a stage mode plays, empty for the first.")
                                                         .defaultValue(Options.DEFAULT_STAGE);
    /** The seed of the levels made from one. */
    private static final Parameter<Integer> SEED = SCHEMA.integer("seed")
                                                         .description("Seed of the level of the random mode.")
                                                         .min(Integer.valueOf(0))
                                                         .max(Integer.valueOf(Options.SEEDS - 1))
                                                         .defaultValue(Integer.valueOf(0));
    /** The view for each player of the co-op. */
    private static final Parameter<Boolean> SPLIT_SCREEN = SCHEMA.bool("splitScreen")
                                                                 .description("A view for each player of the co-op.")
                                                                 .defaultValue(Boolean.FALSE);

    static
    {
        SCHEMA.close();
    }

    /**
     * Get the schema of the root of the file, for the editor.
     * 
     * @return The closed schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Decode the bytes of the file, as the save store reads them.
     * 
     * @param key The key of the file.
     * @param data The bytes of the file.
     * @return The options.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static Options decode(ResourceKey key, byte[] data)
    {
        return read(new JsonReader().read(data, key.path()));
    }

    /**
     * Read the root of the file, an older version brought to the current one.
     * 
     * @param root The root of the document.
     * @return The options.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static Options read(JsonValue root)
    {
        final JsonObject object = root.asObject();
        final int version = new Configuration(object).checkFormat(FORMAT, VERSION);
        final JsonObject current = Migrations.upgrade(object, version, MIGRATIONS);
        final Configuration configuration = DataFiles.open(current, FORMAT, VERSION);
        final ViewMode view = ViewMode.valueOf(VIEW.read(configuration).toUpperCase(Locale.ROOT));
        final boolean originalGame = ORIGINAL_GAME.readBoolean(configuration);
        final String filter = FILTER.read(configuration);
        final boolean swordLevel = SWORD_LEVEL.readBoolean(configuration);
        final boolean assistedJump = ASSISTED_JUMP.readBoolean(configuration);
        final String language = LANGUAGE.read(configuration);
        final double music = MUSIC.readDouble(configuration);
        final double effects = EFFECTS.readDouble(configuration);
        final List<Bindings> bindings = new ArrayList<>();
        if (BINDINGS.isPresent(configuration))
        {
            for (final JsonValue player : BINDINGS.read(configuration))
            {
                bindings.add(readBindings(player, bindings.size(), version < SPLIT_CONTROLS_VERSION));
            }
        }
        final String story = STORY.read(configuration);
        final String difficulty = DIFFICULTY.read(configuration);
        final boolean wholeScaling = WHOLE_SCALING.readBoolean(configuration);
        final boolean verticalSync = VERTICAL_SYNC.readBoolean(configuration);
        final boolean touchLeft = TOUCH_LEFT.readBoolean(configuration);
        final int touchSize = TOUCH_SIZE.readInt(configuration);
        final boolean jumpWithUp = JUMP_WITH_UP.readBoolean(configuration);
        final boolean dynamicEffects = DYNAMIC_EFFECTS.readBoolean(configuration);
        final String mode = MODE.read(configuration);
        final String stage = STAGE.read(configuration);
        final int seed = SEED.readInt(configuration);
        final boolean splitScreen = SPLIT_SCREEN.readBoolean(configuration);
        configuration.checkAllRead();
        return new Options(view,
                           originalGame,
                           filter,
                           swordLevel,
                           assistedJump,
                           language,
                           music,
                           effects,
                           bindings.isEmpty() ? Options.DEFAULT.bindings() : bindings,
                           story,
                           difficulty,
                           wholeScaling,
                           verticalSync,
                           touchLeft,
                           touchSize,
                           jumpWithUp,
                           dynamicEffects,
                           mode,
                           stage,
                           seed,
                           splitScreen);
    }

    /**
     * Bring the members of the version 1 to the version 2: the two options of the effects become one, on if either was.
     * A member of an object is not removed: the object is written again without the two.
     * 
     * @param root The root of a document of the version 1.
     * @return The root with the members of the version 2.
     */
    private static JsonObject mergeEffects(JsonObject root)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        for (int i = 0; i < root.size(); i++)
        {
            final String name = root.getKey(i);
            if (!FIRST_CINEMATIC_EFFECTS.equals(name) && !FIRST_AMBIENCE.equals(name))
            {
                writer.name(name).value(root.getValue(i));
            }
        }
        final boolean cinematics = root.has(FIRST_CINEMATIC_EFFECTS) && root.get(FIRST_CINEMATIC_EFFECTS).asBoolean();
        final boolean ambience = !root.has(FIRST_AMBIENCE) || root.get(FIRST_AMBIENCE).asBoolean();
        writer.name(DYNAMIC_EFFECTS.getName()).value(cinematics || ambience);
        writer.endObject();
        return new JsonReader().read(writer.toBytes(), root.getSource()).asObject();
    }

    /**
     * Bring the members of the version 3 to the version 4: the sword level, written off by default until then, is
     * dropped and takes its default of today. A member of an object is not removed: the object is written again
     * without it.
     * 
     * @param root The root of a document of the version 3.
     * @return The root with the members of the version 4.
     */
    private static JsonObject dropSwordLevel(JsonObject root)
    {
        if (!root.has(SWORD_LEVEL.getName()))
        {
            return root;
        }
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        for (int i = 0; i < root.size(); i++)
        {
            final String name = root.getKey(i);
            if (!SWORD_LEVEL.getName().equals(name))
            {
                writer.name(name).value(root.getValue(i));
            }
        }
        writer.endObject();
        return new JsonReader().read(writer.toBytes(), root.getSource()).asObject();
    }

    /**
     * Write the options as the bytes of the file. The bindings of a player list the actions they declare; an action
     * they do not declare is not kept, and has its default keys when the file is read.
     * 
     * @param options The options.
     * @return The bytes of the file.
     */
    public static byte[] write(Options options)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(Configuration.FORMAT).value(FORMAT);
        writer.name(Configuration.VERSION).value(VERSION);
        writer.name(VIEW.getName()).value(fileName(options.view()));
        writer.name(ORIGINAL_GAME.getName()).value(options.originalGame());
        writer.name(FILTER.getName()).value(options.filter());
        writer.name(SWORD_LEVEL.getName()).value(options.swordLevel());
        writer.name(ASSISTED_JUMP.getName()).value(options.assistedJump());
        writer.name(LANGUAGE.getName()).value(options.language());
        writer.name(MUSIC.getName()).value(options.musicVolume());
        writer.name(EFFECTS.getName()).value(options.effectsVolume());
        writer.name(STORY.getName()).value(options.story());
        writer.name(DIFFICULTY.getName()).value(options.difficulty());
        writer.name(WHOLE_SCALING.getName()).value(options.wholeScaling());
        writer.name(VERTICAL_SYNC.getName()).value(options.verticalSync());
        writer.name(TOUCH_LEFT.getName()).value(options.touchLeftHanded());
        writer.name(TOUCH_SIZE.getName()).value(options.touchSize());
        writer.name(JUMP_WITH_UP.getName()).value(options.jumpWithUp());
        writer.name(DYNAMIC_EFFECTS.getName()).value(options.dynamicEffects());
        writer.name(MODE.getName()).value(options.mode());
        writer.name(STAGE.getName()).value(options.stage());
        writer.name(SEED.getName()).value(options.seed());
        writer.name(SPLIT_SCREEN.getName()).value(options.splitScreen());
        writer.name(BINDINGS.getName()).beginArray();
        for (final Bindings bindings : options.bindings())
        {
            bindings.write(writer);
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Read the bindings of a player. An action the document does not hold, as the actions of the cheat mode in a file
     * written before them, takes its default bindings ({@link Actions#createDefaultBindings(int)}). Such a file may
     * also be older than the back key of an Android device ({@link Key#BACK}): its back action takes it, since unbound
     * it closes the game. A file older than the two control keys apart takes them apart ({@link #splitControls}).
     * 
     * @param document The bindings document of the player.
     * @param player The index of the player: only the first one can have a file older than the back key.
     * @param older {@code true} if the file is older than the two control keys apart.
     * @return The bindings of every action.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is invalid.
     */
    static Bindings readBindings(JsonValue document, int player, boolean older)
    {
        Bindings read = Bindings.read(document, Actions.createDefaultBindings(player));
        if (player == 0 && isPartial(document) && !hasCode(read, Actions.BACK, Key.BACK))
        {
            read = new BindingsBuilder(read).bind(Actions.BACK, Key.BACK).build();
        }
        return older ? splitControls(read) : read;
    }

    /**
     * Give the default keys of today to the stroke and to the control of the cheat mode which have those of before: a
     * control on the two control keys keeps the left one, and a stroke on the two, or on the left one alone as the
     * control (the older default), takes the right one, unless the player gave it to another action. Other keys are his
     * own choice and stay, as the buttons of the gamepad.
     * 
     * @param read The bindings of the player.
     * @return The bindings.
     */
    private static Bindings splitControls(Bindings read)
    {
        final int[] stroke = PlayerBindings.getKeys(read, Actions.ATTACK);
        final int[] control = PlayerBindings.getKeys(read, Actions.CONTROL);
        final boolean first = isExactly(stroke, Key.CONTROL_LEFT)
                              && isExactly(control, Key.CONTROL_LEFT)
                              && Actions.LIST.stream().noneMatch(action -> hasCode(read, action, Key.CONTROL_RIGHT));
        final BindingsBuilder builder = new BindingsBuilder(read);
        if (first || isExactly(stroke, Key.CONTROL_LEFT, Key.CONTROL_RIGHT))
        {
            builder.unbind(Actions.ATTACK, Key.CONTROL_LEFT);
            if (first)
            {
                builder.bind(Actions.ATTACK, Key.CONTROL_RIGHT);
            }
        }
        if (isExactly(control, Key.CONTROL_LEFT, Key.CONTROL_RIGHT))
        {
            builder.unbind(Actions.CONTROL, Key.CONTROL_RIGHT);
        }
        return builder.build();
    }

    /**
     * Tell if keys are some keys, in any order.
     * 
     * @param keys The keys.
     * @param expected The keys expected, each once.
     * @return {@code true} if the same.
     */
    private static boolean isExactly(int[] keys, int... expected)
    {
        return keys.length == expected.length
               && IntStream.of(expected).allMatch(key -> IntStream.of(keys).anyMatch(other -> other == key));
    }

    /**
     * Tell if an action has a button.
     * 
     * @param bindings The bindings.
     * @param action The action.
     * @param button The code of the button.
     * @return {@code true} if the button is one of the action.
     */
    private static boolean hasCode(Bindings bindings, Action action, int button)
    {
        return IntStream.of(bindings.getCodes(action)).anyMatch(code -> code == button);
    }

    /**
     * Tell if a bindings document lacks an action of the game: it was written before the game had it.
     * 
     * @param player The bindings document of the player, valid.
     * @return {@code true} if an action of {@link Actions#LIST} is missing.
     */
    private static boolean isPartial(JsonValue player)
    {
        final JsonObject actions = player.asObject().get(Bindings.ACTIONS).asObject();
        return Actions.LIST.stream().anyMatch(action -> !actions.has(action.name()));
    }

    /**
     * Get the name of a view in the file.
     * 
     * @param view The view.
     * @return The name, lowercase.
     */
    private static String fileName(ViewMode view)
    {
        return view.name().toLowerCase(Locale.ROOT);
    }

    /**
     * Get the names of the views the player chooses in the file: every view but the one of the original, which is the
     * option "Original game".
     * 
     * @return The names.
     */
    private static String[] viewNames()
    {
        return Options.VIEWS.stream().map(OptionsFile::fileName).toArray(String[]::new);
    }

    /**
     * Get the languages of the file: the system, then those of the game.
     * 
     * @return The languages.
     */
    private static String[] languages()
    {
        final List<String> languages = new ArrayList<>();
        languages.add(Options.SYSTEM_LANGUAGE);
        languages.addAll(Strings.LANGUAGES);
        return languages.toArray(new String[0]);
    }

    /**
     * Private constructor.
     */
    private OptionsFile()
    {
        throw new UnsupportedOperationException();
    }
}
