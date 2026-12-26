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
package com.b3dgs.lionheart.network;

import java.util.ArrayList;
import java.util.List;

/**
 * What the host shows of a camera: the numbers of {@code view.StageCamera} from which each machine places the view of
 * its own size.
 */
public final class ShownView
{
    /** Identifier of the objects. */
    public static final String OBJECT = "lionheart:view";

    /** Numbers of a camera. */
    public static final int NUMBERS = 10;

    /** The camera. */
    public static final ShownKind CAMERA = new ShownKind(OBJECT);
    /** The view, from 0. */
    public static final ShownField VIEW = CAMERA.field(0, ShownHero.PLAYERS - 1);
    /** Starts of the stage in this view, which cut the picture. */
    public static final ShownField STARTS = CAMERA.field(0, Integer.MAX_VALUE);
    /** The numbers, in the order of the camera. */
    public static final List<ShownField> STATE = createState();

    /**
     * Declare the numbers.
     * 
     * @return The fields.
     */
    private static List<ShownField> createState()
    {
        final List<ShownField> state = new ArrayList<>(NUMBERS);
        for (int i = 0; i < NUMBERS; i++)
        {
            state.add(CAMERA.field(-ShownMap.FARTHEST, ShownMap.FARTHEST));
        }
        return List.copyOf(state);
    }

    /**
     * Private constructor.
     */
    private ShownView()
    {
        throw new UnsupportedOperationException();
    }
}
