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
package com.b3dgs.lionheart.view;

import java.nio.charset.StandardCharsets;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * The theme of 1-1 with a member more, for the tests of the drawing of the optional members of a theme.
 */
final class ThemeVariant
{
    /** The options of the remake without the ambience, whose leaves move over the picture of 1-1. */
    static final PictureOptions PLAIN = PictureOptions.of(false, false, false);

    /** The theme file. */
    private static final ResourceKey KEY = new ResourceKey("worlds/world-1/theme/1-1.json");
    /** Most bytes of the file. */
    private static final int MAX_FILE = 1 << 20;

    /**
     * Add text after the first place of another text in the theme file.
     * 
     * @param after The text, found in the file.
     * @param added The text added.
     * @return The change of the theme.
     */
    static UnaryOperator<ThemeParts> of(String after, String added)
    {
        final String text = new String(Game.createResources().readBytes(KEY, MAX_FILE), StandardCharsets.UTF_8);
        final int place = text.indexOf(after) + after.length();
        if (place < after.length())
        {
            throw new IllegalArgumentException(after);
        }
        final String changed = text.substring(0, place) + added + text.substring(place);
        return parts -> ThemeParts.of(ThemeFile.read(new JsonReader().read(changed, KEY.path())));
    }

    /**
     * Draw the start of 1-1 with a change of its theme in the view of the original.
     * 
     * @param change The change.
     * @param hook The drawing of the objects.
     * @return The stage, to close.
     */
    static PictureRig draw(UnaryOperator<ThemeParts> change, PictureHook hook)
    {
        return new PictureRig("1-1",
                              new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT),
                              PLAIN,
                              Copper.HERO_LINE,
                              change,
                              hook);
    }

    /**
     * No instance.
     */
    private ThemeVariant()
    {
        throw new UnsupportedOperationException();
    }
}
