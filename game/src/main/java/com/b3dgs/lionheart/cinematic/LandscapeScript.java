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
 * The landscape of the first part of the intro: its scroll, the objects before it, the texts and the title drawn in
 * the fifth bit plane, and their script of colours (specs/cinematics.md 4.1).
 * 
 * <p>
 * Pictures: the landscape, the title, then the ten objects in the order they are drawn. Tables: {@code pass} (frame
 * of pass 0, first pass of the scroll), {@code places} (world x of each object), {@code wall} (number of the wall,
 * width of the strip it clears), {@code gate} (x of the gate on the screen where it stops), {@code title} (x, y),
 * {@code text} (x, first row, rows between lines), {@code indents} (of each line of the pages, 3 per page, -1 for an
 * empty line), {@code random} (line of the name, its other text, mask of the random number that chooses it),
 * {@code split} (first line of the colours of the gate), {@code script} (pass, draw word, target, by three; draw word
 * {@value #KEEP} keeps it, target -1 none), {@code fade} (passes between two steps of the script colours, steps after
 * a command). Targets: the palettes of the script.
 * </p>
 * 
 * <p>
 * The landscape has the place and the scroll of the original in every frame. In a wider one, the columns shown before
 * its first are others of its columns, chosen where they join without a seam, by the table {@code before}: the column
 * that takes the place of the first one, the lines of a band, then for each band from the top the columns kept from
 * there before those of the start. The few shown after its last, among the stones of the wall, are its last ones
 * mirrored.
 * </p>
 * 
 * <p>
 * The texts and the shape of the title take the colours 16 to 31 of the landscape under them. They are drawn in one
 * colour: white as bright as the script colours above the landscape, or black as dark as they are below it. The
 * remake draws no pass between two steps.
 * </p>
 * 
 * <p>
 * Effects of the remake: {@code rays}, over the landscape and under the texts and the objects ({@link SceneEffects}).
 * </p>
 */
final class LandscapeScript implements Script
{
    /** Draw word that keeps the one in force: of the converted timeline, no draw word of the original. */
    static final int KEEP = 7;
    /** Draw word of the shape of the title. */
    private static final int SHAPE = -2;
    /** Draw word of the shape and the picture of the title. */
    private static final int SHAPE_AND_TITLE = -3;
    /** Draw word of the picture of the title. */
    private static final int TITLE = -1;
    /** First draw word of a page. */
    private static final int FIRST_PAGE = 2;
    /** Last draw word of a page. */
    private static final int LAST_PAGE = 6;
    /** Lines of a page. */
    private static final int PAGE_LINES = 3;
    /** Numbers of a command of the script. */
    private static final int COMMAND = 3;
    /** Index of the landscape in the pictures. */
    private static final int LANDSCAPE = 0;
    /** Index of the title in the pictures. */
    private static final int TITLE_PICTURE = 1;
    /** Index of the first object in the pictures. */
    private static final int OBJECTS = 2;
    /** Index of the last object, the gate, drawn opaque. */
    private static final int GATE = 11;
    /** Width of the screen (specs/cinematics.md 3). */
    private static final int WIDTH = 320;
    /** Passes of the landscape for one pixel. */
    private static final int LANDSCAPE_PASSES = 2;
    /** Table random. */
    private static final String RANDOM = "random";
    /** Table fade. */
    private static final String FADE = "fade";
    /** Table pass. */
    private static final String PASS = "pass";
    /** Table wall. */
    private static final String WALL = "wall";
    /** Table places. */
    private static final String PLACES = "places";
    /** Table gate. */
    private static final String GATE_END = "gate";
    /** Table title. */
    private static final String TITLE_PLACE = "title";
    /** Table text. */
    private static final String TEXT = "text";
    /** Table indents. */
    private static final String INDENTS = "indents";
    /** Table split. */
    private static final String SPLIT = "split";
    /** Table script. */
    private static final String SCRIPT = "script";
    /** Table before. */
    private static final String BEFORE = "before";
    /** Index of the first band in the table before. */
    private static final int BANDS = 2;
    /** White. */
    private static final int WHITE = 0xFFFFFF;
    /** Black. */
    private static final int BLACK = 0x000000;
    /** Bits of a component. */
    private static final int NIBBLE = 4;

    /** The colours 16 to 31 in black, the target of the fade of a skip. */
    private static final int[] DARK = new int[Shot.UPPER];

    /** The scene. */
    private final ScriptContext context;
    /** The script: pass, draw word, target. */
    private final int[] steps;
    /** The colours 16 to 31 above the split. */
    private final int[] upper;
    /** The target of the script colours. */
    private int[] target;
    /** The pass shown, -1 before the first. */
    private int current = -1;
    /** The next command of the script. */
    private int cursor;
    /** The draw word in force. */
    private int word;
    /** The steps of the script colours left. */
    private int left;
    /** {@code true} when the random number chose the other text of the name. */
    private final boolean other;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    LandscapeScript(ScriptContext context)
    {
        super();

        this.context = context;
        steps = context.scene().table(SCRIPT);
        upper = context.palette(context.scene().targets().get(1)).clone();
        target = upper.clone();
        other = (context.random().nextInt(Integer.MAX_VALUE) & value(RANDOM, 2)) == 0;
    }

    /**
     * Get a number of a table of the scene.
     * 
     * @param table The table.
     * @param index The index.
     * @return The number.
     */
    private int value(String table, int index)
    {
        return context.scene().value(table, index);
    }

    /**
     * Run a pass of the script (specs/cinematics.md 4.1).
     * 
     * @param t The pass, from 0.
     */
    private void run(int t)
    {
        while (cursor < steps.length && steps[cursor] == t)
        {
            if (steps[cursor + 1] != KEEP)
            {
                word = steps[cursor + 1];
            }
            if (steps[cursor + 2] >= 0)
            {
                target = context.palette(context.scene().targets().get(steps[cursor + 2]));
                left = value(FADE, 1);
            }
            cursor += COMMAND;
        }
        if (left > 0 && t % value(FADE, 0) == 0)
        {
            Palettes.step(upper, target, 0, Shot.UPPER);
            left--;
        }
    }

    /**
     * Fade the colours above the split with the screen: the copper list is among the 48 colours of the abort
     * (specs/cinematics.md 4.8), so the sky and the texts drawn from them go to black too.
     */
    @Override
    public void fadeOut()
    {
        Palettes.step(upper, DARK, 0, Shot.UPPER);
    }

    /**
     * Get the scroll of the objects: one pixel a pass from the first pass of the scroll, as the landscape. The original
     * starts them one pass after it (bug B18 of the requirements, fixed), so the last pass keeps the gate where the
     * next scene draws it.
     * 
     * @return The pixels the objects moved left.
     */
    private int getScroll()
    {
        return Math.clamp((long) current - value(PASS, 1) + 1, 0, value(PLACES, GATE - OBJECTS) - value(GATE_END, 0));
    }

    @Override
    public void step(int frame)
    {
        final int t = frame - value(PASS, 0);
        while (current < t)
        {
            current++;
            run(current);
        }
    }

    @Override
    public void draw(Shot shot)
    {
        final int margin = context.margin();
        shot.setMargin(margin);
        shot.setUpper(upper, value(SPLIT, 0));
        final int scroll = getScroll();
        final int landscape = current >= value(PASS, 1) ? (current - value(PASS, 1) + LANDSCAPE_PASSES) / 2 : 0;
        final Picture picture = context.picture(LANDSCAPE);
        final int wall = OBJECTS + value(WALL, 0) - 1;
        final int wallRight = value(PLACES, wall - OBJECTS) - scroll + context.picture(wall).width();
        int right = WIDTH + margin;
        if (wallRight <= right + value(WALL, 1))
        {
            right = wallRight - value(WALL, 1) / 2;
        }
        if (right > -margin)
        {
            drawLandscape(shot, picture, landscape, right);
            SceneEffects.addRays(shot, context, landscape);
        }
        drawPlane5(shot);
        for (int i = OBJECTS; i <= GATE; i++)
        {
            final Picture object = context.picture(i);
            final int x = value(PLACES, i - OBJECTS) - scroll;
            if (x < WIDTH + margin && x + object.width() > -margin)
            {
                shot.add(Draw.of(object, 0, x, picture.height() - object.height()).plane5());
            }
        }
    }

    /**
     * Draw the landscape: its columns at the place of the original in every frame, and in a wider one the columns that
     * go on before its first and after its last.
     * 
     * @param shot The shot.
     * @param picture The landscape.
     * @param column The column at the left of the screen of the original.
     * @param right The right of what is drawn, on the screen.
     */
    private void drawLandscape(Shot shot, Picture picture, int column, int right)
    {
        final int edge = -shot.getMargin();
        final int start = Math.max(edge, -column);
        final int end = Math.min(right, picture.width() - column);
        shot.add(Draw.of(picture, 0, start, 0).source(column + start, 0, end - start, picture.height()));
        if (start > edge)
        {
            drawBefore(shot, picture, edge, start);
        }
        if (right > end)
        {
            final int width = right - end;
            shot.add(Draw.of(picture, 0, end, 0)
                         .source(picture.width() - width, 0, width, picture.height())
                         .mirrored());
        }
    }

    /**
     * Draw the columns that go on before the first column of the landscape. They end further in the landscape on some
     * bands of lines, along what hides the join.
     * 
     * @param shot The shot.
     * @param picture The landscape.
     * @param left The left of the frame, on the screen.
     * @param start The first column of the landscape, on the screen.
     */
    private void drawBefore(Shot shot, Picture picture, int left, int start)
    {
        final int[] before = context.scene().table(BEFORE);
        final int lines = before[1];
        int first = BANDS;
        for (int i = BANDS; i < before.length; i++)
        {
            if (i == before.length - 1 || before[i + 1] != before[i])
            {
                final int top = (first - BANDS) * lines;
                final int width = start - left + before[i];
                shot.add(Draw.of(picture, 0, left, top)
                             .source(before[0] + left - start, top, width, (i + 1 - first) * lines));
                first = i + 1;
            }
        }
    }

    /**
     * Draw the texts or the title of the draw word in force.
     * 
     * @param shot The shot.
     */
    private void drawPlane5(Shot shot)
    {
        final Picture title = context.picture(TITLE_PICTURE);
        final int x = value(TITLE_PLACE, 0);
        final int y = value(TITLE_PLACE, 1);
        if (word >= FIRST_PAGE && word <= LAST_PAGE)
        {
            drawPage(shot, word - FIRST_PAGE);
        }
        else if (word == SHAPE || word == SHAPE_AND_TITLE)
        {
            final int color = getShapeColor();
            if (color != 0)
            {
                shot.add(Draw.of(title, 0, x, y).shape(color & WHITE, getOpacity(color)));
            }
        }
        if (word == SHAPE_AND_TITLE || word == TITLE)
        {
            shot.add(Draw.of(title, 0, x, y).plane5());
        }
    }

    /**
     * Draw the lines of a page.
     * 
     * @param shot The shot.
     * @param page The page, from 0.
     */
    private void drawPage(Shot shot, int page)
    {
        final int color = getShapeColor();
        if (color == 0)
        {
            return;
        }
        for (int i = 0; i < PAGE_LINES; i++)
        {
            final int line = page * PAGE_LINES + i;
            final int indent = value(INDENTS, line);
            if (indent >= 0)
            {
                final int key = line == value(RANDOM, 0) && other ? value(RANDOM, 1) : line;
                shot.add(new Text(context.scene().texts().get(key),
                                  true,
                                  value(TEXT, 0) + indent,
                                  value(TEXT, 1) + i * value(TEXT, 2),
                                  value(TEXT, 2),
                                  color & WHITE,
                                  getOpacity(color)));
            }
        }
    }

    /**
     * Get the colour of the texts and the shape: white as bright as the script colours above the landscape, or black
     * as dark as they are below it.
     * 
     * @return The opacity, from 1 to 15, in bits 24 to 27, and the colour, 0xRRGGBB; 0 for none.
     */
    private int getShapeColor()
    {
        int brighter = 0;
        int darker = 0;
        for (int i = 0; i < Shot.UPPER; i++)
        {
            final int ground = context.colors().get(i);
            for (int shift = 0; shift <= NIBBLE * 2; shift += NIBBLE)
            {
                final int difference = (upper[i] >> shift & Palettes.MAX) - (ground >> shift & Palettes.MAX);
                brighter = Math.max(brighter, difference);
                darker = Math.max(darker, -difference);
            }
        }
        final int color;
        if (brighter > 0)
        {
            color = brighter << Integer.SIZE - Byte.SIZE | WHITE;
        }
        else if (darker > 0)
        {
            color = darker << Integer.SIZE - Byte.SIZE | BLACK;
        }
        else
        {
            color = 0;
        }
        return color;
    }

    /**
     * Get the opacity of a colour of {@link #getShapeColor()}.
     * 
     * @param color The colour.
     * @return The opacity, from 0 to 1.
     */
    private static float getOpacity(int color)
    {
        return (float) ((color >>> Integer.SIZE - Byte.SIZE) / (double) Palettes.MAX);
    }

    /**
     * Get the draw word in force.
     * 
     * @return The word.
     */
    int getWord()
    {
        return word;
    }

    /**
     * Tell if the random number chose the other text of the name.
     * 
     * @return {@code true} for the other text.
     */
    boolean isOther()
    {
        return other;
    }
}
