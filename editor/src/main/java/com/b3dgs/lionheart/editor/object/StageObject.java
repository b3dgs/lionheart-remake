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
package com.b3dgs.lionheart.editor.object;

import java.util.Locale;

import com.b3dgs.lionheart.editor.ActorFrame;

/**
 * An object a stage can place: an entry of the actors of its stage file.
 * 
 * @param enemy Its index in the stage.
 * @param kind Its type.
 * @param name Its name, with a number when the stage has several of its type.
 * @param frame The frame drawn in the level, {@code null} for none.
 * @param picture Its picture, {@code null} for none.
 * @param width The width of its area, tiles.
 * @param height The height of its area, tiles.
 */
record StageObject(int enemy, ObjectKind kind, String name, ActorFrame frame, SheetPictures.Picture picture,
                   double width, double height)
{
    /**
     * Tell whether a search finds the object.
     * 
     * @param words The words in lower case: each one must be found.
     * @return {@code true} if its name, its group, its type or what it does holds them all.
     */
    boolean matches(String[] words)
    {
        final ObjectKind.Text about = kind.text();
        final String text = String.join(" ", name, about.group().getLabel(), String.valueOf(kind.type()), about.about())
                                  .toLowerCase(Locale.ROOT);
        boolean all = true;
        for (final String word : words)
        {
            all = all && text.contains(word);
        }
        return all;
    }
}
