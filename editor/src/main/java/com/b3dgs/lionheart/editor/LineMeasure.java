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

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.logging.Logger;

import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileClasses;

/**
 * The measure of the line tool (batch F6): for each tileset of the original worlds, the columns under the lines of
 * its maps learnt ({@link LineSet}, the most frequent fill), random lines drawn on a blank map of its most frequent
 * value by a seeded walk of segments (flat, each slope of the tileset), each line written by the {@link LineBrush}
 * down to the bottom of the map, before and after the {@link LineCut}. After the cut, the same lines are drawn again
 * when the cut still allows them, and new lines are drawn by the same walk with only what the cut allows.
 * 
 * <p>
 * Run {@code java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.LineMeasure
 * game/src/main/resources [<pictures folder>]} from the root: it prints the table of docs/editor.md and writes the
 * pictures of a line of the swamp, before and after the cut, one per fill of its two most frequent.
 * </p>
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling|ClassFanOutComplexity
public final class LineMeasure
// CHECKSTYLE ON: ClassDataAbstractionCoupling|ClassFanOutComplexity
{
    /** Seed of the lines, the year of the original. */
    public static final long SEED = 1993L;
    /** Lines drawn per tileset. */
    public static final int LINES = 100;
    /** Least columns of a line. */
    public static final int MIN_COLUMNS = 8;
    /** Most columns of a line, before its last segment. */
    public static final int MAX_COLUMNS = 40;
    /** Most rows a line goes above or below its start. */
    public static final int RISE = 8;
    /** The line of the pictures: a floor, a gentle slope up, a steep slope up, a gentle slope down, a steep down. */
    public static final Line PICTURE = Line.of(1, 14, 6, 14, 10, 16, 14, 16, 15, 18, 20, 18, 24, 16, 28, 16, 29, 14,
                                               34, 14);
    /** The line of the pictures after the cut: a floor from the start to the end of {@link #PICTURE}. */
    public static final Line PICTURE_FLAT = Line.of(1, 14, 34, 14);
    /** Fills drawn in the pictures. */
    public static final int PICTURE_FILLS = 2;

    /** Most steps of a segment: columns of a floor, rows of a slope. */
    private static final int MOST_STEPS = 3;
    /** Most columns of a floor. */
    private static final int MOST_FLOOR = 6;
    /** Most slope tested, in half cells per column. */
    private static final int MOST_SLOPE = 4;
    /** Segments tried before a line stops. */
    private static final int TRIES = 20;
    /** Columns of sky on each side of a line. */
    private static final int MARGIN = 1;
    /** Rows of sky above the highest line. */
    private static final int ABOVE = 4;
    /** Width of the pictures. */
    private static final int PICTURE_WIDTH = 36;
    /** Height of the pictures. */
    private static final int PICTURE_HEIGHT = 24;
    /** Zoom of the pictures. */
    private static final int ZOOM = 2;
    /** Colour of a cell reported. */
    private static final int REPORTED_COLOR = 0xFFFF0000;
    /** Colour between the two halves of a picture. */
    private static final int GAP_COLOR = 0xFF000000;
    /** Pixels between the two halves of a picture. */
    private static final int GAP = 8;
    /** Separator of the cells of a table. */
    private static final String CELL = " | ";
    /** Separator of a count and its total. */
    private static final String OF = " of ";
    /** Separator of the folders. */
    private static final char SLASH = '/';
    /** Percent. */
    private static final double PERCENT = 100.0;

    /**
     * Measure the line tool on the data folder given, print the table and write the pictures of the swamp.
     * 
     * @param args The data folder of the game, then the folder of the pictures (optional).
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length < 1)
        {
            throw new IllegalArgumentException("Usage: LineMeasure <data folder> [<pictures folder>]");
        }
        final File data = new File(args[0]);
        final File pictures = args.length > 1 ? new File(args[1]) : null;
        try (PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8))
        {
            out.print(table(measure(data, pictures)));
        }
        catch (final IOException exception)
        {
            Logger.getLogger(LineMeasure.class.getName())
                  .log(java.util.logging.Level.SEVERE, "Line measure failed", exception);
            Runtime.getRuntime().exit(1);
        }
    }

    /**
     * Measure the line tool on every tileset of the original maps.
     * 
     * @param data The data folder of the game.
     * @param pictures The folder of the pictures of the swamp, {@code null} for none.
     * @return The measures, one per tileset, in the order of their first map.
     * @throws IOException If a file cannot be read or a picture written.
     */
    public static List<Measure> measure(File data, File pictures) throws IOException
    {
        final Resources resources = new Resources(new FileProvider(data));
        final List<Measure> measures = new ArrayList<>();
        for (final Map.Entry<ResourceKey, List<Map.Entry<ResourceKey, Level>>> group : BrushMeasure.readGroups(data,
                                                                                                              resources)
                                                                                                  .entrySet())
        {
            final Learnt learnt = learn(resources, group.getKey(), group.getValue());
            measures.add(measure(learnt));
            if (pictures != null && BrushMeasure.SWAMP.equals(group.getKey()))
            {
                writePictures(resources, learnt, pictures);
            }
        }
        return measures;
    }

    /**
     * Learn the columns of a tileset.
     * 
     * @param resources The resources.
     * @param tileset The tileset.
     * @param levels The levels of the tileset.
     * @return The columns learnt and the most frequent value.
     */
    static Learnt learn(Resources resources, ResourceKey tileset, List<Map.Entry<ResourceKey, Level>> levels)
    {
        try (LevelBrush brush = new LevelBrush(resources))
        {
            final List<TileLayer> layers = new ArrayList<>();
            for (final Map.Entry<ResourceKey, Level> level : levels)
            {
                brush.learn(level.getValue());
                layers.add(BrushMeasure.ground(level.getValue()));
            }
            return new Learnt(tileset,
                              LineSet.learn(brush.getAdjacency(tileset), BrushMeasure.mostFrequent(levels), layers),
                              BrushMeasure.mostFrequent(levels));
        }
    }

    /**
     * Measure the line tool on one tileset.
     * 
     * @param learnt The columns learnt.
     * @return The measure.
     */
    static Measure measure(Learnt learnt)
    {
        final LineSet set = learnt.set();
        if (set.getFills().isEmpty())
        {
            return new Measure(learnt.tileset(), LineSet.NONE, null, null, null, null);
        }
        final int fill = set.getFills().get(0).intValue();
        final LineCut cut = LineCut.cut(set, fill);
        final Random random = new Random(SEED);
        final List<Line> lines = new ArrayList<>();
        for (int i = 0; i < LINES; i++)
        {
            lines.add(walk(set, fill, null, random));
        }
        final Tally before = new Tally();
        final Tally same = new Tally();
        for (int i = 0; i < lines.size(); i++)
        {
            before.add(draw(set, fill, learnt.sky(), lines.get(i), SEED + i));
            if (cut.allows(set.columns(lines.get(i))))
            {
                same.add(draw(cut.getKept(), fill, learnt.sky(), lines.get(i), SEED + i));
            }
        }
        final Tally after = new Tally();
        for (int i = 0; i < LINES; i++)
        {
            final Line line = walk(cut.getKept(), fill, cut, random);
            if (line != null)
            {
                after.add(draw(cut.getKept(), fill, learnt.sky(), line, SEED + i));
            }
        }
        final Columns columns = new Columns(set.getSeen(fill),
                                            set.getStackCount(fill, LineSet.Part.LINE),
                                            cut.getKept().getStackCount(fill, LineSet.Part.LINE),
                                            set.getKinds(fill).size(),
                                            cut.getJoinsBefore(),
                                            cut.getJoins().size());
        return new Measure(learnt.tileset(), fill, columns, before.outcome(), same.outcome(), after.outcome());
    }

    /**
     * Draw a line on a blank grid.
     * 
     * @param set The columns.
     * @param fill The fill.
     * @param sky The value of the grid.
     * @param line The line.
     * @param seed The seed.
     * @return The line drawn.
     */
    private static LineBrush.Drawn draw(LineSet set, int fill, int sky, Line line, long seed)
    {
        final int width = MARGIN + MAX_COLUMNS + MOST_FLOOR + MARGIN;
        final int height = LineSet.MAX_LENGTH + 2 * RISE + ABOVE;
        return LineBrush.draw(set, fill, LineBrush.Grid.filled(width, height, sky), line, 0, seed);
    }

    /**
     * Draw a random line by a walk of segments.
     * 
     * @param set The columns.
     * @param fill The fill.
     * @param cut The cut the line must keep to, {@code null} for none.
     * @param random The random source.
     * @return The line, {@code null} if the cut allows no first segment.
     */
    static Line walk(LineSet set, int fill, LineCut cut, Random random)
    {
        final List<Integer> slopes = slopes(set, fill);
        final int target = MIN_COLUMNS + random.nextInt(MAX_COLUMNS - MIN_COLUMNS + 1);
        final int base = LineSet.MAX_LENGTH + RISE;
        final List<Line.Point> points = new ArrayList<>();
        points.add(new Line.Point(MARGIN, base));
        boolean going = true;
        while (going && points.get(points.size() - 1).tx() - MARGIN < target)
        {
            going = false;
            for (int i = 0; i < TRIES && !going; i++)
            {
                final Line.Point next = segment(points.get(points.size() - 1), slopes, random);
                if (Math.abs(next.height() - base) > RISE)
                {
                    continue;
                }
                points.add(next);
                if (cut == null || cut.allows(set.columns(new Line(points))))
                {
                    going = true;
                }
                else
                {
                    points.remove(points.size() - 1);
                }
            }
        }
        if (points.size() < 2)
        {
            return null;
        }
        return new Line(points);
    }

    /**
     * Draw a segment.
     * 
     * @param from The point it starts from.
     * @param slopes The slopes, in half cells per column.
     * @param random The random source.
     * @return The point it ends on.
     */
    private static Line.Point segment(Line.Point from, List<Integer> slopes, Random random)
    {
        final int slope;
        if (slopes.isEmpty() || random.nextBoolean())
        {
            slope = 0;
        }
        else
        {
            slope = slopes.get(random.nextInt(slopes.size())).intValue();
        }
        if (slope == 0)
        {
            return new Line.Point(from.tx() + 1 + random.nextInt(MOST_FLOOR), from.height());
        }
        final int steps = 1 + random.nextInt(MOST_STEPS);
        final int width = slope % Line.HALVES == 0 ? steps : steps * Line.HALVES;
        return new Line.Point(from.tx() + width, from.height() + slope * width / Line.HALVES);
    }

    /**
     * Get the slopes a line can have: those whose columns have columns learnt.
     * 
     * @param set The columns.
     * @param fill The fill.
     * @return The slopes, in half cells per column, flat excluded.
     */
    static List<Integer> slopes(LineSet set, int fill)
    {
        final List<Integer> slopes = new ArrayList<>();
        final int height = LineSet.MAX_LENGTH + RISE;
        for (int slope = -MOST_SLOPE; slope <= MOST_SLOPE; slope++)
        {
            if (slope != 0 && set.columns(Line.of(0, height, Line.HALVES, height + slope))
                                 .stream()
                                 .allMatch(column -> hasColumns(set, fill, column)))
            {
                slopes.add(Integer.valueOf(slope));
            }
        }
        return slopes;
    }

    /**
     * Tell if a column of a line has columns learnt.
     * 
     * @param set The columns.
     * @param fill The fill.
     * @param column The column.
     * @return {@code true} if its kind has columns.
     */
    private static boolean hasColumns(LineSet set, int fill, LineSet.Column column)
    {
        return column.kind() != null
               && !set.getStacks(new LineSet.Group(fill, column.kind(), LineSet.Part.LINE)).isEmpty();
    }

    /**
     * Write the pictures of the line of the swamp, one per fill of the two most frequent: the line drawn before the
     * cut on the left, a floor of the same width after the cut on the right (before the cut if the cut does not allow
     * it).
     * 
     * @param resources The resources.
     * @param learnt The columns learnt.
     * @param folder The folder.
     * @throws IOException If a picture cannot be written.
     */
    private static void writePictures(Resources resources, Learnt learnt, File folder) throws IOException
    {
        final LineSet set = learnt.set();
        final List<Integer> fills = set.getFills();
        for (int i = 0; i < Math.min(PICTURE_FILLS, fills.size()); i++)
        {
            final int fill = fills.get(i).intValue();
            final LineBrush.Grid grid = LineBrush.Grid.filled(PICTURE_WIDTH, PICTURE_HEIGHT, learnt.sky());
            final LineBrush.Drawn before = LineBrush.draw(set, fill, grid, PICTURE, 0, SEED);
            final LineCut cut = LineCut.cut(set, fill);
            final LineSet kept = cut.allows(set.columns(PICTURE_FLAT)) ? cut.getKept() : set;
            final LineBrush.Drawn after = LineBrush.draw(kept, fill, grid, PICTURE_FLAT, 0, SEED);
            BrushPictures.writePair(resources,
                                    learnt.tileset(),
                                    PICTURE_WIDTH,
                                    ZOOM,
                                    List.of(half(before), half(after)),
                                    new BrushPictures.Colors(REPORTED_COLOR, REPORTED_COLOR, GAP_COLOR, GAP),
                                    new File(folder, "swamp-line-" + (i + 1) + ".png"));
        }
    }

    /**
     * Get the half of a picture of a line drawn.
     * 
     * @param drawn The line drawn.
     * @return The half.
     */
    private static BrushPictures.Half half(LineBrush.Drawn drawn)
    {
        final LineBrush.Grid after = drawn.getAfter();
        final boolean[] reported = new boolean[after.getWidth() * after.getHeight()];
        for (int ty = 0; ty < after.getHeight(); ty++)
        {
            for (int tx = 0; tx < after.getWidth(); tx++)
            {
                reported[ty * after.getWidth() + tx] = drawn.isReported(tx, ty);
            }
        }
        return new BrushPictures.Half(after.getValues(), reported);
    }

    /**
     * Get the table of the measures, as docs/editor.md gives it.
     * 
     * @param measures The measures.
     * @return The lines of the table, Markdown.
     */
    public static String table(Iterable<Measure> measures)
    {
        final StringBuilder table = new StringBuilder();
        table.append("| Tiles | Fill | Columns seen | Distinct | Kept | Kinds | Joins kept |")
             .append(" Solved before | Lines kept | Solved after, same lines | Solved after, new lines |\n")
             .append("|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (final Measure measure : measures)
        {
            final String tileset = measure.tileset().path();
            table.append("| ").append(tileset.substring(tileset.lastIndexOf(SLASH) + 1).replace(".json", ""));
            if (measure.columns() == null)
            {
                table.append(" | - | 0 | - | - | - | - | - | - | - | - |\n");
                continue;
            }
            final Columns columns = measure.columns();
            table.append(CELL)
                 .append(TileClasses.tileOf(measure.fill()))
                 .append(CELL)
                 .append(columns.seen())
                 .append(CELL)
                 .append(columns.distinct())
                 .append(CELL)
                 .append(columns.kept())
                 .append(CELL)
                 .append(columns.kinds())
                 .append(CELL)
                 .append(columns.joinsAfter())
                 .append(OF)
                 .append(columns.joinsBefore())
                 .append(CELL)
                 .append(solved(measure.before()))
                 .append(CELL)
                 .append(measure.same().lines())
                 .append(OF)
                 .append(measure.before().lines())
                 .append(CELL)
                 .append(solved(measure.same()))
                 .append(CELL)
                 .append(solved(measure.after()))
                 .append(" |\n");
        }
        return table.toString();
    }

    /**
     * Get the share of the drawn cells solved, in percent with one decimal, and the count of cells.
     * 
     * @param outcome The outcome.
     * @return The share.
     */
    private static String solved(Outcome outcome)
    {
        if (outcome.drawn() == 0)
        {
            return "-";
        }
        return String.format(Locale.ROOT,
                             "%.1f %% (%d)",
                             Double.valueOf((outcome.drawn() - outcome.reported()) * PERCENT / outcome.drawn()),
                             Integer.valueOf(outcome.drawn()));
    }

    /**
     * Create the measure.
     */
    private LineMeasure()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * The columns learnt of a tileset.
     * 
     * @param tileset The tileset.
     * @param set The columns.
     * @param sky The most frequent value of its maps.
     */
    record Learnt(ResourceKey tileset, LineSet set, int sky)
    {
        // Value.
    }

    /**
     * The columns of a fill and their cut.
     * 
     * @param seen The columns seen in the maps.
     * @param distinct The distinct columns.
     * @param kept The distinct columns kept by the cut.
     * @param kinds The kinds.
     * @param joinsBefore The joins of kinds before the cut.
     * @param joinsAfter The joins kept.
     */
    public record Columns(int seen, int distinct, int kept, int kinds, int joinsBefore, int joinsAfter)
    {
        // Value.
    }

    /**
     * The outcome of lines drawn.
     * 
     * @param lines The lines.
     * @param drawn The drawn cells.
     * @param reported The drawn cells reported.
     */
    public record Outcome(int lines, int drawn, int reported)
    {
        // Value.
    }

    /**
     * The measure of a tileset.
     * 
     * @param tileset The tileset.
     * @param fill The fill, {@link LineSet#NONE} for none.
     * @param columns The columns, {@code null} for a tileset without line.
     * @param before The lines before the cut.
     * @param same The same lines after the cut, those it allows.
     * @param after New lines after the cut.
     */
    public record Measure(ResourceKey tileset, int fill, Columns columns, Outcome before, Outcome same, Outcome after)
    {
        // Value.
    }

    /**
     * The sum of lines drawn.
     */
    private static final class Tally
    {
        /** Lines. */
        private int lines;
        /** Cells drawn. */
        private int drawn;
        /** Cells reported. */
        private int reported;

        /**
         * Create the sum.
         */
        Tally()
        {
            super();
        }

        /**
         * Add a line.
         * 
         * @param line The line drawn.
         */
        void add(LineBrush.Drawn line)
        {
            lines++;
            drawn += line.getDrawn();
            reported += line.getReported();
        }

        /**
         * Get the outcome.
         * 
         * @return The outcome.
         */
        Outcome outcome()
        {
            return new Outcome(lines, drawn, reported);
        }
    }
}
