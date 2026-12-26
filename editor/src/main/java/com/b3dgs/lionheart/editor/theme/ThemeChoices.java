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
package com.b3dgs.lionheart.editor.theme;

import java.util.Arrays;
import java.util.Locale;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The choices a theme is made from (requirement T3), kept in the folder {@code choices} beside it, in a file of the
 * same name: the same choices give the same bytes. The game never reads them.
 * 
 * <pre>
 * {"format": "lionheart.theme-choices", "version": 1, "hour": "dusk", "warmth": 0.0, "contrast": 0.5, "limits": true,
 *  "ambience": "snow", "source": {"theme": "worlds/world-1/theme/1-1.json"}}
 * </pre>
 * 
 * @param hour The hour.
 * @param warmth From -1, cold, to 1, warm: how far every colour goes to the cold or to the warm colour.
 * @param contrast From 0 to 1: how far the colours of the base go to the light and to the shade of the hour.
 * @param limits {@code true} to stay inside the limits of the Amiga ({@link AmigaLimits}).
 * @param base The theme file whose layers, ground, water and lists are taken.
 * @param ambience The ambience ({@link ThemeAmbiences}), {@value #NO_AMBIENCE} for none, whatever the base has.
 */
public record ThemeChoices(Hour hour,
                           double warmth,
                           double contrast,
                           boolean limits,
                           ResourceKey base,
                           String ambience)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "theme-choices";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Ambience of a theme without its own. */
    public static final String NO_AMBIENCE = "none";
    /** The choices of a theme that names none: the day over the theme of 1-1. */
    public static final ThemeChoices DEFAULT = new ThemeChoices(Hour.DAY,
                                                                0.0,
                                                                0.5,
                                                                true,
                                                                new ResourceKey("worlds/world-1/theme/1-1.json"));

    /** Member of the hour. */
    static final String HOUR_NAME = "hour";
    /** Member of the warmth. */
    static final String WARMTH_NAME = "warmth";
    /** Member of the contrast. */
    static final String CONTRAST_NAME = "contrast";
    /** Member of the limits. */
    static final String LIMITS_NAME = "limits";
    /** Member of the ambience. */
    static final String AMBIENCE_NAME = "ambience";
    /** Member of the source. */
    static final String SOURCE = "source";
    /** Member of the theme file of the source. */
    static final String THEME = "theme";

    /** Step of a number in the editor. */
    private static final double STEP = 0.05;
    /** Members of the source. */
    private static final Schema SOURCE_SCHEMA = new Schema();
    /** Base theme. */
    private static final Parameter<String> THEME_MEMBER = SOURCE_SCHEMA.resourceKey(THEME)
                                                                       .description("Theme file that is recoloured.")
                                                                       .required();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Hour. */
    private static final Parameter<String> HOUR_MEMBER = SCHEMA.choice(HOUR_NAME, Hour.names())
                                                               .description("Hour: the key colours.")
                                                               .required();
    /** Warmth. */
    private static final Parameter<Double> WARMTH_MEMBER = SCHEMA.real(WARMTH_NAME)
                                                                 .description("From -1, cold, to 1, warm.")
                                                                 .min(Double.valueOf(-1.0))
                                                                 .max(Double.valueOf(1.0))
                                                                 .step(Double.valueOf(STEP))
                                                                 .required();
    /** Contrast. */
    private static final Parameter<Double> CONTRAST_MEMBER = SCHEMA.real(CONTRAST_NAME)
                                                                   .description("Share of the light and of the shade.")
                                                                   .min(Double.valueOf(0.0))
                                                                   .max(Double.valueOf(1.0))
                                                                   .step(Double.valueOf(STEP))
                                                                   .required();
    /** Limits. */
    private static final Parameter<Boolean> LIMITS_MEMBER = SCHEMA.bool(LIMITS_NAME)
                                                                  .description("Limits of the Amiga: 4,096 colours,"
                                                                               + " one colour change per line.")
                                                                  .defaultValue(Boolean.TRUE);
    /** Ambience. */
    private static final Parameter<String> AMBIENCE_MEMBER = SCHEMA.choice(AMBIENCE_NAME, ThemeAmbiences.names())
                                                                   .description("Particles over the scene.")
                                                                   .defaultValue(NO_AMBIENCE);
    /** Source. */
    private static final Parameter<Configuration> SOURCE_MEMBER = SCHEMA.object(SOURCE, SOURCE_SCHEMA)
                                                                        .description("What the theme is made from.")
                                                                        .required();

    static
    {
        SOURCE_SCHEMA.close();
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
     * Get the schema of the source, bound to the button that makes the theme.
     * 
     * @return The closed schema.
     */
    public static Schema getSourceSchema()
    {
        return SOURCE_SCHEMA;
    }

    /**
     * Create the source of choices, as their file holds it.
     * 
     * @param theme The base theme file.
     * @return The member {@value #SOURCE}.
     */
    static JsonValue createSource(String theme)
    {
        final byte[] bytes = new JsonWriter().beginObject().name(THEME).value(theme).endObject().toBytes();
        return new JsonReader().read(bytes, SOURCE);
    }

    /**
     * Load the choices of a theme.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The choices.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static ThemeChoices load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a file of choices.
     * 
     * @param root The root of the document.
     * @return The choices.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static ThemeChoices read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final Configuration source = SOURCE_MEMBER.read(configuration);
        final ThemeChoices choices = new ThemeChoices(Hour.of(HOUR_MEMBER.read(configuration)),
                                                      WARMTH_MEMBER.readDouble(configuration),
                                                      CONTRAST_MEMBER.readDouble(configuration),
                                                      LIMITS_MEMBER.readBoolean(configuration),
                                                      new ResourceKey(THEME_MEMBER.read(source)),
                                                      AMBIENCE_MEMBER.read(configuration));
        source.checkAllRead();
        configuration.checkAllRead();
        return choices;
    }

    /**
     * Create the choices.
     * 
     * @param hour The hour.
     * @param warmth From -1 to 1.
     * @param contrast From 0 to 1.
     * @param limits {@code true} to stay inside the limits of the Amiga.
     * @param base The theme file recoloured.
     * @param ambience The particles.
     * @throws IllegalArgumentException If a number is out of its range or the ambience unknown.
     */
    public ThemeChoices
    {
        if (!Arrays.asList(ThemeAmbiences.names()).contains(ambience))
        {
            throw new IllegalArgumentException("Not an ambience: " + ambience);
        }
        check(WARMTH_NAME, warmth, -1.0);
        check(CONTRAST_NAME, contrast, 0.0);
    }

    /**
     * Create choices without particles.
     * 
     * @param hour The hour.
     * @param warmth From -1 to 1.
     * @param contrast From 0 to 1.
     * @param limits {@code true} to stay inside the limits of the Amiga.
     * @param base The theme file recoloured.
     * @throws IllegalArgumentException If a number is out of its range.
     */
    public ThemeChoices(Hour hour, double warmth, double contrast, boolean limits, ResourceKey base)
    {
        this(hour, warmth, contrast, limits, base, NO_AMBIENCE);
    }

    /**
     * Check a number.
     * 
     * @param name The name of the number.
     * @param value The number.
     * @param min The least value, the most being 1.
     * @throws IllegalArgumentException If the number is out of its range.
     */
    private static void check(String name, double value, double min)
    {
        if (!(value >= min && value <= 1.0))
        {
            throw new IllegalArgumentException(String.format(Locale.ROOT,
                                                             "%s must be from %.0f to 1: %s",
                                                             name,
                                                             Double.valueOf(min),
                                                             Double.valueOf(value)));
        }
    }

    /**
     * Get the bytes of the file of the choices, the ambience only when there is one.
     * 
     * @return The bytes.
     */
    public byte[] write()
    {
        final JsonWriter writer = new JsonWriter().beginObject()
                                                  .name(Configuration.FORMAT)
                                                  .value(FORMAT)
                                                  .name(Configuration.VERSION)
                                                  .value(VERSION)
                                                  .name(HOUR_NAME)
                                                  .value(hour.getName())
                                                  .name(WARMTH_NAME)
                                                  .value(warmth)
                                                  .name(CONTRAST_NAME)
                                                  .value(contrast)
                                                  .name(LIMITS_NAME)
                                                  .value(limits);
        if (!NO_AMBIENCE.equals(ambience))
        {
            writer.name(AMBIENCE_NAME).value(ambience);
        }
        return writer.name(SOURCE).value(createSource(base.path())).endObject().toBytes();
    }
}
