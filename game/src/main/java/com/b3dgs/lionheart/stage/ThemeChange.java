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
package com.b3dgs.lionheart.stage;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Another theme in a part of a stage, the member {@code themeChange} of its file ({@link StageFile#change()}): the
 * colours slide to it while the middle of the hero is in the part, and back once he left it (requirement T4,
 * docs/remake/themes.md, "Slide between two themes"). Only the picture changes: the water, the rules and the objects
 * are those of the stage.
 * 
 * <pre>
 * {"theme": "worlds/custom/theme/dawn.json", "from": 44, "to": 60}
 * </pre>
 * 
 * @param theme The key of the theme file.
 * @param from The left of the part, cells from the left of the level, included.
 * @param to The right of the part, cells from the left of the level, excluded; {@link Double#POSITIVE_INFINITY} for the
 *            end of the level, when the file does not give it.
 */
public record ThemeChange(ResourceKey theme, double from, double to)
{
    /** Members of a change. */
    private static final Schema SCHEMA = new Schema();
    /** Theme. */
    private static final Parameter<String> THEME_MEMBER = SCHEMA.resourceKey("theme")
                                                                .description("Theme file of the part of the level.")
                                                                .minLength(1)
                                                                .required();
    /** Left of the part. */
    private static final Parameter<Double> FROM_MEMBER = SCHEMA.real("from")
                                                               .description("Left of the part of the level, cells.")
                                                               .min(Double.valueOf(0.0))
                                                               .required();
    /** Right of the part. */
    private static final Parameter<Double> TO_MEMBER = SCHEMA.real("to")
                                                             .description("Right of the part of the level, cells, "
                                                                          + "excluded; none for the end of the level.")
                                                             .min(Double.valueOf(0.0))
                                                             .optional();

    /**
     * Get the schema of a change, for the schema of the stage file.
     * 
     * @return The schema.
     */
    static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a change.
     * 
     * @param configuration The object of the change.
     * @return The change.
     * @throws com.b3dgs.lionengine.DefinitionException If the change is refused, or its right is not after its left.
     */
    static ThemeChange read(Configuration configuration)
    {
        final double from = FROM_MEMBER.read(configuration).doubleValue();
        final double to = TO_MEMBER.isPresent(configuration) ? TO_MEMBER.read(configuration).doubleValue()
                                                             : Double.POSITIVE_INFINITY;
        if (to <= from)
        {
            throw configuration.createError(TO_MEMBER.getName(), "Not after the left of the change: " + to);
        }
        return new ThemeChange(new ResourceKey(THEME_MEMBER.read(configuration)), from, to);
    }

    /**
     * Tell if the theme is the one of a place.
     * 
     * @param x The place, cells from the left of the level.
     * @return {@code true} if it is in the part of the change.
     */
    public boolean isAt(double x)
    {
        return x >= from && x < to;
    }
}
