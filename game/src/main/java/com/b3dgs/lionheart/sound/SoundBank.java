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
import java.util.Map;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The effects of every module of sounds, read from {@code sounds/sounds.json} ({@code lionheart.sounds}): a module is
 * the sound bank of a music module, and the number of an effect is the same in each (the instrument changes).
 */
public final class SoundBank
{
    /** Key of the file. */
    public static final ResourceKey FILE = new ResourceKey("sounds/sounds.json");
    /** Folder of the samples. */
    private static final String FOLDER = "sounds/";
    /** Member of the sample. */
    private static final String FILE_MEMBER = "file";
    /** Format of the file. */
    private static final String FORMAT = "lionheart.sounds";

    /** The effects of each module, by number. */
    private final Map<String, Map<Integer, SoundEffect>> modules = new HashMap<>();

    /**
     * Read the bank from the root of the file.
     * 
     * @param root The root of the file.
     * @throws DefinitionException If the format is not the one of the file.
     */
    public SoundBank(JsonValue root)
    {
        super();

        final JsonObject object = root.asObject();
        if (!FORMAT.equals(object.get("format").asString()))
        {
            throw new DefinitionException("Not a sounds file", FILE.path(), root.getLine(), root.getColumn(), "$");
        }
        final JsonArray list = object.get("modules").asArray();
        for (int i = 0; i < list.size(); i++)
        {
            final JsonObject module = list.get(i).asObject();
            final Map<Integer, SoundEffect> effects = new HashMap<>();
            final JsonArray rows = module.get("effects").asArray();
            for (int j = 0; j < rows.size(); j++)
            {
                final JsonObject row = rows.get(j).asObject();
                final boolean sample = row.has(FILE_MEMBER) && row.get("length").asInt() > 0;
                final int effect = row.get("effect").asInt();
                effects.put(Integer.valueOf(effect),
                            new SoundEffect(effect,
                                            row.get("lock").asInt(),
                                            row.get("priority").asInt(),
                                            sample ? new ResourceKey(FOLDER + row.get(FILE_MEMBER).asString()) : null));
            }
            modules.put(module.get("module").asString(), effects);
        }
    }

    /**
     * Read the bank of the game, or of its override.
     * 
     * @param resources The resources of the game.
     * @return The bank.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     */
    public static SoundBank load(Resources resources)
    {
        return new SoundBank(DataFiles.read(resources, FILE));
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
        final Map<Integer, SoundEffect> effects = modules.get(module);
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
        return modules.containsKey(module);
    }
}
