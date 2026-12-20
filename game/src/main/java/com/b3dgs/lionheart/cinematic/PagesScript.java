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
 * Pictures of a story, each with its text (specs/cinematics.md 6): the pictures stay, the text of the page before
 * goes.
 * 
 * <p>
 * Pictures: the pictures of the pages. Tables: {@code pages} (frame of the picture, x, y, first row of the text,
 * first frame shown, by five), {@code text} (x of the lines, rows from a line to the next, colour of the screen of the
 * text). Texts: the key of the text of each page.
 * </p>
 */
final class PagesScript implements Script
{
    /** Numbers of a page. */
    private static final int PAGE = 5;
    /** Index of the first frame shown in a page. */
    private static final int FROM = 4;
    /** Index of the first row of the text in a page. */
    private static final int TEXT_Y = 3;
    /** Table of the text. */
    private static final String TEXT = "text";

    /** The scene. */
    private final ScriptContext context;
    /** The pages. */
    private final int[] pages;
    /** The page shown, -1 before the first. */
    private int page = -1;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    PagesScript(ScriptContext context)
    {
        super();

        this.context = context;
        pages = context.scene().table("pages");
    }

    @Override
    public void step(int frame)
    {
        while (page + 1 < pages.length / PAGE && frame >= pages[(page + 1) * PAGE + FROM])
        {
            page++;
        }
    }

    /**
     * Get the page shown.
     * 
     * @return The page, from 0, -1 before the first.
     */
    int getPage()
    {
        return page;
    }

    @Override
    public void draw(Shot shot)
    {
        final PictureTable.Picture picture = context.picture(0);
        for (int i = 0; i <= page; i++)
        {
            shot.add(Draw.of(picture, pages[i * PAGE], pages[i * PAGE + 1], pages[i * PAGE + 2]));
        }
        if (page >= 0)
        {
            final int color = context.colors().get(context.scene().value(TEXT, 2));
            shot.add(new Text(context.scene().texts().get(page),
                              false,
                              context.scene().value(TEXT, 0),
                              pages[page * PAGE + TEXT_Y],
                              context.scene().value(TEXT, 1),
                              Palettes.toRgb(color),
                              1.0f));
        }
    }
}
