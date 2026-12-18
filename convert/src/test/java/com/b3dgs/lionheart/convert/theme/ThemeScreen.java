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
package com.b3dgs.lionheart.convert.theme;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionheart.convert.level.Stage;

/**
 * Draw a theme at the start of a stage, in the view of the original (280 x 208 pixels, no panel, no sprite, no object,
 * no water), from the converted files of the game: the sky, the layers of the theme, then the tiles of the level around
 * the start with the gradation of their lines. The rules are those of {@code docs/reference/formats/copper.md}:
 * <ul>
 * <li>the camera of the start: {@code x = heroX - 144} and {@code y = heroY - 152}, at least 0, at most the highest
 * {@code (mapHeight - 14) x 16} (docs/reference/specs/camera-display.md); the tiles start at the pixel
 * {@code cameraX + 24} (two playfields) or {@code + 20}, and at the line {@code cameraY + 16};</li>
 * <li>the sky of the line {@code L}: its entry {@code 160 - horizon + L} (two playfields), {@code cameraY / 4 + L}
 * ({@code / 2} in world 6), its first colour (the screens of the original show the even frame);</li>
 * <li>the gradation of the foreground (the tiles): the value of the list at the map line {@code cameraY + 16 + L};
 * of the background (the layers): the value at the line {@code 176 - horizon + L}; a colour 0 of the tiles lets the
 * layers and the sky be seen;</li>
 * <li>a picture of a layer shows its index {@code k} as the colour register {@code 8 + k} of the second playfield, the
 * index 0 is transparent.</li>
 * </ul>
 */
final class ThemeScreen
{
    /** Width of the view of the original, in pixels. */
    static final int WIDTH = 280;
    /** Height of the view of the original, in lines. */
    static final int HEIGHT = 208;
    /** Pixels of the map under the left of the hero view: the hero is drawn 144 pixels from the camera. */
    private static final int HERO_X = 144;
    /** Lines of the map between the camera and the hero. */
    private static final int HERO_Y = 152;
    /** Lines hidden by the panel. */
    private static final int PANEL = 16;
    /** Pixels of the map under the first column, with two playfields. */
    private static final int LEFT_TWO = 24;
    /** Pixels of the map under the first column, with one playfield. */
    private static final int LEFT_ONE = 20;
    /** Lines of the map the camera cannot show at the bottom. */
    private static final int BOTTOM_TILES = 14;
    /** Size of a tile, in pixels. */
    private static final int TILE = 16;
    /** Line of the entry of the background list at the first line of the view, minus the horizon. */
    private static final int BACKGROUND_LINE = 176;
    /** Line of the entry of the sky at the first line of the view, minus the horizon. */
    private static final int SKY_LINE = 160;
    /** Register of the colour 1 of a layer, minus 1. */
    private static final int LAYER_REGISTER = 8;
    /** Mask of a byte. */
    private static final int MASK = 0xFF;
    /** Nibble to byte. */
    private static final int NIBBLE = 17;
    /** Radix of the colours. */
    private static final int HEX = 16;
    /** Digits of a short colour. */
    private static final int DIGITS = 3;
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;
    /** Reader of the files. */
    private static final JsonReader READER = new JsonReader(8 * 1024 * 1024, JsonReader.DEFAULT_MAX_DEPTH,
                                                            JsonReader.DEFAULT_MAX_STRING_LENGTH);

    /** The pixels of the view, ARGB. */
    private final int[] pixels = new int[WIDTH * HEIGHT];
    /** Resources of the game. */
    private final Path resources;
    /** The stage. */
    private final Stage stage;
    /** The theme. */
    private final JsonObject theme;
    /** Camera X, in pixels of the map. */
    private int cameraX;
    /** Camera Y, in pixels of the map. */
    private int cameraY;
    /** Line of the horizon, {@code bergePos}, 0 without layers. */
    private int horizon;
    /** Number of playfields. */
    private final int playfields;
    /** Lines of the map, from the top. */
    private int[][] rows;
    /** Level width, in tiles. */
    private int mapWidth;
    /** Level height, in tiles. */
    private int mapHeight;

    /**
     * Draw the start of a stage.
     * 
     * @param resources The folder of the resources of the game.
     * @param stage The stage.
     * @throws IOException If a file cannot be read.
     */
    ThemeScreen(Path resources, Stage stage) throws IOException
    {
        super();

        this.resources = resources;
        this.stage = stage;
        theme = read(stage.getWorldFolder() + "/theme/" + stage.getName() + ".json");
        playfields = stage.world() == 1 || stage.world() == 4 ? 2 : 1;
        final JsonObject level = read(stage.getFolder() + "/level.json");
        final double[] start = loadLevel(level);
        cameraX = Math.max(0, (int) (start[0] * TILE) - HERO_X);
        cameraY = Math.min(Math.max(0, (int) ((mapHeight - start[1]) * TILE) - HERO_Y), (mapHeight - BOTTOM_TILES) * TILE);
        final JsonObject layers = theme.has("layers") ? theme.get("layers").asObject() : null;
        if (layers != null && layers.has("horizon"))
        {
            horizon = horizon(layers.get("horizon").asObject());
        }
        sky();
        if (layers != null)
        {
            layers(layers.get("list").asArray());
        }
        if (theme.has("ground"))
        {
            ground(theme.get("ground").asObject());
        }
        tiles(level);
    }

    /**
     * Get the pixels.
     * 
     * @return The ARGB pixels of the view.
     */
    int[] getPixels()
    {
        return pixels;
    }

    /**
     * Get the camera.
     * 
     * @return The camera X and Y, in pixels of the map.
     */
    int[] getCamera()
    {
        return new int[]{cameraX, cameraY};
    }

    /**
     * Read a data file.
     * 
     * @param key The key in the resources.
     * @return The root object.
     * @throws IOException If the file cannot be read.
     */
    private JsonObject read(String key) throws IOException
    {
        return READER.read(Files.readAllBytes(resources.resolve(key)), key).asObject();
    }

    /**
     * Read the level: the rows, bottom row first in the file, and the start.
     * 
     * @param level The level file.
     * @return The start, X and Y in tiles, Y up.
     */
    private double[] loadLevel(JsonObject level)
    {
        mapWidth = level.get("width").asInt();
        mapHeight = level.get("height").asInt();
        rows = new int[mapHeight][];
        final JsonArray ground = level.get("layers").asArray().get(0).asObject().get("rows").asArray();
        for (int y = 0; y < mapHeight; y++)
        {
            final String[] numbers = ground.get(mapHeight - 1 - y).asString().split(" ");
            rows[y] = new int[numbers.length];
            for (int x = 0; x < numbers.length; x++)
            {
                rows[y][x] = Integer.parseInt(numbers[x]);
            }
        }
        final JsonArray layers = level.get("layers").asArray();
        for (int i = 0; i < layers.size(); i++)
        {
            final JsonObject layer = layers.get(i).asObject();
            if (layer.has("entries"))
            {
                final JsonArray entries = layer.get("entries").asArray();
                for (int j = 0; j < entries.size(); j++)
                {
                    final JsonObject entry = entries.get(j).asObject();
                    if ("start".equals(entry.get("name").asString()))
                    {
                        final JsonArray point = entry.get("point").asArray();
                        return new double[]{point.get(0).asDouble(), point.get(1).asDouble()};
                    }
                }
            }
        }
        throw new IllegalStateException("No start in " + stage.id());
    }

    /**
     * Get the line of the horizon.
     * 
     * @param formula The formula of the theme.
     * @return The line, {@code bergePos}.
     */
    private int horizon(JsonObject formula)
    {
        final int h = mapHeight * TILE - cameraY;
        final int value;
        if ("map".equals(formula.get("kind").asString()))
        {
            value = h / formula.get("divisor").asInt() + formula.get("offset").asInt();
        }
        else
        {
            value = (h - formula.get("height").asInt()) * formula.get("numerator").asInt()
                    / formula.get("denominator").asInt() + formula.get("offset").asInt();
        }
        return Math.min(formula.get("max").asInt(), value);
    }

    /**
     * Draw the sky.
     */
    private void sky()
    {
        final JsonArray stops = theme.get("sky").asObject().get("stops").asArray();
        for (int line = 0; line < HEIGHT; line++)
        {
            final int entry;
            if (playfields == 2)
            {
                entry = SKY_LINE - horizon + line;
            }
            else
            {
                entry = cameraY / (stage.world() == 6 ? 2 : 4) + line;
            }
            String color = stops.get(0).asObject().get("first").asString();
            for (int i = 0; i < stops.size(); i++)
            {
                final JsonObject stop = stops.get(i).asObject();
                if (stop.get("line").asInt() <= entry)
                {
                    color = stop.get("first").asString();
                }
            }
            final int argb = color(color);
            for (int x = 0; x < WIDTH; x++)
            {
                pixels[line * WIDTH + x] = argb;
            }
        }
    }

    /**
     * Draw the layers, from the farthest.
     * 
     * @param list The list of the theme.
     * @throws IOException If a picture cannot be read.
     */
    private void layers(JsonArray list) throws IOException
    {
        final Map<Integer, JsonObject> byOrder = new HashMap<>();
        for (int i = 0; i < list.size(); i++)
        {
            final JsonObject layer = list.get(i).asObject();
            byOrder.put(Integer.valueOf(layer.get("order").asInt()), layer);
        }
        for (int order = 0; order < list.size(); order++)
        {
            final JsonObject layer = byOrder.get(Integer.valueOf(order));
            final Picture picture = new Picture(layer.get("image").asString());
            if (layer.has("bands"))
            {
                clouds(picture, layer.get("bands").asArray());
            }
            else
            {
                layer(picture, layer);
            }
        }
    }

    /**
     * Draw a layer that scrolls with the camera.
     * 
     * @param picture The picture.
     * @param layer The layer.
     */
    private void layer(Picture picture, JsonObject layer)
    {
        final JsonObject place = layer.get("place").asObject();
        final int first = anchor(place.get("anchor").asString()) + place.get("offset").asInt();
        final boolean bottom = place.has("align");
        final int last;
        if (place.has("end"))
        {
            last = anchor(place.get("end").asString());
        }
        else
        {
            last = Math.min(HEIGHT, first + (place.has("lines") ? place.get("lines").asInt() : HEIGHT));
        }
        final JsonObject scroll = layer.get("scroll").asObject();
        final int x = scroll(scroll, cameraX) + scroll.get("origin").asInt();
        for (int line = Math.max(first, 0); line < last && line < HEIGHT; line++)
        {
            final int row = bottom ? picture.height - (last - line) : line - first;
            for (int column = 0; column < WIDTH; column++)
            {
                background(picture, (x + column) % picture.width, row, line, column);
            }
        }
    }

    /**
     * Draw the clouds: bands stacked upward from the horizon.
     * 
     * @param picture The picture.
     * @param bands The bands, from the lowest.
     */
    private void clouds(Picture picture, JsonArray bands)
    {
        int top = horizon;
        for (int i = 0; i < bands.size(); i++)
        {
            final JsonObject band = bands.get(i).asObject();
            final int lines = band.get("lines").asInt();
            for (int j = 0; j < lines; j++)
            {
                final int line = top - 1 - j;
                if (line < 0)
                {
                    break;
                }
                final int row = band.get("row").asInt() + lines - 1 - j;
                final int x = band.get("counter").asInt() + band.get("origin").asInt();
                for (int column = 0; column < WIDTH; column++)
                {
                    background(picture, (x + column) % band.get("wrap").asInt(), row, line, column);
                }
            }
            top -= lines;
        }
    }

    /**
     * Draw the 2.5D ground.
     * 
     * @param ground The member of the theme.
     * @throws IOException If the picture cannot be read.
     */
    private void ground(JsonObject ground) throws IOException
    {
        final Picture picture = new Picture(ground.get("image").asString());
        final JsonObject place = ground.get("place").asObject();
        final int first = anchor(place.get("anchor").asString()) + place.get("offset").asInt();
        final JsonObject scroll = ground.get("scroll").asObject();
        final int d = scroll(scroll, cameraX);
        final JsonArray periods = ground.get("periods").asArray();
        for (int n = 0; n < place.get("lines").asInt() && first + n < HEIGHT; n++)
        {
            final int x = periods.get(n).asInt() * d / ground.get("divisor").asInt() + scroll.get("origin").asInt();
            for (int column = 0; column < WIDTH; column++)
            {
                background(picture, (x + column) % picture.width, n, first + n, column);
            }
        }
    }

    /**
     * Get the position of a scroll.
     * 
     * @param scroll The member of the theme.
     * @param camera The camera.
     * @return The sum of the terms, modulo the wrap if it is not 0.
     */
    private static int scroll(JsonObject scroll, int camera)
    {
        int sum = 0;
        final JsonArray terms = scroll.get("terms").asArray();
        for (int i = 0; i < terms.size(); i++)
        {
            final JsonObject term = terms.get(i).asObject();
            sum += camera * term.get("num").asInt() / term.get("den").asInt();
        }
        final int wrap = scroll.get("wrap").asInt();
        return wrap > 0 ? sum % wrap : sum;
    }

    /**
     * Get the line of an anchor.
     * 
     * @param anchor The name of the anchor.
     * @return The line.
     */
    private int anchor(String anchor)
    {
        final int line;
        if ("top".equals(anchor))
        {
            line = 0;
        }
        else if ("horizon".equals(anchor))
        {
            line = horizon;
        }
        else
        {
            throw new IllegalArgumentException("Anchor not drawn at the start of " + stage.id() + ": " + anchor);
        }
        return line;
    }

    /**
     * Draw a pixel of a layer.
     * 
     * @param picture The picture.
     * @param x The column in the picture.
     * @param row The row in the picture.
     * @param line The line of the view.
     * @param column The column of the view.
     */
    private void background(Picture picture, int x, int row, int line, int column)
    {
        final int index = picture.index(x, row);
        if (index > 0)
        {
            final String color = gradation("background", LAYER_REGISTER + index, BACKGROUND_LINE - horizon + line,
                                           picture.color(index));
            pixels[line * WIDTH + column] = color(color);
        }
    }

    /**
     * Draw the tiles around the start.
     * 
     * @param level The level file.
     * @throws IOException If the tileset cannot be read.
     */
    private void tiles(JsonObject level) throws IOException
    {
        final JsonObject layer = level.get("layers").asArray().get(0).asObject();
        final JsonObject tileset = read(layer.get("tileset").asString());
        final BufferedImage image = ImageIO.read(resources.resolve(tileset.get("image").asString()).toFile());
        final int columns = tileset.get("columns").asInt();
        final List<String> palette = palette(theme);
        final String shared = stage.tileset().replace('_', '-');
        final List<String> source = shared.equals(stage.getName()) ? palette
                                                                    : palette(read(stage.getWorldFolder() + "/theme/"
                                                                                   + shared + ".json"));
        final int left = cameraX + (playfields == 2 ? LEFT_TWO : LEFT_ONE);
        final int top = cameraY + PANEL;
        for (int line = 0; line < HEIGHT; line++)
        {
            final int y = top + line;
            for (int column = 0; column < WIDTH; column++)
            {
                final int x = left + column;
                final int number = rows[y / TILE][x / TILE];
                final int argb = image.getRGB(number % columns * TILE + x % TILE, number / columns * TILE + y % TILE);
                if (argb >>> 24 != 0)
                {
                    tile(argb, source, palette, top + line, line * WIDTH + column);
                }
            }
        }
    }

    /**
     * Get the colours of the registers of a theme. World 2 has 6 planes: the registers 32 to 63 are the 32 first at half
     * brightness, each component shifted by one bit (Extra Half-Brite, {@code docs/reference/formats/stage.md}).
     * 
     * @param file The theme.
     * @return The colours, three hexadecimal digits each.
     */
    private List<String> palette(JsonObject file)
    {
        final JsonArray colors = file.get("tints").asObject().get("palette").asArray();
        final List<String> palette = new ArrayList<>();
        for (int i = 0; i < colors.size(); i++)
        {
            palette.add(colors.get(i).asString());
        }
        if (stage.world() == 2)
        {
            for (int i = 0; i < colors.size(); i++)
            {
                final StringBuilder half = new StringBuilder(DIGITS);
                for (int j = 0; j < DIGITS; j++)
                {
                    half.append(Integer.toHexString(Character.digit(palette.get(i).charAt(j), HEX) >> 1));
                }
                palette.add(half.toString());
            }
        }
        return palette;
    }

    /**
     * Draw a pixel of a tile: the register of its colour in the palette of the tileset gets the colour of the list at
     * its line, or the colour of the palette of the stage.
     * 
     * @param argb The colour of the tile.
     * @param source The palette of the tileset.
     * @param palette The palette of the stage.
     * @param mapLine The line of the map.
     * @param index The index of the pixel in the view.
     */
    private void tile(int argb, List<String> source, List<String> palette, int mapLine, int index)
    {
        final int rgb = argb & 0xFFFFFF;
        int register = -1;
        for (int i = source.size() - 1; i >= 0; i--)
        {
            if ((color(source.get(i)) & 0xFFFFFF) == rgb)
            {
                register = i;
            }
        }
        if (register == 0)
        {
            return;
        }
        if (register < 0)
        {
            pixels[index] = OPAQUE | rgb;
        }
        else
        {
            pixels[index] = color(gradation("foreground", register, mapLine, palette.get(register)));
        }
    }

    /**
     * Get a colour of a list at a line.
     * 
     * @param list The name of the list, {@code foreground} or {@code background}.
     * @param register The colour register.
     * @param line The line of the list.
     * @param base The colour before the first change.
     * @return The colour, three hexadecimal digits.
     */
    private String gradation(String list, int register, int line, String base)
    {
        String color = base;
        if (theme.has("gradation") && theme.get("gradation").asObject().has(list))
        {
            final JsonObject registers = theme.get("gradation").asObject().get(list).asObject();
            if (registers.has(String.valueOf(register)))
            {
                final JsonArray changes = registers.get(String.valueOf(register)).asArray();
                for (int i = 0; i < changes.size(); i++)
                {
                    final JsonObject change = changes.get(i).asObject();
                    if (change.get("line").asInt() <= line)
                    {
                        color = change.get("color").asString();
                    }
                }
            }
        }
        return color;
    }

    /**
     * Get a colour.
     * 
     * @param value Three hexadecimal digits RGB, or six.
     * @return The opaque ARGB colour.
     */
    private static int color(String value)
    {
        int argb = OPAQUE;
        for (int i = 0; i < DIGITS; i++)
        {
            final int component;
            if (value.length() == DIGITS)
            {
                component = Character.digit(value.charAt(i), HEX) * NIBBLE;
            }
            else
            {
                component = Integer.parseInt(value.substring(i * 2, i * 2 + 2), HEX);
            }
            argb |= (component & MASK) << (HEX - i * 8);
        }
        return argb;
    }

    /**
     * An indexed picture of the theme folder.
     */
    private final class Picture
    {
        /** The image. */
        private final BufferedImage image;
        /** The palette. */
        private final IndexColorModel model;
        /** Width, in pixels. */
        private final int width;
        /** Height, in pixels. */
        private final int height;

        /**
         * Read a picture.
         * 
         * @param name The name in the theme folder of the stage.
         * @throws IOException If the picture cannot be read.
         */
        private Picture(String name) throws IOException
        {
            image = ImageIO.read(resources.resolve(stage.getWorldFolder() + "/theme/" + name).toFile());
            model = (IndexColorModel) image.getColorModel();
            width = image.getWidth();
            height = image.getHeight();
        }

        /**
         * Get the palette index of a pixel.
         * 
         * @param x The column.
         * @param y The row.
         * @return The index.
         */
        private int index(int x, int y)
        {
            return image.getRaster().getSample(x, y, 0);
        }

        /**
         * Get the colour of an index.
         * 
         * @param index The index.
         * @return The colour, six hexadecimal digits.
         */
        private String color(int index)
        {
            return String.format("%02x%02x%02x", Integer.valueOf(model.getRed(index)),
                                 Integer.valueOf(model.getGreen(index)), Integer.valueOf(model.getBlue(index)));
        }
    }
}
