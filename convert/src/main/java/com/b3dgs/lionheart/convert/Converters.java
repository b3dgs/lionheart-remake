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
package com.b3dgs.lionheart.convert;

import java.util.List;

import com.b3dgs.lionheart.convert.arena.ArenaConverter;
import com.b3dgs.lionheart.convert.beginner.BeginnerConverter;
import com.b3dgs.lionheart.convert.cave.CaveConverter;
import com.b3dgs.lionheart.convert.cinematic.CinematicConverter;
import com.b3dgs.lionheart.convert.desert.DesertConverter;
import com.b3dgs.lionheart.convert.level.LevelConverter;
import com.b3dgs.lionheart.convert.menu.MenuConverter;
import com.b3dgs.lionheart.convert.picture.PictureConverter;
import com.b3dgs.lionheart.convert.sound.SoundConverter;
import com.b3dgs.lionheart.convert.text.TextConverter;
import com.b3dgs.lionheart.convert.theme.ThemeConverter;
import com.b3dgs.lionheart.convert.underworld.UnderworldConverter;

/**
 * Every converter of the command line, one per package, in the order of {@link
 * com.b3dgs.lionheart.gallery.Contents#CONVERTERS}. It is written once, with every package: each converter is filled in
 * its own package, never in this file.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class Converters
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /**
     * Create the converters.
     * 
     * @return The converters, in the order of the gallery.
     */
    public static List<Converter> create()
    {
        return List.of(new LevelConverter(),
                       new PictureConverter(),
                       new ThemeConverter(),
                       new SoundConverter(),
                       new TextConverter(),
                       new MenuConverter(),
                       new CinematicConverter(),
                       new CaveConverter(),
                       new UnderworldConverter(),
                       new DesertConverter(),
                       new BeginnerConverter(),
                       new ArenaConverter());
    }

    /**
     * Private constructor.
     */
    private Converters()
    {
        throw new UnsupportedOperationException();
    }
}
