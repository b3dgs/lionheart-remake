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
 * A scene of still pictures and texts, each shown from a frame to another (extro part 3, {@code x_3_ext},
 * specs/cinematics.md 11.1 to 11.3): the hall, the glow of the amulet, the pictures of the story, Ilene, the sparkles,
 * the magic and the eyes. The pictures are drawn in the order of the table, the texts after them, in the small font and
 * the colour 1 of the screen, as the program does.
 * 
 * <p>
 * Tables: {@code layers} (picture, its frame, x, y, first frame, frame after the last or -1 for the end of the scene),
 * {@code texts} (text, x, y, first frame, frame after the last or -1), {@code text} (rows from a line to the next,
 * colour).
 * </p>
 */
final class TempleScript implements Script
{
    /** Values of a layer. */
    private static final int LAYER = 6;
    /** Values of a text. */
    private static final int TEXT = 5;
    /** Index of the first frame of a layer. */
    private static final int LAYER_FROM = 4;
    /** Index of the first frame of a text. */
    private static final int TEXT_FROM = 3;
    /** Index of the row of a layer. */
    private static final int Y = 3;
    /** The end of the scene. */
    private static final int FOREVER = -1;
    /** Table of the texts. */
    private static final String TEXTS = "texts";
    /** Table of the layout of the texts. */
    private static final String TEXT_TABLE = "text";

    /** The context. */
    private final ScriptContext context;
    /** The layers. */
    private final int[] layers;
    /** The texts. */
    private final int[] textTable;
    /** The frame shown. */
    private int shown;

    /**
     * Create the script.
     * 
     * @param context The context.
     */
    TempleScript(ScriptContext context)
    {
        super();

        this.context = context;
        layers = context.scene().table("layers");
        textTable = context.scene().tables().containsKey(TEXTS) ? context.scene().table(TEXTS) : new int[0];
    }

    /**
     * Tell if a frame is in a span.
     * 
     * @param frame The frame.
     * @param from The first frame.
     * @param to The frame after the last, {@value #FOREVER} for the end of the scene.
     * @return {@code true} if shown.
     */
    private static boolean isShown(int frame, int from, int to)
    {
        return frame >= from && (to == FOREVER || frame < to);
    }

    @Override
    public void step(int frame)
    {
        shown = frame;
    }

    @Override
    public void draw(Shot shot)
    {
        for (int i = 0; i < layers.length; i += LAYER)
        {
            if (isShown(shown, layers[i + LAYER_FROM], layers[i + LAYER_FROM + 1]))
            {
                shot.add(Draw.of(context.picture(layers[i]), layers[i + 1], layers[i + 2], layers[i + Y]));
            }
        }
        final int color = Palettes.toRgb(context.colors().get(context.scene().value(TEXT_TABLE, 1)));
        for (int i = 0; i < textTable.length; i += TEXT)
        {
            if (isShown(shown, textTable[i + TEXT_FROM], textTable[i + TEXT_FROM + 1]))
            {
                shot.add(new Text(context.scene().texts().get(textTable[i]),
                                  false,
                                  textTable[i + 1],
                                  textTable[i + 2],
                                  context.scene().value(TEXT_TABLE, 0),
                                  color,
                                  1.0F));
            }
        }
    }
}
