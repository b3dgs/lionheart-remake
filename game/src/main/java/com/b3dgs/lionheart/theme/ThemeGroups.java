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

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The tints of a theme by group (requirements, "Tint by group"), the member {@code groups} of {@code tints}: the
 * background (sky, layers, 2.5D ground, light, water), the foreground (tiles) and the enemies (every actor). The hero,
 * his mount, the panel and the particles keep their colours. A tint comes last: after the lists of colours by line and
 * the change of the colours under the water. A group that is not named keeps its colours.
 * 
 * <pre>
 * "tints": {"palette": ["000", "eca"],
 *           "groups": {"background": {"color": "138", "amount": 0.4}, "enemies": {"color": "a22"}}}
 * </pre>
 * 
 * @param background The tint of the background.
 * @param foreground The tint of the tiles.
 * @param enemies The tint of the actors.
 */
public record ThemeGroups(ThemeTint background, ThemeTint foreground, ThemeTint enemies)
{
    /** No tint. */
    public static final ThemeGroups NONE = new ThemeGroups(ThemeTint.NONE, ThemeTint.NONE, ThemeTint.NONE);
    /** Part of the way to the colour by default, as in a theme of the engine. */
    public static final double DEFAULT_AMOUNT = 0.5;

    /** Member of the groups in the tints. */
    private static final String MEMBER_GROUPS = "groups";
    /** Member of the background. */
    private static final String MEMBER_BACKGROUND = "background";
    /** Member of the tiles. */
    private static final String MEMBER_FOREGROUND = "foreground";
    /** Member of the actors. */
    private static final String MEMBER_ENEMIES = "enemies";
    /** Member of the colour. */
    private static final String MEMBER_COLOR = "color";
    /** Member of the part of the way. */
    private static final String MEMBER_AMOUNT = "amount";

    /**
     * Read the groups of the tints of a theme.
     * 
     * @param tints The part of the theme, {@code null} for none.
     * @param depth The bits per component of the colours of the theme.
     * @return The groups, {@link #NONE} if the part has none.
     * @throws com.b3dgs.lionengine.DefinitionException If a group is refused.
     */
    static ThemeGroups read(JsonValue tints, int depth)
    {
        if (tints == null || !ThemeJson.object(tints).has(MEMBER_GROUPS))
        {
            return NONE;
        }
        final JsonObject groups = ThemeJson.object(tints.asObject().get(MEMBER_GROUPS));
        ThemeJson.checkMembers(groups, MEMBER_BACKGROUND, MEMBER_FOREGROUND, MEMBER_ENEMIES);
        return new ThemeGroups(readTint(groups, MEMBER_BACKGROUND, depth),
                               readTint(groups, MEMBER_FOREGROUND, depth),
                               readTint(groups, MEMBER_ENEMIES, depth));
    }

    /**
     * Read the tint of a group.
     * 
     * @param groups The groups.
     * @param name The name of the group.
     * @param depth The bits per component of the colours of the theme.
     * @return The tint, {@link ThemeTint#NONE} if the group is not named.
     */
    private static ThemeTint readTint(JsonObject groups, String name, int depth)
    {
        if (!groups.has(name))
        {
            return ThemeTint.NONE;
        }
        final JsonObject tint = ThemeJson.object(groups.get(name));
        ThemeJson.checkMembers(tint, MEMBER_COLOR, MEMBER_AMOUNT);
        return new ThemeTint(ThemeJson.color(tint, MEMBER_COLOR),
                             ThemeJson.number(tint, MEMBER_AMOUNT, DEFAULT_AMOUNT, 0.0, 1.0),
                             depth);
    }
}
