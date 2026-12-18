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
package com.b3dgs.lionheart.sound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The effects of every module of sounds, read from {@code sounds/sounds.json} ({@code lionheart.sounds}): a module is
 * the sound bank of a music module, and the number of an effect is the same in each (the instrument changes).
 * 
 * <pre>
 * {"format": "lionheart.sounds", "version": 1, "clock": 3546895, "modules": [{"module": "1-x", "effects": [
 *   {"effect": 1, "note": 47, "period": 960, "rate": 3695, "lock": 20, "priority": 5, "file": "1-x/sample-10.wav",
 *    "length": 204},
 *   {"effect": 0, "note": 80, "period": 143, "rate": 24803, "lock": 20, "priority": 3, "synthetic": true,
 *    "length": 0}]}]}
 * </pre>
 */
public final class SoundBank
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "sounds";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Key of the file. */
    public static final ResourceKey FILE = new ResourceKey("sounds/sounds.json");
    /** Folder of the samples. */
    private static final String FOLDER = "sounds/";

    /** Schema of an effect. */
    private static final Schema EFFECT = new Schema();
    /** Number of the effect. */
    private static final Parameter<Integer> NUMBER = EFFECT.integer("effect")
                                                           .description("Number of the effect, alike in each module.")
                                                           .required();
    /** Note of the original. */
    private static final Parameter<Integer> NOTE = EFFECT.integer("note")
                                                         .description("Note of the effect in the original.")
                                                         .min(Integer.valueOf(0))
                                                         .optional();
    /** Period of the original. */
    private static final Parameter<Integer> PERIOD = EFFECT.integer("period")
                                                           .description("Period of the Amiga of the note.")
                                                           .min(Integer.valueOf(1))
                                                           .optional();
    /** Rate of the sample. */
    private static final Parameter<Integer> RATE = EFFECT.integer("rate")
                                                         .description("Samples per second of the period.")
                                                         .min(Integer.valueOf(1))
                                                         .optional();
    /** Lock of the effect. */
    private static final Parameter<Integer> LOCK = EFFECT.integer("lock")
                                                         .description("Steps before an effect of lower priority.")
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Priority of the effect. */
    private static final Parameter<Integer> PRIORITY = EFFECT.integer("priority")
                                                             .description("Priority, the highest wins.")
                                                             .min(Integer.valueOf(0))
                                                             .required();
    /** Effect made by synthesis. */
    private static final Parameter<Boolean> SYNTHETIC = EFFECT.bool("synthetic")
                                                              .description("Made by synthesis: no sample, silent.")
                                                              .defaultValue(Boolean.FALSE);
    /** File of the recorded sound of the effect. */
    private static final Parameter<String> SAMPLE = EFFECT.text("file")
                                                          .description("File of the recorded sound, from the folder sounds/.")
                                                          .optional();
    /** Length of the sample. */
    private static final Parameter<Integer> LENGTH = EFFECT.integer("length")
                                                           .description("Length of the sample in words, 0 for none.")
                                                           .min(Integer.valueOf(0))
                                                           .required();
    /** Schema of a module. */
    private static final Schema MODULE = new Schema();
    /** Name of the module. */
    private static final Parameter<String> NAME = MODULE.text("module")
                                                        .description("Module of sounds, such as 1-x.")
                                                        .minLength(1)
                                                        .required();
    /** Effects of the module. */
    private static final Parameter<List<Configuration>> EFFECTS = MODULE.object("effects", EFFECT)
                                                                                .description("The effects.")
                                                                                .list()
                                                                                .required();
    /** Schema of the file. */
    private static final Schema SCHEMA = new Schema();
    /** Clock of the original. */
    private static final Parameter<Integer> CLOCK = SCHEMA.integer("clock")
                                                          .description("Clock of the Amiga of the periods, Hz.")
                                                          .min(Integer.valueOf(1))
                                                          .optional();
    /** Modules of the file. */
    private static final Parameter<List<Configuration>> MODULES = SCHEMA.object("modules", MODULE)
                                                                                .description("The modules of sounds.")
                                                                                .list()
                                                                                .required();

    static
    {
        EFFECT.close();
        MODULE.close();
        SCHEMA.close();
    }

    /** The effects of each module, by number. */
    private final Map<String, Map<Integer, SoundEffect>> moduleEffects = new HashMap<>();

    /**
     * Read the bank from the root of the file.
     * 
     * @param root The root of the file.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public SoundBank(JsonValue root)
    {
        super();

        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        if (CLOCK.isPresent(configuration))
        {
            CLOCK.readInt(configuration);
        }
        for (final Configuration module : MODULES.read(configuration))
        {
            final String name = NAME.read(module);
            if (moduleEffects.containsKey(name))
            {
                throw module.createError(NAME.getName(), "Module named twice: " + name);
            }
            final Map<Integer, SoundEffect> effects = new HashMap<>();
            for (final Configuration row : EFFECTS.read(module))
            {
                final SoundEffect effect = readEffect(row);
                if (effects.put(Integer.valueOf(effect.effect()), effect) != null)
                {
                    throw row.createError(NUMBER.getName(), "Effect named twice: " + effect.effect());
                }
            }
            moduleEffects.put(name, effects);
        }
        configuration.checkAllRead();
    }

    /**
     * Get the schema of the file, for the editor.
     * 
     * @return The schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a bank, checked by its schema: the reader of the editor.
     * 
     * @param root The root of the file.
     * @return The bank.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public static SoundBank read(JsonValue root)
    {
        return new SoundBank(root);
    }

    /**
     * Read the bank of the game, or of its override.
     * 
     * @param resources The resources of the game.
     * @return The bank.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file breaks its schema.
     */
    public static SoundBank load(Resources resources)
    {
        return new SoundBank(DataFiles.read(resources, FILE));
    }

    /**
     * Read an effect: the members of the original are checked and not kept.
     * 
     * @param row The effect.
     * @return The effect.
     * @throws com.b3dgs.lionengine.DefinitionException If the effect breaks its schema.
     */
    private static SoundEffect readEffect(Configuration row)
    {
        for (final Parameter<Integer> original : List.of(NOTE, PERIOD, RATE))
        {
            if (original.isPresent(row))
            {
                original.readInt(row);
            }
        }
        final boolean synthetic = SYNTHETIC.readBoolean(row);
        final boolean sample = SAMPLE.isPresent(row) && !synthetic;
        final String file = SAMPLE.isPresent(row) ? SAMPLE.read(row) : null;
        final int length = LENGTH.readInt(row);
        return new SoundEffect(NUMBER.readInt(row),
                               LOCK.readInt(row),
                               PRIORITY.readInt(row),
                               sample && length > 0 ? new ResourceKey(FOLDER + file) : null);
    }

    /**
     * Get an effect of a module.
     * 
     * @param module The module of sounds, such as {@code 1-x}.
     * @param effect The number of the effect.
     * @return The effect, {@code null} if the module or the effect is not in the file.
     */
    public SoundEffect get(String module, int effect)
    {
        final Map<Integer, SoundEffect> effects = moduleEffects.get(module);
        if (effects == null)
        {
            return null;
        }
        return effects.get(Integer.valueOf(effect));
    }

    /**
     * Check a module.
     * 
     * @param module The module of sounds.
     * @return {@code true} if the file has it.
     */
    public boolean has(String module)
    {
        return moduleEffects.containsKey(module);
    }
}
