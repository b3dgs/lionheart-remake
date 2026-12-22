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
package com.b3dgs.lionheart.theme;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * A theme file, {@code worlds/<world>/theme/<theme>.json}: one file, apart from tiles and levels, with the parts of
 * requirement T1: sky, gradation of the foreground, tints by group, layers, 2.5D ground, water or lava, light source,
 * ambience. Every stage has a sky; the other parts are optional.
 * 
 * <p>
 * Version 1 holds each part as a placeholder: a JSON value the reader keeps as it is, for batch G09 to give each part
 * its own members (and the converter of G03 to write them).
 * 
 * <pre>
 * {"format": "lionheart.theme", "version": 1, "sky": {}, "water": {}, "flash": 17}
 * </pre>
 * 
 * <p>
 * The colour register of the hit flash is of the theme too: a silhouette takes the colour the theme gives it
 * (docs/reference/specs/objects.md, "Colour of the hit flash").
 * </p>
 * 
 * @param sky The sky: colours at chosen heights.
 * @param gradation The gradation of the foreground, {@code null} if none.
 * @param tints The tints of the background, the foreground and the enemies, {@code null} if none.
 * @param layers The layers of the background, {@code null} if none.
 * @param ground The 2.5D ground, {@code null} if none.
 * @param water The water or the lava, {@code null} if none.
 * @param light The light source, moon or sun, {@code null} if none.
 * @param ambience The particles and the music, {@code null} if none.
 * @param flash The colour register of the hit flash, {@value #FLASH} by default.
 */
public record ThemeFile(JsonValue sky,
                        JsonValue gradation,
                        JsonValue tints,
                        JsonValue layers,
                        JsonValue ground,
                        JsonValue water,
                        JsonValue light,
                        JsonValue ambience,
                        int flash)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "theme";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Colour register of the hit flash of a theme that names none: the one of the stages of 3 planes. */
    public static final int FLASH = 1;

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Sky. */
    private static final Parameter<JsonValue> SKY_MEMBER = SCHEMA.value("sky")
                                                                 .description("Sky: colours at chosen heights (G09).")
                                                                 .required();
    /** Gradation. */
    private static final Parameter<JsonValue> GRADATION_MEMBER = SCHEMA.value("gradation")
                                                                       .description(
                                                                           "Gradation of the foreground (G09).")
                                                                       .optional();
    /** Tints. */
    private static final Parameter<JsonValue> TINTS_MEMBER = SCHEMA.value("tints")
                                                                   .description("Tints by group (G09).")
                                                                   .optional();
    /** Layers. */
    private static final Parameter<JsonValue> LAYERS_MEMBER = SCHEMA.value("layers")
                                                                    .description("Layers of the background (G09).")
                                                                    .optional();
    /** Ground. */
    private static final Parameter<JsonValue> GROUND_MEMBER = SCHEMA.value("ground")
                                                                    .description("2.5D ground (G09).")
                                                                    .optional();
    /** Water. */
    private static final Parameter<JsonValue> WATER_MEMBER = SCHEMA.value("water")
                                                                   .description("Water or lava (G09).")
                                                                   .optional();
    /** Light. */
    private static final Parameter<JsonValue> LIGHT_MEMBER = SCHEMA.value("light")
                                                                   .description("Light source, moon or sun (G09).")
                                                                   .optional();
    /** Ambience. */
    private static final Parameter<JsonValue> AMBIENCE_MEMBER = SCHEMA.value("ambience")
                                                                      .description("Particles and music (G09).")
                                                                      .optional();
    /** Hit flash. */
    private static final Parameter<Integer> FLASH_MEMBER = SCHEMA.integer("flash")
                                                                 .description("Colour register of the hit flash.")
                                                                 .min(Integer.valueOf(0))
                                                                 .max(Integer.valueOf(ThemeColor.REGISTER_COUNT - 1))
                                                                 .defaultValue(Integer.valueOf(FLASH));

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
     * Load a theme file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The theme.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static ThemeFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a theme file.
     * 
     * @param root The root of the document.
     * @return The theme.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static ThemeFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final ThemeFile theme = new ThemeFile(SKY_MEMBER.read(configuration),
                                              readPart(GRADATION_MEMBER, configuration),
                                              readPart(TINTS_MEMBER, configuration),
                                              readPart(LAYERS_MEMBER, configuration),
                                              readPart(GROUND_MEMBER, configuration),
                                              readPart(WATER_MEMBER, configuration),
                                              readPart(LIGHT_MEMBER, configuration),
                                              readPart(AMBIENCE_MEMBER, configuration),
                                              FLASH_MEMBER.readInt(configuration));
        configuration.checkAllRead();
        return theme;
    }

    /**
     * Read an optional part.
     * 
     * @param part The part.
     * @param configuration The root.
     * @return The value of the part, {@code null} if the file has none.
     */
    private static JsonValue readPart(Parameter<JsonValue> part, Configuration configuration)
    {
        if (part.isPresent(configuration))
        {
            return part.read(configuration);
        }
        return null;
    }
}
