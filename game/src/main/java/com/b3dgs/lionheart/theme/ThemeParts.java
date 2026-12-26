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

import java.util.Arrays;
import java.util.function.Function;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The parts of a theme file read with their members (requirement T1), for the drawing of a stage.
 * 
 * <pre>
 * "gradation": {"foreground": {"1": [{"line": 16, "color": "ccc"}]}, "background": {"9": [...]}}
 * "tints": {"palette": ["015", "ccc", ...], "groups": {"enemies": {"color": "a22", "amount": 0.3}}}
 * </pre>
 * 
 * <p>
 * The tints may shift the colours of their palette ({@link ThemeTints}) and tint the background, the tiles and the
 * actors apart ({@link ThemeGroups}): the sky below has its tint, the other parts have none, their drawing gives it.
 * </p>
 * 
 * @param sky The sky.
 * @param foreground The list of the colours of the tiles by line of the map ({@code .FOR}), {@link ThemeList#NONE} if
 *            none.
 * @param background The list of the colours of the second playfield by line of the background ({@code .BCK}),
 *            {@link ThemeList#NONE} if none.
 * @param palette The {@value ThemeColor#REGISTER_COUNT} colour registers of the stage, {@code 0xRRGGBB}
 *            ({@link ThemeColor#registers(int[])}).
 * @param layers The layers of the background, {@code null} if none.
 * @param ground The 2.5D ground, {@code null} if none.
 * @param water The water or the lava, {@code null} if none.
 * @param light The light source, {@code null} if none.
 * @param flash The colour register of the hit flash ({@link ThemeFile#flash()}).
 * @param objects The colour registers of the objects, those of {@code palette} but the colours that the tints change
 *            for the objects alone. A register that differs is drawn in this colour on every line: no list, no water.
 * @param groups The tints by group, {@link ThemeGroups#NONE} if none.
 * @param ambience The particles, {@code null} if none.
 * @param pulse The colour register of the tiles and of the objects that changes in time, {@code null} if none.
 */
public record ThemeParts(ThemeSky sky,
                         ThemeList foreground,
                         ThemeList background,
                         int[] palette,
                         ThemeLayers layers,
                         ThemeGround ground,
                         ThemeWater water,
                         ThemeLight light,
                         int flash,
                         int[] objects,
                         ThemeGroups groups,
                         ThemeAmbience ambience,
                         ThemePulse pulse)
{
    /** Member of the list of the tiles. */
    private static final String MEMBER_FOREGROUND = "foreground";
    /** Member of the list of the second playfield. */
    private static final String MEMBER_BACKGROUND = "background";

    /**
     * Create parts whose objects have the colours of the tiles, without tint by group, particles nor pulse.
     * 
     * @param sky The sky.
     * @param foreground The list of the colours of the tiles.
     * @param background The list of the colours of the second playfield.
     * @param palette The colour registers of the stage.
     * @param layers The layers of the background, {@code null} if none.
     * @param ground The 2.5D ground, {@code null} if none.
     * @param water The water or the lava, {@code null} if none.
     * @param light The light source, {@code null} if none.
     * @param flash The colour register of the hit flash.
     */
    public ThemeParts(ThemeSky sky,
                      ThemeList foreground,
                      ThemeList background,
                      int[] palette,
                      ThemeLayers layers,
                      ThemeGround ground,
                      ThemeWater water,
                      ThemeLight light,
                      int flash)
    {
        this(sky,
             foreground,
             background,
             palette,
             layers,
             ground,
             water,
             light,
             flash,
             palette,
             ThemeGroups.NONE,
             null,
             null);
    }

    /**
     * Load the parts of a theme file.
     * 
     * @param resources The resources of the game.
     * @param key The key of the theme file.
     * @return The parts.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused.
     */
    public static ThemeParts load(Resources resources, ResourceKey key)
    {
        return of(ThemeFile.load(resources, key));
    }

    /**
     * Read the parts of a theme.
     * 
     * @param theme The theme file.
     * @return The parts.
     * @throws com.b3dgs.lionengine.DefinitionException If a part is refused.
     */
    public static ThemeParts of(ThemeFile theme)
    {
        ThemeList foreground = ThemeList.NONE;
        ThemeList background = ThemeList.NONE;
        if (theme.gradation() != null)
        {
            final JsonObject gradation = ThemeJson.object(theme.gradation());
            foreground = ThemeList.read(gradation.has(MEMBER_FOREGROUND) ? gradation.get(MEMBER_FOREGROUND) : null);
            background = ThemeList.read(gradation.has(MEMBER_BACKGROUND) ? gradation.get(MEMBER_BACKGROUND) : null);
        }
        final ThemeLayers themeLayers = part(theme.layers(), ThemeLayers::read);
        final ThemeGround themeGround = part(theme.ground(), ThemeGround::read);
        final ThemeWater themeWater = part(theme.water(), ThemeWater::read);
        final ThemeLight themeLight = part(theme.light(), ThemeLight::read);
        final ThemeGroups themeGroups = ThemeGroups.read(theme.tints(), theme.colorDepth());
        final ThemeSky themeSky = ThemeSky.read(theme.sky(), theme.colorDepth());
        return new ThemeParts(themeSky.withTint(themeGroups.background()),
                              foreground,
                              background,
                              palette(theme.tints()),
                              themeLayers,
                              themeGround,
                              themeWater,
                              themeLight,
                              theme.flash(),
                              ThemeTints.objects(theme.tints()),
                              themeGroups,
                              part(theme.ambience(), ThemeAmbience::read),
                              part(theme.pulse(), ThemePulse::read));
    }

    /**
     * Read an optional part.
     * 
     * @param <T> The type of the part.
     * @param value The value of the part, {@code null} if the theme has none.
     * @param reader Reads it.
     * @return The part, {@code null} if none.
     */
    private static <T> T part(JsonValue value, Function<JsonValue, T> reader)
    {
        return value == null ? null : reader.apply(value);
    }

    /**
     * Read the colour registers of the tints, their shift applied.
     * 
     * @param tints The part of the theme, {@code null} for none: every register black.
     * @return The registers.
     * @throws com.b3dgs.lionengine.DefinitionException If the part is refused.
     */
    public static int[] palette(JsonValue tints)
    {
        return ThemeTints.palette(tints);
    }

    /**
     * Tell if the stage has two playfields: the layers of the background behind the tiles
     * (docs/reference/formats/copper.md, "Screen"). The first column then shows the map 24 pixels right of the camera,
     * 20 with one playfield.
     * 
     * @return {@code true} if the theme has layers.
     */
    public boolean hasTwoPlayfields()
    {
        return layers != null;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeParts other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeParts[sky=" + sky + ", foreground=" + foreground + ", background=" + background + ", palette="
               + Arrays.toString(palette) + ", layers=" + layers + ", ground=" + ground + ", water=" + water
               + ", light=" + light + ", flash=" + flash
               + ", objects=" + Arrays.toString(objects) + ", groups=" + groups + ", ambience=" + ambience
               + ", pulse=" + pulse + "]";
    }

    /**
     * Get the components, compared and hashed with the content of their arrays.
     * 
     * @return The components.
     */
    private Object[] components()
    {
        return new Object[]
        {
            sky,
            foreground,
            background,
            palette,
            layers,
            ground,
            water,
            light,
            Integer.valueOf(flash),
            objects,
            groups,
            ambience,
            pulse
        };
    }
}
