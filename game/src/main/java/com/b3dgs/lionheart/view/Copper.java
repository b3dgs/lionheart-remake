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
package com.b3dgs.lionheart.view;

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeBand;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeGround;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeList;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemePlace;
import com.b3dgs.lionheart.theme.ThemePulse;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * The content of each line of the picture of a stage, by the rules of the copper list of the original
 * (docs/reference/formats/copper.md): the colour of the sky, the colours of the tiles, the colours of the second
 * playfield, the lines of the layers. A register keeps its colour until an entry changes it, so the colours of a
 * line are those of the registers when the line starts (copper.md, "Colours": "A portable way").
 * 
 * <p>
 * Lines: {@code L} is a line of the view, {@code L'} the line of the picture of the original it stands for
 * ({@code L' = L - shiftY}, 0 to 207 in the original); the map line shown on {@code L} is {@code top + L}. Above and
 * below the 208 lines of the original the same rules go on (requirement V1, "What 240 lines ask for"): the sky and the
 * lists repeat their last colour, the clouds leave a clear sky, the ground goes on.
 * </p>
 * 
 * <p>
 * The lines that lose their colours (copper.md, "Lines that lose their colours"): on a line where the original
 * raises an interrupt, the entries of {@code .FOR} and {@code .BCK} of that line are not applied. A layer raises it
 * {@value #LAYER_REQUEST} lines before its first line, the ground and each band of clouds {@value #BAND_REQUEST} line
 * before, and the hero on his line, 51 by default, moved to {@code k + 2} by the highest request {@code k} of the lines
 * 50 to 55, kept on 51 by a request on the line 56.
 * </p>
 * 
 * <p>
 * An actor can write the colours of the map for a picture ({@link #setWritten(int[])}): the flash of the lantern of the
 * metal dragon (docs/reference/specs/objects-castle-flight.md, "101 Laterne", point 5).
 * </p>
 * 
 * <p>
 * A theme can have a register whose colour changes with the steps of the play ({@link ThemePulse},
 * {@link #setSteps(long)}): the tiles and the objects take its colour of the step over the water, unless their list
 * writes the register. Under the water the colours are those of the stage changed by the fade, without it
 * (camera-display.md, "Red pulse of 7_2").
 * </p>
 */
public final class Copper
{
    /** Lines of the picture of the original (camera-display.md, "Size of the picture"). */
    public static final int ORIGINAL_LINES = 208;
    /** Entry of the sky at the line 0 with two playfields, plus the horizon (copper.md, "Colours"). */
    public static final int SKY_LINE = 160;
    /** Line of the list of the background at the line 0, plus the horizon (copper.md, "Colours", from its entry 16). */
    public static final int BACKGROUND_LINE = 176;
    /** First line of the hero, and of his request, by default (copper.md, "Lines that lose their colours"). */
    public static final int HERO_LINE = 51;
    /** Lines before its first line where a layer raises its request (copper.md, "Lines that lose their colours"). */
    public static final int LAYER_REQUEST = 2;
    /**
     * Lines before its first line where the ground or a band of clouds raises its request (copper.md, "Lines that lose
     * their colours").
     */
    public static final int BAND_REQUEST = 1;
    /**
     * First of the lines whose request moves the one of the hero, from his line (copper.md, "Lines that lose their
     * colours").
     */
    public static final int HERO_FIRST = -1;
    /**
     * Last of the lines whose request moves the one of the hero, from his line (copper.md, "Lines that lose their
     * colours").
     */
    public static final int HERO_LAST = 4;
    /**
     * Line whose request keeps the one of the hero on his line, from his line (copper.md, "Lines that lose their
     * colours").
     */
    public static final int HERO_KEEP = 5;
    /** Lines from the request that moves the hero to his new line (copper.md, "Lines that lose their colours"). */
    public static final int HERO_MOVE = 2;
    /** Lines from the horizon to the treetops of the ride, {@code u} (copper.md, "Parallax of the ride"). */
    public static final int RIDE_U = 64;
    /** Lines from {@code h} to the ground of the ride (copper.md, "Parallax of the ride"). */
    public static final int RIDE_GROUND = 64;
    /** Numerator of the place of the foreground of the ride (copper.md, "Parallax of the ride"). */
    public static final int RIDE_NUMERATOR = 120;
    /** Denominator of the place of the foreground of the ride (copper.md, "Parallax of the ride"). */
    public static final int RIDE_DENOMINATOR = 100;
    /** Lines subtracted from the place of the foreground of the ride (copper.md, "Parallax of the ride"). */
    public static final int RIDE_FOREGROUND = 45;
    /** First colour register of the second playfield (copper.md, "Second playfield: colours and planes"). */
    public static final int BACKGROUND_FIRST = 9;
    /**
     * Number of colour registers of the second playfield, from {@value #BACKGROUND_FIRST} (copper.md, "Second
     * playfield: colours and planes").
     */
    public static final int BACKGROUND_COLORS = 7;
    /** Number of colour registers of the tiles, from 1. */
    public static final int FOREGROUND_COLORS = ThemeColor.REGISTER_COUNT - 1;
    /** Registers of the second playfield that take the colour of the lava under its surface (copper.md, "Water"). */
    private static final int COVERED = 3;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

    /** The theme. */
    private final ThemeParts parts;
    /** The layers, from the farthest, empty for none. */
    private final List<ThemeLayer> layers;
    /** Size of the map. */
    private final MapSize map;
    /** Width of the view. */
    private final int width;
    /** Height of the view. */
    private final int height;
    /** Line of the hero before the requests near it. */
    private int heroStart;
    /** Columns of the map left of the picture of the original. */
    private final int margin;
    /** Colour of the sky by line of the view, {@code 0xRRGGBB}. */
    private final int[] sky;
    /** Colours of the registers 1 to 63 by line of the view. */
    private final int[] foreground;
    /** Colours of the registers 9 to 15 by line of the view. */
    private final int[] background;
    /** The lines of the original whose entries are lost. */
    private final boolean[] lost = new boolean[ORIGINAL_LINES];
    /** First line of each layer, in lines of the original. */
    private final int[] first;
    /** Line after the last line of each layer, in lines of the original. */
    private final int[] end;
    /** The registers while the lines are computed. */
    private final CopperRegisters registers = new CopperRegisters();
    /** Left of the view, in pixels of the map. */
    private int left;
    /** Top of the view, in pixels of the map. */
    private int top;
    /** Columns of the view left of the picture of the original. */
    private int shiftX;
    /** Lines of the view above the picture of the original. */
    private int shiftY;
    /** Horizontal camera of the original. */
    private int cameraX;
    /** Vertical camera of the original. */
    private int cameraY;
    /** Horizontal camera of the layers: the camera, or the counter of the ride. */
    private int layersX;
    /** Line of the horizon, {@code bergePos}, 0 without horizon. */
    private int horizon;
    /** First line of the view under the water, the height of the view without water. */
    private int water;
    /** Line of the hero, in lines of the original. */
    private int heroLine;
    /** Colours an actor writes to the registers from 0, 12-bit words, empty for those of the stage. */
    private int[] written = new int[0];
    /** The colours of the registers of the tiles at the step shown: those of the stage and the pulse. */
    private final int[] palette;
    /** The steps of the play, of which the pulse takes its colour. */
    private long steps;

    /**
     * Create the lines of a view of a stage.
     * 
     * @param parts The theme of the stage.
     * @param mapWidth The width of the map, in pixels.
     * @param mapHeight The height of the map, in pixels.
     * @param width The width of the view.
     * @param height The height of the view.
     * @param heroLine The first line of the hero, {@value #HERO_LINE} by default (17 in worlds 2 and 6, copper.md).
     */
    public Copper(ThemeParts parts, int mapWidth, int mapHeight, int width, int height, int heroLine)
    {
        super();

        this.parts = parts;
        layers = parts.layers() == null ? List.of() : parts.layers().list();
        map = new MapSize(mapWidth, mapHeight);
        this.width = width;
        this.height = height;
        heroStart = heroLine;
        margin = parts.hasTwoPlayfields() ? StageCamera.MARGIN_TWO : StageCamera.MARGIN_ONE;
        sky = new int[height];
        foreground = new int[height * FOREGROUND_COLORS];
        background = new int[height * BACKGROUND_COLORS];
        palette = parts.palette().clone();
        first = new int[layers.size() + 1];
        end = new int[layers.size() + 1];
    }

    /**
     * Compute the lines of a picture.
     * 
     * @param viewLeft The left of the view, in pixels of the map.
     * @param viewTop The top of the view, in pixels of the map.
     * @param viewShiftX The columns of the view left of the picture of the original.
     * @param viewShiftY The lines of the view above the picture of the original.
     * @param shown The colour of the sky shown.
     * @param counters The counters of the layers.
     * @param level The level of the water, {@code null} if none.
     */
    public void compute(int viewLeft,
                        int viewTop,
                        int viewShiftX,
                        int viewShiftY,
                        SkyColor shown,
                        LayerCounters counters,
                        WaterLevel level)
    {
        place(viewLeft, viewTop, viewShiftX, viewShiftY, counters);
        water = level == null || level.getLine() == WaterLevel.NONE
                ? height
                : Math.clamp((long) level.getFirstDrawnLine() - top, 0, height);
        computeLines(shown);
    }

    /**
     * Compute the lines of another theme behind the same picture: the view, the water and the hero are those of the
     * lines shown, at another place of the map for the theme of a stage left (docs/remake/passage.md, "Slide of the
     * colours").
     * 
     * @param drawn The lines shown, computed before.
     * @param columns The columns of the map of these lines right of the map shown.
     * @param lines The lines of the map of these lines below the top of the map shown.
     * @param shown The colour of the sky shown.
     * @param counters The counters of the layers.
     */
    void follow(Copper drawn, int columns, int lines, SkyColor shown, LayerCounters counters)
    {
        heroStart = drawn.heroStart;
        written = drawn.written;
        steps = drawn.steps;
        place(drawn.left + columns, drawn.top + lines, drawn.shiftX, drawn.shiftY, counters);
        water = parts.water() == null ? height : drawn.water;
        computeLines(shown);
    }

    /**
     * Place the view on the map, and the cameras of the original in it.
     * 
     * @param viewLeft The left of the view, in pixels of the map.
     * @param viewTop The top of the view, in pixels of the map.
     * @param viewShiftX The columns of the view left of the picture of the original.
     * @param viewShiftY The lines of the view above the picture of the original.
     * @param counters The counters of the layers.
     */
    private void place(int viewLeft, int viewTop, int viewShiftX, int viewShiftY, LayerCounters counters)
    {
        left = viewLeft;
        top = viewTop;
        shiftX = viewShiftX;
        shiftY = viewShiftY;
        cameraX = left - margin + shiftX;
        cameraY = top - StageCamera.TOP + shiftY;
        layersX = counters.isRide() ? counters.getRide() : cameraX;
        horizon = parts.layers() != null && parts.layers().horizon() != null
                  ? parts.layers().horizon().line(map.height(), cameraY)
                  : 0;
    }

    /**
     * Compute the lines of the view placed.
     * 
     * @param shown The colour of the sky shown.
     */
    private void computeLines(SkyColor shown)
    {
        spans();
        requests();
        computeSky(shown);
        computeForeground();
        computeBackground();
        applyWritten();
    }

    /**
     * Compute the first and last lines of each layer, and of the ground after them.
     */
    private void spans()
    {
        final int bottom = height - shiftY;
        for (int i = 0; i < layers.size(); i++)
        {
            final ThemeLayer layer = layers.get(i);
            final ThemePlace place = layer.place();
            final int rise = layer.rise().lines(map.height() - StageCamera.BOTTOM - cameraY);
            first[i] = anchor(place.anchor()) + place.offset() + getFirstRise(place, rise);
            if (!layer.bands().isEmpty())
            {
                end[i] = first[i];
                for (final ThemeBand band : layer.bands())
                {
                    first[i] -= band.lines();
                }
            }
            else if (place.end() != null)
            {
                end[i] = anchor(place.end()) + rise;
            }
            else if (place.lines() > 0)
            {
                end[i] = first[i] + place.lines();
            }
            else
            {
                end[i] = bottom;
            }
        }
        endAtNext();
        final ThemeGround ground = parts.ground();
        if (ground != null)
        {
            final int index = layers.size();
            first[index] = anchor(ground.place().anchor()) + ground.place().offset();
            end[index] = first[index] + ground.place().lines();
        }
    }

    /**
     * Get the lines that the speed of a layer on y ({@link com.b3dgs.lionheart.theme.ThemeRise}) moves its first
     * line: a layer from the top of the view to an anchor keeps its top there, only its end moves, so that no gap
     * opens over it.
     * 
     * @param place The place of the layer.
     * @param rise The lines that its speed moves it.
     * @return The lines that its first line moves.
     */
    private static int getFirstRise(ThemePlace place, int rise)
    {
        return place.end() != null && ThemePlace.TOP.equals(place.anchor()) ? 0 : rise;
    }

    /**
     * End each layer that goes down to the bottom where the next layer of its playfield starts below its first line
     * (copper.md, "Parallax of the ride": "Each layer of a playfield ends where the next one of the same playfield
     * starts"): the wood of the ride stops at the foreground, which writes its own colours there.
     */
    private void endAtNext()
    {
        final int bottom = height - shiftY;
        for (int i = 0; i < layers.size(); i++)
        {
            final ThemeLayer layer = layers.get(i);
            if (end[i] == bottom && layer.playfield() != 0 && layer.bands().isEmpty())
            {
                endAtNext(i, layer.playfield());
            }
        }
    }

    /**
     * End a layer where the next layer of its playfield starts below its first line.
     * 
     * @param i The index of the layer.
     * @param playfield The playfield of the layer.
     */
    private void endAtNext(int i, int playfield)
    {
        for (int j = i + 1; j < layers.size(); j++)
        {
            if (layers.get(j).playfield() == playfield && first[j] > first[i])
            {
                end[i] = Math.min(end[i], first[j]);
                break;
            }
        }
    }

    /**
     * Compute the lines that lose their colours: the requests of the layers and of the hero.
     */
    private void requests()
    {
        Arrays.fill(lost, false);
        for (int i = 0; i < layers.size(); i++)
        {
            final ThemeLayer layer = layers.get(i);
            if (layer.playfield() == 0)
            {
                continue;
            }
            if (layer.bands().isEmpty())
            {
                request(first[i] - LAYER_REQUEST, first[i] > 0);
            }
            else
            {
                int bottom = end[i];
                for (final ThemeBand band : layer.bands())
                {
                    final int bandTop = bottom - band.lines();
                    request(bandTop - BAND_REQUEST, bandTop >= 0);
                    bottom = bandTop;
                }
            }
        }
        if (parts.ground() != null)
        {
            final int index = layers.size();
            request(first[index] - BAND_REQUEST, first[index] > 0);
        }
        requestHero();
    }

    /**
     * Place the hero on his line, moved by the requests of the lines near it, and mark his request.
     */
    private void requestHero()
    {
        heroLine = heroStart;
        if (!isLost(heroStart + HERO_KEEP))
        {
            for (int line = heroStart + HERO_FIRST; line <= heroStart + HERO_LAST; line++)
            {
                if (isLost(line))
                {
                    heroLine = line + HERO_MOVE;
                }
            }
        }
        request(heroLine, true);
    }

    /**
     * Mark a request.
     * 
     * @param line The line of the original.
     * @param raised {@code true} if the request is raised.
     */
    private void request(int line, boolean raised)
    {
        if (raised && line >= 0 && line < ORIGINAL_LINES)
        {
            lost[line] = true;
        }
    }

    /**
     * Tell if the entries of a line of the original are lost.
     * 
     * @param line The line of the original.
     * @return {@code true} if a request is on the line.
     */
    public boolean isLost(int line)
    {
        return line >= 0 && line < ORIGINAL_LINES && lost[line];
    }

    /**
     * Get the line of an anchor. The anchor {@link ThemePlace#TOP} is the first line of the view: the line 0 of the
     * original in its view, {@code -shiftY} in a taller one, so that a layer from the top fills the lines above the
     * picture of the original too.
     * 
     * @param anchor The anchor ({@link ThemePlace}).
     * @return The line of the original.
     */
    private int anchor(String anchor)
    {
        final int h = map.height() - cameraY;
        return switch (anchor)
        {
            case ThemePlace.TOP -> -shiftY;
            case ThemePlace.HORIZON -> horizon;
            case ThemePlace.RIDE_U -> horizon + RIDE_U;
            case ThemePlace.RIDE_H -> h;
            case ThemePlace.RIDE_FOREGROUND -> (h - RIDE_GROUND) * RIDE_NUMERATOR / RIDE_DENOMINATOR - RIDE_FOREGROUND;
            default -> 0;
        };
    }

    /**
     * Compute the colour of the sky of each line; in a view taller than the original, a list that ends on black repeats
     * the colour before it instead ({@link ThemeSky#colorWithoutEnd(int, SkyColor)}, owner).
     * 
     * @param shown The colour shown.
     */
    private void computeSky(SkyColor shown)
    {
        final boolean anchored = parts.layers() != null && parts.layers().horizon() != null;
        final int start = anchored ? SKY_LINE - horizon : Math.floorDiv(cameraY, parts.sky().divisor());
        final boolean taller = height > ORIGINAL_LINES;
        for (int line = 0; line < height; line++)
        {
            final int entry = start + line - shiftY;
            sky[line] = taller ? parts.sky().colorWithoutEnd(entry, shown) : parts.sky().color(entry, shown);
        }
        if (water < height)
        {
            Arrays.fill(sky, water, height, parts.water().color());
        }
    }

    /**
     * Compute the colours of the tiles of each line: the pulse, then the list of the tiles by line of the map.
     */
    private void computeForeground()
    {
        final ThemePulse pulse = parts.pulse();
        if (pulse != null)
        {
            palette[pulse.register()] = pulse.getColor(steps);
        }
        final ThemeList list = parts.foreground();
        registers.start(palette, list, top);
        int change = list.first(top);
        for (int line = 0; line < height; line++)
        {
            final int mapLine = top + line;
            change = registers.applyLine(list, change, mapLine, isLost(line - shiftY));
            final int offset = line * FOREGROUND_COLORS;
            if (line < water)
            {
                registers.copyTo(1, foreground, offset, FOREGROUND_COLORS);
            }
            else
            {
                final int fade = parts.water().fade();
                for (int i = 0; i < FOREGROUND_COLORS; i++)
                {
                    foreground[offset + i] = ThemeColor.fade(parts.palette()[i + 1], fade);
                }
            }
        }
    }

    /**
     * Compute the colours of the second playfield of each line: the list of the background by line of the background,
     * and the colours of each layer written at its first line.
     */
    private void computeBackground()
    {
        final ThemeList list = parts.background();
        final int start = BACKGROUND_LINE - horizon - shiftY;
        registers.start(parts.palette(), list, start);
        int change = list.first(start);
        for (int line = 0; line < height; line++)
        {
            final int original = line - shiftY;
            resetLayers(original, line == 0);
            change = registers.applyLine(list, change, start + line, isLost(original));
            final int offset = line * BACKGROUND_COLORS;
            if (line < water)
            {
                registers.copyTo(BACKGROUND_FIRST, background, offset, BACKGROUND_COLORS);
            }
            else
            {
                final ThemeWater theme = parts.water();
                for (int i = 0; i < BACKGROUND_COLORS; i++)
                {
                    background[offset + i] = theme.cover() && i < COVERED
                                             ? theme.color()
                                             : ThemeColor.fade(parts.palette()[BACKGROUND_FIRST + i], theme.fade());
                }
            }
        }
    }

    /**
     * Give the registers of the playfields the colours an actor writes, on every line: the original runs no list of the
     * tiles in the boss stage of world 6 (copper.md, "Colours"), so nothing changes them down the screen. The register
     * 0 is not given: it is the sky, which has its own list by line.
     */
    private void applyWritten()
    {
        final int count = Math.min(written.length, BACKGROUND_FIRST + BACKGROUND_COLORS);
        for (int register = 1; register < count; register++)
        {
            final int color = BossColours.toArgb(written[register]) & RGB;
            for (int line = 0; line < height; line++)
            {
                foreground[line * FOREGROUND_COLORS + register - 1] = color;
                if (register >= BACKGROUND_FIRST)
                {
                    background[line * BACKGROUND_COLORS + register - BACKGROUND_FIRST] = color;
                }
            }
        }
    }

    /**
     * Write the colours of the layers that write theirs on a line (copper.md, "Second playfield: colours and planes").
     * 
     * @param line The line of the original.
     * @param top {@code true} on the first line of the view: the colours written above are written there.
     */
    private void resetLayers(int line, boolean top)
    {
        for (int i = 0; i <= layers.size(); i++)
        {
            final int writtenAt = getWritten(i);
            if (writtenAt >= 0)
            {
                final int at = first[i] - writtenAt;
                if (at == line || top && at < line && end[i] > line)
                {
                    final int[] colors = getColors(i);
                    final int count = Math.min(colors.length, BACKGROUND_COLORS);
                    registers.write(colors, BACKGROUND_FIRST, count);
                }
            }
        }
    }

    /**
     * Get the colours of a layer of the second playfield.
     * 
     * @param index The index of the layer, the number of layers for the ground.
     * @return The colours, {@code null} if not given or not on the second playfield.
     */
    private int[] getColors(int index)
    {
        if (index == layers.size())
        {
            return parts.ground() == null ? null : parts.ground().colors();
        }
        final ThemeLayer layer = layers.get(index);
        return layer.playfield() == ThemeLayer.BACKGROUND ? layer.colors() : null;
    }

    /**
     * Get the lines before its first line where a layer of the second playfield writes its colours.
     * 
     * @param index The index of the layer, the number of layers for the ground.
     * @return The lines, -1 if it does not write them.
     */
    private int getWritten(int index)
    {
        final int line;
        if (getColors(index) == null)
        {
            line = -1;
        }
        else
        {
            line = index == layers.size() ? parts.ground().written() : layers.get(index).written();
        }
        return line;
    }

    /**
     * Get the colour of the sky of a line.
     * 
     * @param line The line of the view.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getSky(int line)
    {
        return sky[line];
    }

    /**
     * Get the colour of a register of the tiles on a line.
     * 
     * @param line The line of the view.
     * @param register The register, from 1 to 63.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getForeground(int line, int register)
    {
        return foreground[line * FOREGROUND_COLORS + register - 1];
    }

    /**
     * Get the colour of a register of the second playfield on a line.
     * 
     * @param line The line of the view.
     * @param register The register, from 9 to 15.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getBackground(int line, int register)
    {
        return background[line * BACKGROUND_COLORS + register - BACKGROUND_FIRST];
    }

    /**
     * Copy the colours of the lines into the tables of the line palettes.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     * @param skyTable The sky, one colour by line of the frame.
     * @param foregroundTable The tiles, {@value #FOREGROUND_COLORS} colours by line of the frame.
     * @param backgroundTable The second playfield, {@value #BACKGROUND_COLORS} colours by line of the frame.
     */
    public void copyTo(int frameLine, int[] skyTable, int[] foregroundTable, int[] backgroundTable)
    {
        System.arraycopy(sky, 0, skyTable, frameLine, height);
        System.arraycopy(foreground, 0, foregroundTable, frameLine * FOREGROUND_COLORS, foreground.length);
        System.arraycopy(background, 0, backgroundTable, frameLine * BACKGROUND_COLORS, background.length);
    }

    /**
     * Get the first line of a layer.
     * 
     * @param index The index of the layer, from the farthest, the number of layers for the ground.
     * @return The line of the original.
     */
    public int getFirst(int index)
    {
        return first[index];
    }

    /**
     * Get the line after the last line of a layer, with the lines given by its place.
     * 
     * @param index The index of the layer, from the farthest, the number of layers for the ground.
     * @return The line of the original.
     */
    public int getEnd(int index)
    {
        return end[index];
    }

    /**
     * Set the line of the hero before the requests near it: the line of a boss part once switched (17 in the boss
     * part of 4_1, copper.md), from the next frame.
     * 
     * @param line The first line of the hero, {@value #HERO_LINE} by default.
     */
    public void setHeroStart(int line)
    {
        heroStart = line;
    }

    /**
     * Set the colours an actor writes to the registers of the map, from the next frame until they are set again. The
     * registers 16 and up, those of the hero and of the panel, never change.
     * 
     * @param colours The colours, the registers from 0, 12-bit words {@code 0xRGB}, empty for the colours of the stage.
     */
    public void setWritten(int[] colours)
    {
        written = colours.clone();
    }

    /**
     * Set the steps of the play, from the next frame: the pulse of the theme takes its colour of them, so it stands
     * still while the play does, and two machines that show the same step have the same colour.
     * 
     * @param count The steps of the play ({@link com.b3dgs.lionheart.actor.Actors#getSteps()}).
     */
    public void setSteps(long count)
    {
        steps = count;
    }

    /**
     * Get the line of the hero after the requests near it.
     * 
     * @return The line of the original.
     */
    public int getHeroLine()
    {
        return heroLine;
    }

    /**
     * Get the horizontal camera of the original.
     * 
     * @return The camera, in pixels of the map.
     */
    public int getCameraX()
    {
        return cameraX;
    }

    /**
     * Get the vertical camera of the original.
     * 
     * @return The camera, in pixels of the map.
     */
    public int getCameraY()
    {
        return cameraY;
    }

    /**
     * Get the horizontal camera of the layers: the camera, or the counter of the ride.
     * 
     * @return The camera, in pixels.
     */
    public int getLayersX()
    {
        return layersX;
    }

    /**
     * Get the line of the horizon.
     * 
     * @return The line of the original, {@code bergePos}, 0 without horizon.
     */
    public int getHorizon()
    {
        return horizon;
    }

    /**
     * Get the first line of the view under the water.
     * 
     * @return The line of the view, the height of the view without water.
     */
    public int getWaterLine()
    {
        return water;
    }

    /**
     * Get the columns of the view left of the picture of the original.
     * 
     * @return The shift.
     */
    public int getShiftX()
    {
        return shiftX;
    }

    /**
     * Get the lines of the view above the picture of the original.
     * 
     * @return The shift.
     */
    public int getShiftY()
    {
        return shiftY;
    }

    /**
     * Get the left of the view.
     * 
     * @return The column of the map.
     */
    public int getLeft()
    {
        return left;
    }

    /**
     * Get the top of the view.
     * 
     * @return The line of the map.
     */
    public int getTop()
    {
        return top;
    }

    /**
     * Get the width of the map.
     * 
     * @return The width, in pixels.
     */
    public int getMapWidth()
    {
        return map.width();
    }

    /**
     * Get the columns of the map left of the picture of the original.
     * 
     * @return {@value StageCamera#MARGIN_TWO} with two playfields, {@value StageCamera#MARGIN_ONE} with one.
     */
    public int getMargin()
    {
        return margin;
    }

    /**
     * Get the width of the view.
     * 
     * @return The width, in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the view.
     * 
     * @return The height, in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * The size of the map.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    private record MapSize(int width, int height)
    {
        // Values only
    }
}
