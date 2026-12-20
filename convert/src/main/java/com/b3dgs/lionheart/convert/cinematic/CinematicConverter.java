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
package com.b3dgs.lionheart.convert.cinematic;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;

/**
 * The converter {@value #NAME}: the pictures of the intro ({@link CinematicPictures#INTRO}, folder
 * {@code cinematics/intro/}), those of the extro ({@link #EXTRO}, folder {@code cinematics/extro/}) and its credits
 * ({@link CreditsText}).
 */
public final class CinematicConverter implements Converter
{
    /** Name of the converter. */
    public static final String NAME = "cinematic";
    /** The darkened hall with the amulet: the hall, its glow over it, darkened ({@link PictureEffects}). */
    private static final String HALL_DARK = "hall-dark x_3_ext hall +over=glow_00:112:160 +dark";
    /**
     * Pictures of the extro (specs/cinematics.md 9 to 11, original/programs/pictures.tsv). The dragon of part 1 has a
     * picture per size; {@code plain} keeps the colours of each line (section 10); {@code hall-dark} is the hall with
     * the amulet, darkened (11.3).
     */
    public static final CinematicPictures.Folder EXTRO = CinematicPictures.Folder.of("extro",
                                                                                     "sky x_1_ext background",
                                                                                     "fortress x_1_ext fortress_*2",
                                                                                     "flight-0 x_1_ext flight_00",
                                                                                     "flight-1 x_1_ext flight_01",
                                                                                     "flight-2 x_1_ext flight_02",
                                                                                     "flight-3 x_1_ext flight_03",
                                                                                     "flight-4 x_1_ext flight_04",
                                                                                     "flight-5 x_1_ext flight_05",
                                                                                     "flight-6 x_1_ext flight_06",
                                                                                     "flight-7 x_1_ext flight_07",
                                                                                     "flight-8 x_1_ext flight_08",
                                                                                     "flight-9 x_1_ext flight_09",
                                                                                     "flight-10 x_1_ext flight_10",
                                                                                     "flight-11 x_1_ext flight_11",
                                                                                     "smoke x_1_ext smoke_*10",
                                                                                     "explosion x_1_ext explosion_*12",
                                                                                     "plain x_2_ext landscape +lines",
                                                                                     "dragon x_2_ext dragon_*13",
                                                                                     "hero x_2_ext hero_*4",
                                                                                     "story x_3_ext story_*5",
                                                                                     "hall x_3_ext hall",
                                                                                     HALL_DARK,
                                                                                     "glow x_3_ext glow_*4",
                                                                                     "ilene x_3_ext ilene",
                                                                                     "sparkle x_3_ext sparkle_*10",
                                                                                     "magic x_3_ext magic_*40",
                                                                                     "eyes x_3_ext eyes_*8",
                                                                                     "reunion x_3_ext reunion");

    /**
     * Create the converter.
     */
    public CinematicConverter()
    {
        super();
    }

    @Override
    public String getName()
    {
        return NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        CinematicPictures.convert(original, output, CinematicPictures.INTRO);
        CinematicPictures.convert(original,
                                  output,
                                  EXTRO,
                                  Map.of(CreditsText.FILE, CreditsText.convert(original)));
    }
}
