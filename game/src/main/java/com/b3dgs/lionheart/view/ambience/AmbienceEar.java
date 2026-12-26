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
package com.b3dgs.lionheart.view.ambience;

/**
 * Hears what the ambience of a view does in a step ({@link AmbienceDrawing#tell(AmbienceEar)}). A place is one of the
 * view, from its middle: 0 there, -1 at the left and at the bottom, 1 at the right and at the top.
 */
public interface AmbienceEar
{
    /** Variants of a thunder. */
    int THUNDERS = 3;
    /** Sizes of a splash of the rain. */
    int SPLASHES = 3;

    /**
     * A lightning falls: its flash starts in this step.
     * 
     * @param variant The variant of its thunder, less than {@value #THUNDERS}, never the one of the lightning before.
     * @param x The column of its end in the view.
     * @param y The line of its end in the view.
     */
    void hearThunder(int variant, double x, double y);

    /**
     * A drop ends on a ground or on the water, in the view.
     * 
     * @param size Its size, from 0, the smallest, to 3.
     * @param x The column of its splash in the view.
     * @param y The line of its splash in the view.
     */
    void hearDrop(int size, double x, double y);

    /**
     * A drop of the rain ends in a splash, in the view: one of those of the step.
     * 
     * @param size Its size, less than {@value #SPLASHES}, 0 for the smallest.
     * @param rest The steps that the patter of the rain leaves after it, fewer in a stronger rain.
     * @param x The column of its splash in the view.
     * @param y The line of its splash in the view.
     */
    void hearSplash(int size, int rest, double x, double y);
}
