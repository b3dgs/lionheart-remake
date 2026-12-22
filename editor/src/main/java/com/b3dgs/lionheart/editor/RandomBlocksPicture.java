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
package com.b3dgs.lionheart.editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.imageio.ImageIO;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionheart.random.BlockPickup;
import com.b3dgs.lionheart.random.BlockSet;
import com.b3dgs.lionheart.random.RandomStage;

/**
 * Draws the blocks of the random levels on one picture for the owner, each with its number, its name and a frame around
 * its pickups: {@code docs/pictures/random/blocks.png}. Run {@code java -cp editor/target/lionheart-remake-editor.jar
 * com.b3dgs.lionheart.editor.RandomBlocksPicture game/src/main/resources docs/pictures/random/blocks.png} from the
 * root.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class RandomBlocksPicture
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The size of a cell, pixels. */
    private static final int CELL = 16;
    /** The columns of the picture, cells. */
    private static final int COLUMNS = 100;
    /** Pixels between two blocks. */
    private static final int GAP = 16;
    /** Pixels from the name of a block to the block. */
    private static final int TEXT = 4;
    /** The most bytes of the picture of the tileset. */
    private static final int LIMIT = 1 << 24;
    /** The colour of the sky. */
    private static final Color SKY = new Color(0x5A78A0);
    /** The tiles in a row of the picture of the tileset. */
    private static final int TILES = 20;

    /**
     * Write the picture.
     * 
     * @param args The data folder of the game, then the picture.
     * @throws UncheckedIOException If a file cannot be read or written.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length != 2)
        {
            throw new IllegalArgumentException("Usage: RandomBlocksPicture <data folder> <picture>");
        }
        try
        {
            write(new Resources(new FileProvider(new File(args[0]))), new File(args[1]));
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Write the picture.
     * 
     * @param resources The resources of the game.
     * @param file The picture.
     * @throws IOException If a file cannot be read or written.
     */
    private static void write(Resources resources, File file) throws IOException
    {
        final File folder = Objects.requireNonNull(file.getAbsoluteFile().getParentFile());
        if (!folder.isDirectory() && !folder.mkdirs())
        {
            throw new IOException("Cannot create " + folder);
        }
        final BlockSet blocks = new RandomStage(resources, new ResourceKey("worlds/random/stage.json")).getBlocks();
        ImageIO.write(draw(resources, blocks), "png", file);
    }

    /**
     * Draw the blocks.
     * 
     * @param resources The resources of the game.
     * @param blocks The blocks.
     * @return The picture.
     * @throws IOException If the tileset cannot be read.
     */
    private static BufferedImage draw(Resources resources, BlockSet blocks) throws IOException
    {
        final String tileset = blocks.getTileset().path();
        final ResourceKey key = new ResourceKey(tileset.substring(0, tileset.lastIndexOf('.')) + ".png");
        final BufferedImage tiles = ImageIO.read(new ByteArrayInputStream(resources.readBytes(key, LIMIT)));
        final List<int[]> places = new ArrayList<>();
        int x = GAP;
        int y = 0;
        int high = 0;
        for (final String name : blocks.getNames())
        {
            final TileBlock block = blocks.getBlock(name);
            if (x + block.getWidth() * CELL + GAP > COLUMNS * CELL)
            {
                x = GAP;
                y += high;
                high = 0;
            }
            places.add(new int[]
            {
                x, y + GAP * 2
            });
            high = Math.max(high, block.getHeight() * CELL + GAP * 2);
            x += block.getWidth() * CELL + GAP;
        }
        final BufferedImage picture = new BufferedImage(COLUMNS * CELL, y + high + GAP, BufferedImage.TYPE_INT_RGB);
        final Graphics2D graphics = picture.createGraphics();
        for (int i = 0; i < places.size(); i++)
        {
            final String name = blocks.getNames().get(i);
            graphics.translate(places.get(i)[0], places.get(i)[1]);
            draw(graphics, tiles, blocks, name);
            graphics.setColor(Color.WHITE);
            graphics.drawString(i + 1 + " " + name, 0, -TEXT);
            graphics.translate(-places.get(i)[0], -places.get(i)[1]);
        }
        graphics.dispose();
        return picture;
    }

    /**
     * Draw a block at the origin.
     * 
     * @param graphics The graphics.
     * @param tiles The picture of the tileset.
     * @param blocks The blocks.
     * @param name The name of the block.
     */
    private static void draw(Graphics2D graphics, BufferedImage tiles, BlockSet blocks, String name)
    {
        final TileBlock block = blocks.getBlock(name);
        final int height = block.getHeight();
        graphics.setColor(SKY);
        graphics.fillRect(0, 0, block.getWidth() * CELL, height * CELL);
        for (int cell = 0; cell < block.getWidth() * height; cell++)
        {
            final int tile = TileClasses.tileOf(block.getValue(cell % block.getWidth(), cell / block.getWidth()));
            final int left = tile % TILES * CELL;
            final int top = tile / TILES * CELL;
            final int x = cell % block.getWidth() * CELL;
            final int y = (height - 1 - cell / block.getWidth()) * CELL;
            graphics.drawImage(tiles, x, y, x + CELL, y + CELL, left, top, left + CELL, top + CELL, null);
        }
        graphics.setColor(Color.YELLOW);
        for (final BlockPickup pickup : blocks.getPlace(name).pickups())
        {
            graphics.drawRect((int) (pickup.area().x() * CELL),
                              (int) ((height - pickup.area().top()) * CELL),
                              (int) (pickup.area().width() * CELL) - 1,
                              (int) (pickup.area().height() * CELL) - 1);
        }
    }

    /**
     * Create the picture.
     */
    private RandomBlocksPicture()
    {
        throw new UnsupportedOperationException();
    }
}
