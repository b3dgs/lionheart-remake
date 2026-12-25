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
package com.b3dgs.lionheart.debug;

import java.nio.charset.StandardCharsets;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.MemoryFiles;

/**
 * The font of the debug view: the font of the panel, which has no small letter, with each small letter shown as its
 * capital, for the texts of the statistics of the engine. Made in memory from the file of the panel: no file more.
 */
final class DebugFont
{
    /** Font of the panel. */
    static final ResourceKey PANEL = new ResourceKey("panel/fonts/font-panel.fnt");
    /** Font of the debug view, in memory only, beside the picture of the one of the panel. */
    static final ResourceKey FONT = new ResourceKey("panel/fonts/font-debug.fnt");
    /** Start of the line of a character in the file, followed by its code. */
    private static final String LINE = "char id=";

    /**
     * Load the font.
     * 
     * @param resources The resources of the game.
     * @param group The sheets that hold its picture.
     * @return The font.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the font of the panel cannot be read.
     */
    static BitmapFont load(Resources resources, SheetGroup group)
    {
        final String panel = new String(resources.readBytes(PANEL, DataFiles.MAX_BYTES), StandardCharsets.UTF_8);
        final MemoryFiles files = new MemoryFiles(resources);
        files.keep(FONT, addSmallLetters(panel).getBytes(StandardCharsets.UTF_8));
        return new FontLoader(new Resources(files)).load(group, FONT);
    }

    /**
     * Add to a font file each small letter as its capital.
     * 
     * @param file The file, a line by character.
     * @return The file with the small letters.
     */
    static String addSmallLetters(String file)
    {
        final StringBuilder text = new StringBuilder(file);
        if (!file.endsWith("\n"))
        {
            text.append('\n');
        }
        for (char capital = 'A'; capital <= 'Z'; capital++)
        {
            final String start = LINE + (int) capital + ' ';
            final int from = file.indexOf(start);
            if (from >= 0)
            {
                final int end = file.indexOf('\n', from);
                text.append(LINE)
                    .append((int) Character.toLowerCase(capital))
                    .append(' ')
                    .append(file, from + start.length(), end < 0 ? file.length() : end)
                    .append('\n');
            }
        }
        return text.toString();
    }

    /**
     * Private constructor.
     * 
     * @throws UnsupportedOperationException Always.
     */
    private DebugFont()
    {
        throw new UnsupportedOperationException();
    }
}
