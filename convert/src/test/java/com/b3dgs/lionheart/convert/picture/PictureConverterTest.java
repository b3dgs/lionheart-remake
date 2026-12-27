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
package com.b3dgs.lionheart.convert.picture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.HeroFrames.Frame;

/**
 * Test {@link PictureConverter}: the hero drawn again from its sheets equals the original pictures, the fonts hold the
 * glyphs of their tables, the panel pictures are the originals, the same bytes for two runs.
 */
final class PictureConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Number of strokes of the hero. */
    private static final int STROKES = 11;
    /** Column of the cell of the original that is the origin of a picture. */
    private static final int AXIS = 64;
    /** Row of the cell of the original that is the line of heroY. */
    private static final int BASE = 80;
    /** The pattern of a number of the sheet file. */
    private static final String NUMBER = "\"%s\": (\\d+)";

    /**
     * Read a number of a file.
     * 
     * @param text The text of the file.
     * @param name The name of the member.
     * @return The value.
     */
    private static int number(String text, String name)
    {
        final Matcher matcher = Pattern.compile(String.format(NUMBER, name)).matcher(text);
        assertTrue(matcher.find(), name);
        return Integer.parseInt(matcher.group(1));
    }

    /**
     * Test that a file of the hero with another palette or transparent index than the first one is refused, named.
     */
    @Test
    void testHeroPalettes()
    {
        final int[] palette =
        {
            0, 0xFF0000
        };
        final IndexedPicture first = new IndexedPicture(1, 1, palette, 0);
        HeroPictures.requireSamePalette(first, new IndexedPicture(2, 2, palette, 0), "same");

        for (final IndexedPicture other : new IndexedPicture[]
        {
            new IndexedPicture(1, 1, new int[]
            {
                0, 0x00FF00
            }, 0), new IndexedPicture(1, 1, palette, -1)
        })
        {
            final IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                                                                  () -> HeroPictures.requireSamePalette(first,
                                                                                                        other,
                                                                                                        "other"));
            assertTrue(refused.getMessage().contains("other"), refused.getMessage());
        }
    }

    /**
     * Test every picture of the hero drawn again from the body and the trail: the same pixels, in the same palette, as
     * the file of the original.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testHeroDrawnAgain(@TempDir Path folder) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(folder));

        final String sheet = Files.readString(folder.resolve("hero/hero.json"), StandardCharsets.UTF_8);
        final int width = number(sheet, "cellWidth");
        final int height = number(sheet, "cellHeight");
        final int columns = number(sheet, "columns");
        final int shiftX = AXIS - number(sheet, "pivotX");
        final int shiftY = BASE - number(sheet, "pivotY");
        final IndexedPicture body = IndexedPicture.read(folder.resolve("hero/hero.png"));
        final IndexedPicture trail = IndexedPicture.read(folder.resolve("hero/hero-trail.png"));
        final Map<Integer, Frame> frames = HeroFrames.read(ORIGINAL);
        assertEquals(121, frames.size(), "125 entries, 4 without a picture");
        for (final Frame frame : frames.values())
        {
            final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve("hero/" + frame.file() + ".png"));
            final int perRow = source.getWidth() / HeroFrames.CELL;
            final int sx = frame.index() % perRow * HeroFrames.CELL;
            final int sy = frame.index() / perRow * HeroFrames.CELL;
            final int dx = frame.stage() % columns * width;
            final int dy = frame.stage() / columns * height;
            assertArrayEquals(source.getPalette(), body.getPalette());
            assertArrayEquals(source.getPalette(), trail.getPalette());
            assertEquals(0,
                         difference(source, sx, sy, body, trail, new int[]
                         {
                             dx, dy, shiftX, shiftY, width, height
                         }),
                         "picture " + frame.stage());
        }
    }

    /**
     * Count the pixels of a picture of the original that are not those of the sheets.
     * 
     * @param source The file of the original.
     * @param sx The column of the cell in the file.
     * @param sy The row of the cell in the file.
     * @param body The sheet of the bodies.
     * @param trail The sheet of the trails.
     * @param cell The column and the row of the cell of the sheets, the shift of the cell of the file in it, and the
     *            width and the height of the cell.
     * @return The number of pixels that differ, those outside the cell of the sheets that are not transparent included.
     */
    private static int difference(IndexedPicture source,
                                  int sx,
                                  int sy,
                                  IndexedPicture body,
                                  IndexedPicture trail,
                                  int[] cell)
    {
        final int ox = cell[0] - cell[2];
        final int oy = cell[1] - cell[3];
        int different = 0;
        for (int y = 0; y < HeroFrames.CELL; y++)
        {
            for (int x = 0; x < HeroFrames.CELL; x++)
            {
                final int expected = source.get(sx + x, sy + y);
                final boolean inside = x + ox >= cell[0] && x + ox < cell[0] + cell[4] && y + oy >= cell[1] && y + oy < cell[1] + cell[5];
                int actual = source.getTransparent();
                if (inside)
                {
                    actual = drawn(body, trail, x + ox, y + oy, source.getTransparent());
                }
                if (expected != actual)
                {
                    different++;
                }
            }
        }
        return different;
    }

    /**
     * Get the pixel of the body drawn with its trail over it.
     * 
     * @param body The sheet of the bodies.
     * @param trail The sheet of the trails.
     * @param x The column.
     * @param y The row.
     * @param none The transparent index.
     * @return The index of the pixel of the trail if it has one, else that of the body.
     */
    private static int drawn(IndexedPicture body, IndexedPicture trail, int x, int y, int none)
    {
        if (!trail.isTransparent(x, y))
        {
            return trail.get(x, y);
        }
        if (!body.isTransparent(x, y))
        {
            return body.get(x, y);
        }
        return none;
    }

    /**
     * Test a picture of the hero cut: the body keeps none of the first three colours but for the one pixel of the
     * original, the trail keeps only them.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTrailColors() throws IOException
    {
        final Map<Integer, Frame> frames = HeroFrames.read(ORIGINAL);
        int bodyColors = 0;
        int trails = 0;
        for (final Frame frame : frames.values())
        {
            final IndexedPicture[] parts = HeroFrames.split(frame,
                                                            IndexedPicture.read(ORIGINAL.resolve("hero/" + frame.file()
                                                                                                 + ".png")));
            for (int y = 0; y < HeroFrames.CELL; y++)
            {
                for (int x = 0; x < HeroFrames.CELL; x++)
                {
                    final int color = parts[0].get(x, y);
                    if (!parts[0].isTransparent(x, y) && color >= 1 && color <= 3)
                    {
                        bodyColors++;
                    }
                    if (!parts[1].isTransparent(x, y))
                    {
                        trails++;
                        assertTrue(parts[1].get(x, y) >= 1 && parts[1].get(x, y) <= 3);
                    }
                }
            }
        }
        assertEquals(1, bodyColors, "the one pixel of picture 12");
        assertTrue(trails > 0);
    }

    /**
     * Test the table of the pictures, the mirror and the strokes written.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testHeroData(@TempDir Path folder) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(folder));

        final String frames = Files.readString(folder.resolve("hero/frames.json"), StandardCharsets.UTF_8);
        assertTrue(frames.contains("\"format\": \"lionheart.hero-frames\""));
        // Picture 12 (jumping): left 4, right -2: the mirrored picture is 2 pixels left of where it is looking left.
        assertTrue(frames.contains("\"mirror\": 2"));
        // Picture 56: trail 1 is 26, 6, -4, 14 in specs/hero-fight.md.
        assertTrue(frames.contains("\"right\": 6"));
        assertTrue(frames.contains("\"y\": -4"));
        final String strokes = Files.readString(folder.resolve("hero/strokes.json"), StandardCharsets.UTF_8);
        assertEquals(STROKES, strokes.split("\"number\"", -1).length - 1);
        for (final Strokes.Stroke stroke : Strokes.all())
        {
            int steps = 0;
            for (final Strokes.Run run : stroke.runs())
            {
                steps += run.steps();
            }
            assertEquals(stroke.length() - 1, steps, stroke.name());
        }
        final String sheet = Files.readString(folder.resolve("hero/hero.json"), StandardCharsets.UTF_8);
        assertTrue(sheet.contains("\"stroke-forward\""));
        assertTrue(sheet.contains("\"sword-4\""));
        // Sword 4: colour 1 is FD0 in specs/hero-fight.md.
        assertTrue(sheet.contains("\"#FFDD00\""));
        assertFalse(sheet.contains("swim"), "no swimming picture yet");
    }

    /**
     * Test each font: the characters of its table, each with a glyph of the pixels of the original, the advance of the
     * table.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testFonts(@TempDir Path folder) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(folder));

        for (final Fonts.Spec spec : Fonts.specs())
        {
            final String text = Files.readString(folder.resolve("panel/fonts/font-" + spec.name() + ".fnt"),
                                                 StandardCharsets.UTF_8);
            final IndexedPicture page = IndexedPicture.read(folder.resolve("panel/fonts/font-" + spec.name() + ".png"));
            final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve(spec.source()));
            final String letters = Fonts.letters(spec.name());
            final int[] advances = Fonts.advances(spec.name(), letters.length());
            final List<Integer> codes = new ArrayList<>();
            for (final String line : text.split("\n"))
            {
                if (line.startsWith("char id="))
                {
                    codes.add(Integer.parseInt(line.split(" ")[1].substring("id=".length())));
                }
            }
            final TreeSet<Integer> expected = new TreeSet<>();
            letters.chars().forEach(expected::add);
            Accents.characters(letters).forEach(c -> expected.add((int) c));
            expected.add((int) ' ');
            codes.sort(null);
            assertEquals(new ArrayList<>(expected), codes, spec.name());
            assertTrue(text.contains("chars count=" + expected.size()), spec.name());
            for (int glyph = 0; glyph < letters.length(); glyph++)
            {
                final String line = line(text, letters.charAt(glyph));
                assertEquals(advances[glyph], field(line, "xadvance"), spec.name() + " " + letters.charAt(glyph));
                assertEquals(0, ink(spec, source, page, glyph, field(line, "x"), field(line, "y")), spec.name() + " "
                                                                                                    + letters.charAt(glyph));
            }
        }
    }

    /**
     * Get the line of a character in a description.
     * 
     * @param text The text of the file.
     * @param letter The character.
     * @return The line.
     */
    private static String line(String text, char letter)
    {
        for (final String line : text.split("\n"))
        {
            if (line.startsWith("char id=" + (int) letter + " "))
            {
                return line;
            }
        }
        throw new AssertionError("No glyph for " + letter);
    }

    /**
     * Get the value of a field of a line.
     * 
     * @param line The line.
     * @param name The name of the field.
     * @return The value.
     */
    private static int field(String line, String name)
    {
        for (final String part : line.split(" "))
        {
            if (part.startsWith(name + "="))
            {
                return Integer.parseInt(part.substring(name.length() + 1));
            }
        }
        throw new AssertionError(name);
    }

    /**
     * Count the pixels of a glyph of the page that differ from the original.
     * 
     * @param spec The font.
     * @param source The file of the original.
     * @param page The page.
     * @param glyph The number of the glyph.
     * @param px The column of the glyph in the page.
     * @param py The row of the glyph in the page.
     * @return The number of pixels that differ, the ink being the index 1 in the original and not transparent in the
     *         page.
     */
    private static int ink(Fonts.Spec spec, IndexedPicture source, IndexedPicture page, int glyph, int px, int py)
    {
        final int sx = glyph % spec.sourceColumns() * spec.cellWidth();
        final int sy = glyph / spec.sourceColumns() * spec.cellHeight();
        int different = 0;
        for (int y = 0; y < spec.glyphHeight(); y++)
        {
            for (int x = 0; x < spec.cellWidth(); x++)
            {
                if (source.get(sx + x, sy + y) == 1 == page.isTransparent(px + x, py + y))
                {
                    different++;
                }
            }
        }
        return different;
    }

    /**
     * Test the pictures of the panel: the indexes of the original, the colours of the registers of their sprite and the
     * index 0 transparent (hud-text.md, "The panel sprites": digits 29 to 31 {@code $000 $888 $ccc}, hearts 17 to 19
     * {@code $600 $211 $f00}, crystal 21 to 23 {@code $447 $000 $bbb}, face 17 to 31). Index 0 keeps the register below
     * the first one, never shown.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testPanel(@TempDir Path folder) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(folder));

        final Map<String, int[]> palettes = new LinkedHashMap<>();
        palettes.put("hearts;hearts", new int[]
        {
            0x444444, 0x660000, 0x221111, 0xFF0000
        });
        palettes.put("digits;digits", new int[]
        {
            0xAA6600, 0x000000, 0x888888, 0xCCCCCC
        });
        palettes.put("thalion;crystal-icon", new int[]
        {
            0x666677, 0x444477, 0x000000, 0xBBBBBB
        });
        palettes.put("amulet;amulet", palettes.get("thalion;crystal-icon"));
        palettes.put("face;face", new int[]
        {
            0x444444, 0x660000, 0x221111, 0xFF0000, 0x666677, 0x444477, 0x000000, 0xBBBBBB, 0xEECC00, 0x552200, 0x884444,
            0xCCCCCC, 0xAA6600, 0x000000, 0x888888, 0xCCCCCC
        });
        for (final Map.Entry<String, int[]> entry : palettes.entrySet())
        {
            final String[] names = entry.getKey().split(";");
            final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve("sprites/" + names[0] + ".png"));
            final IndexedPicture copy = IndexedPicture.read(folder.resolve("panel/" + names[1] + ".png"));
            assertArrayEquals(entry.getValue(),
                              Arrays.copyOf(copy.getPalette(), entry.getValue().length),
                              names[0]);
            assertEquals(0, copy.getTransparent(), names[0]);
            for (int y = 0; y < source.getHeight(); y++)
            {
                for (int x = 0; x < source.getWidth(); x++)
                {
                    assertEquals(source.get(x, y), copy.get(x, y), names[0]);
                }
            }
        }
        for (final String names : new String[]
        {
            "moon;moon", "waves;waves"
        })
        {
            final String[] name = names.split(";");
            final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve("sprites/" + name[0] + ".png"));
            final IndexedPicture copy = IndexedPicture.read(folder.resolve("panel/" + name[1] + ".png"));
            assertArrayEquals(source.toPng(), copy.toPng(), name[0]);
        }
        final String digits = Files.readString(folder.resolve("panel/digits.json"), StandardCharsets.UTF_8);
        assertEquals(10, number(digits, "columns"));
        assertEquals(8, number(digits, "cellWidth"));
    }

    /**
     * Test the sword of the panel: the four cells of 16 x 16 pixels of the picture of the panel of the original, side by
     * side, their ground transparent, its colours spread to 8 bits, the same bytes at each run, and the entry of the
     * provenance of the picture.
     * 
     * @param folder The output folder.
     * @param again A second output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSword(@TempDir Path folder, @TempDir Path again) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(folder));
        new PictureConverter().convert(ORIGINAL, new Output(again));

        final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve("unused/score.bmp"));
        final IndexedPicture sword = IndexedPicture.read(folder.resolve("panel/sword.png"));
        assertEquals(64, sword.getWidth());
        assertEquals(16, sword.getHeight());
        assertEquals(0, sword.getTransparent());
        assertEquals(0x444444, sword.getPalette()[0]);
        assertEquals(0xBBBBBB, sword.getPalette()[7]);
        assertEquals(0x666677, sword.getPalette()[4]);
        final int[] tops =
        {
            14, 34, 55, 77
        };
        for (int level = 0; level < tops.length; level++)
        {
            int drawn = 0;
            for (int y = 0; y < 16; y++)
            {
                for (int x = 0; x < 16; x++)
                {
                    final int color = source.get(155 + x, tops[level] + y);
                    assertEquals(color, sword.get(level * 16 + x, y), level + " " + x + " " + y);
                    drawn += color == 0 ? 0 : 1;
                }
            }
            assertTrue(drawn > 40, "a sword at level " + (level + 1));
        }
        assertArrayEquals(Files.readAllBytes(folder.resolve("panel/sword.png")),
                          Files.readAllBytes(again.resolve("panel/sword.png")));
        final String sheet = Files.readString(folder.resolve("panel/sword.json"), StandardCharsets.UTF_8);
        assertEquals(4, number(sheet, "columns"));
        assertEquals(16, number(sheet, "cellWidth"));
        assertEquals(16, number(sheet, "cellHeight"));
        final String provenance = Files.readString(ORIGINAL.resolve("provenance.json"), StandardCharsets.UTF_8);
        assertTrue(provenance.contains("\"original/unused/score.bmp\""), "the entry of the picture");
    }

    /**
     * Test the same bytes for two runs.
     * 
     * @param first The first folder.
     * @param second The second folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSameBytes(@TempDir Path first, @TempDir Path second) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(first));
        new PictureConverter().convert(ORIGINAL, new Output(second));

        final List<Path> files;
        try (Stream<Path> paths = Files.walk(first))
        {
            files = paths.filter(Files::isRegularFile).sorted().toList();
        }
        assertTrue(files.size() > 25);
        for (final Path file : files)
        {
            assertArrayEquals(Files.readAllBytes(file), Files.readAllBytes(second.resolve(first.relativize(file))),
                              file.toString());
        }
    }
}
