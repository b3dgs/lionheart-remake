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
package com.b3dgs.lionheart.cinematic;

/**
 * Pictures that appear at their frame and stay, each over those before: the equipment and the roar of the intro
 * (specs/cinematics.md 4.6, 4.7), a scene of colours only when it has none.
 * 
 * <p>
 * Pictures: those of the layers. Tables: {@code layers} (picture, frame of the picture, x, y, first frame shown, by
 * five, in the order drawn), absent for none.
 * </p>
 */
final class StillScript implements Script
{
    /** Numbers of a layer. */
    private static final int LAYER = 5;
    /** Index of the y in a layer. */
    private static final int Y = 3;
    /** Table of the layers. */
    private static final String LAYERS = "layers";
    /** Index of the first frame shown in a layer. */
    private static final int FROM = 4;

    /** The scene. */
    private final ScriptContext context;
    /** The layers. */
    private final int[] layerTable;
    /** The frame shown. */
    private int shown;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    StillScript(ScriptContext context)
    {
        super();

        this.context = context;
        layerTable = context.scene().tables().containsKey(LAYERS) ? context.scene().table(LAYERS) : new int[0];
    }

    @Override
    public void step(int frame)
    {
        shown = frame;
    }

    @Override
    public void draw(Shot shot)
    {
        for (int i = 0; i < layerTable.length; i += LAYER)
        {
            if (shown >= layerTable[i + FROM])
            {
                shot.setMargin(0);
                shot.add(Draw.of(context.picture(layerTable[i]),
                                 layerTable[i + 1],
                                 layerTable[i + 2],
                                 layerTable[i + Y]));
            }
        }
    }
}
