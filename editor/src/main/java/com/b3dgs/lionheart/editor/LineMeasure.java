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
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.logging.Logger;

import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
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
 * game/src/main/resources [<pictures folder>]} from the root: it prints the tables of docs/editor.md (the pairs seen
 * only, then the pairs judged by the edges with the joins of kinds kept and the choice of the threshold, batch F9) and
 * writes the pictures of a line of the swamp, before and after the cut, one per fill of its two most frequent, for
 * each judge.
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
    /**
     * The line of the pictures of the edges after their cut (batch F9): {@link #PICTURE} with gentle slopes only (a
     * floor, two gentle slopes up, two gentle slopes down).
     */
    public static final Line PICTURE_EDGES = Line.of(1, 14, 6, 14, 10, 16, 14, 16, 18, 18, 22, 18, 26, 16, 30, 14,
                                                     34, 14);
    /** Shares of the seen joins measured for the threshold of the swamp (batch F9). */
    static final double[] SWEEP =
    {
        0.90, 0.95, 0.96, 0.97, 0.99
    };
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
    /** Colour of a cell joined by edges only (batch F9). */
    private static final int JOINED_COLOR = 0xFFFFFF00;
    /** Colour between the two halves of a picture. */
    private static final int GAP_COLOR = 0xFF000000;
    /** Pixels between the two halves of a picture. */
    private static final int GAP = 8;
    /** Separator of the cells of a table. */
    private static final String CELL = " | ";
    /** Start of a row of a table. */
    private static final String ROW_START = "| ";
    /** End of a row of a table. */
    private static final String ROW_END = " |\n";
    /** Rule under the header of a table of 11 columns. */
    private static final String RULE = "|---|---|---|---|---|---|---|---|---|---|---|\n";
    /** Start of a count of pairs seen. */
    private static final String SEEN = " (seen ";
    /** Extension of the pictures. */
    private static final String PNG = ".png";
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
            out.println();
            final List<Measure> edges = measure(data, pictures, Joins.EDGES);
            out.print(tableEdges(edges));
            out.println();
            out.print(joins(edges));
            out.println();
            out.print(sweepTable(data, SWEEP));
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
        return measure(data, pictures, Joins.SEEN);
    }

    /**
     * Measure the line tool on every tileset of the original maps, its pairs judged as given.
     * 
     * @param data The data folder of the game.
     * @param pictures The folder of the pictures of the swamp, {@code null} for none.
     * @param joins The judge of the pairs.
     * @return The measures, one per tileset, in the order of their first map.
     * @throws IOException If a file cannot be read or a picture written.
     */
    public static List<Measure> measure(File data, File pictures, Joins joins) throws IOException
    {
        final Resources resources = new Resources(new FileProvider(data));
        final List<Measure> measures = new ArrayList<>();
        for (final Map.Entry<ResourceKey, List<Map.Entry<ResourceKey, Level>>> group : BrushMeasure.readGroups(data,
                                                                                                              resources)
                                                                                                  .entrySet())
        {
            final Learnt learnt = learn(resources, group.getKey(), group.getValue());
            measures.add(measure(learnt, joins));
            if (pictures != null && BrushMeasure.SWAMP.equals(group.getKey()))
            {
                if (joins == Joins.SEEN)
                {
                    writePictures(resources, learnt, pictures);
                }
                else
                {
                    writePicturesEdges(resources, learnt, pictures);
                }
            }
        }
        return measures;
    }

    /**
     * Measure the swamp judged by the edges for several shares of the seen joins accepted by the threshold (batch F9).
     * 
     * @param data The data folder of the game.
     * @param quantiles The shares.
     * @return The rows of the table of the edges, the share first, then the joins of kinds kept.
     * @throws IOException If a file cannot be read.
     */
    static String sweepTable(File data, double... quantiles) throws IOException
    {
        final Resources resources = new Resources(new FileProvider(data));
        final Learnt learnt = learn(resources,
                                    BrushMeasure.SWAMP,
                                    BrushMeasure.readGroups(data, resources).get(BrushMeasure.SWAMP));
        final StringBuilder text = new StringBuilder();
        for (final double quantile : quantiles)
        {
            final LineEdges edges = LineEdges.read(resources, learnt.tileset(), learnt.adjacency(), quantile);
            final Measure measure = measure(new Learnt(learnt.tileset(),
                                                       learnt.set(),
                                                       learnt.sky(),
                                                       edges,
                                                       learnt.adjacency()),
                                            Joins.EDGES);
            final String rows = tableEdges(List.of(measure));
            text.append(String.format(Locale.ROOT, "| %.2f ", Double.valueOf(quantile)))
                .append(rows, rows.lastIndexOf("\n", rows.length() - 2) + 1, rows.length())
                .append(joins(List.of(measure)));
        }
        return text.toString();
    }

    /**
     * Learn the columns of a tileset.
     * 
     * @param resources The resources.
     * @param tileset The tileset.
     * @param levels The levels of the tileset.
     * @return The columns learnt, the most frequent value and the edges of the tiles.
     * @throws IOException If the picture of the tileset cannot be read.
     */
    static Learnt learn(Resources resources, ResourceKey tileset, List<Map.Entry<ResourceKey, Level>> levels)
            throws IOException
    {
        try (LevelBrush brush = new LevelBrush(resources))
        {
            final List<TileLayer> layers = new ArrayList<>();
            for (final Map.Entry<ResourceKey, Level> level : levels)
            {
                brush.learn(level.getValue());
                layers.add(BrushMeasure.ground(level.getValue()));
            }
            final TileAdjacency adjacency = brush.getAdjacency(tileset);
            return new Learnt(tileset,
                              LineSet.learn(adjacency, BrushMeasure.mostFrequent(levels), layers),
                              BrushMeasure.mostFrequent(levels),
                              LineEdges.read(resources, tileset, adjacency, LineEdges.QUANTILE),
                              adjacency);
        }
    }

    /**
     * Measure the line tool on one tileset.
     * 
     * @param learnt The columns learnt.
     * @param joins The judge of the pairs.
     * @return The measure.
     */
    static Measure measure(Learnt learnt, Joins joins)
    {
        final LineSet set = learnt.set(joins);
        final Edges edges = joins == Joins.EDGES ? edges(learnt) : null;
        if (set.getFills().isEmpty())
        {
            return new Measure(learnt.tileset(), LineSet.NONE, null, null, null, null, edges, List.of());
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
        return new Measure(learnt.tileset(),
                           fill,
                           columns,
                           before.outcome(),
                           same.outcome(),
                           after.outcome(),
                           edges,
                           cut.getJoins());
    }

    /**
     * Get the thresholds of the edges of a tileset and count the pairs they accept that were not seen.
     * 
     * @param learnt The columns learnt.
     * @return The edges measured.
     */
    private static Edges edges(Learnt learnt)
    {
        final LineEdges edges = learnt.edges();
        final TileAdjacency adjacency = learnt.adjacency();
        final int[] counts =
        {
            countByEdges(edges, adjacency, TileAdjacency.HORIZONTAL),
            countByEdges(edges, adjacency, TileAdjacency.VERTICAL)
        };
        return new Edges(edges.getThreshold(TileAdjacency.HORIZONTAL),
                         edges.getThreshold(TileAdjacency.VERTICAL),
                         adjacency.getPairs(TileAdjacency.HORIZONTAL),
                         counts[0],
                         adjacency.getPairs(TileAdjacency.VERTICAL),
                         counts[1]);
    }

    /**
     * Count the pairs of the values seen in a direction that were not seen but are accepted by the edges.
     * 
     * @param edges The edges.
     * @param adjacency The pairs seen.
     * @param direction The direction.
     * @return The count.
     */
    private static int countByEdges(LineEdges edges, TileAdjacency adjacency, int direction)
    {
        final SortedSet<Integer> values = new TreeSet<>();
        for (int i = 0; i < adjacency.getPairs(direction); i++)
        {
            values.add(Integer.valueOf(adjacency.getPairFirst(direction, i)));
            values.add(Integer.valueOf(adjacency.getPairSecond(direction, i)));
        }
        final double threshold = edges.getThreshold(direction);
        int count = 0;
        for (final Integer first : values)
        {
            for (final Integer second : values)
            {
                if (adjacency.getCount(direction, first.intValue(), second.intValue()) == 0
                    && edges.distance(direction, first.intValue(), second.intValue()) <= threshold)
                {
                    count++;
                }
            }
        }
        return count;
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
    private static LineDrawn draw(LineSet set, int fill, int sky, Line line, long seed)
    {
        final int width = MARGIN + MAX_COLUMNS + MOST_FLOOR + MARGIN;
        final int height = LineSet.MAX_LENGTH + 2 * RISE + ABOVE;
        return LineBrush.draw(set, fill, LineGrid.filled(width, height, sky), line, 0, seed);
    }

    /**
     * Draw random lines by walks of segments, from one seed.
     * 
     * @param set The columns.
     * @param fill The fill.
     * @param cut The cut the lines must keep to, {@code null} for none.
     * @param seed The seed of the walks.
     * @param count The lines.
     * @return The lines, {@code null} for a line whose first segment the cut does not allow.
     */
    static List<Line> walks(LineSet set, int fill, LineCut cut, long seed, int count)
    {
        final Random random = new Random(seed);
        final List<Line> lines = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            lines.add(walk(set, fill, cut, random));
        }
        return lines;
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
            final LineGrid grid = LineGrid.filled(PICTURE_WIDTH, PICTURE_HEIGHT, learnt.sky());
            final LineDrawn before = LineBrush.draw(set, fill, grid, PICTURE, 0, SEED);
            final LineCut cut = LineCut.cut(set, fill);
            final LineSet kept = cut.allows(set.columns(PICTURE_FLAT)) ? cut.getKept() : set;
            final LineDrawn after = LineBrush.draw(kept, fill, grid, PICTURE_FLAT, 0, SEED);
            BrushPictures.writePair(resources,
                                    learnt.tileset(),
                                    PICTURE_WIDTH,
                                    ZOOM,
                                    List.of(half(before), half(after)),
                                    new BrushPictures.Colors(REPORTED_COLOR, REPORTED_COLOR, GAP_COLOR, GAP),
                                    new File(folder, "swamp-line-" + (i + 1) + PNG));
        }
    }

    /**
     * Write the pictures of the line of the swamp judged by the edges, one per fill of the two most frequent (batch
     * F9): the line drawn before the cut on the left, on the right the first of {@link #PICTURE},
     * {@link #PICTURE_EDGES} and {@link #PICTURE_FLAT} the cut of the edges allows, else {@link #PICTURE_EDGES} before
     * the cut; the cells joined by edges only framed in yellow, the cells reported in red.
     * 
     * @param resources The resources.
     * @param learnt The columns learnt.
     * @param folder The folder.
     * @throws IOException If a picture cannot be written.
     */
    private static void writePicturesEdges(Resources resources, Learnt learnt, File folder) throws IOException
    {
        final LineSet set = learnt.set(Joins.EDGES);
        final List<Integer> fills = set.getFills();
        for (int i = 0; i < Math.min(PICTURE_FILLS, fills.size()); i++)
        {
            final int fill = fills.get(i).intValue();
            final LineGrid grid = LineGrid.filled(PICTURE_WIDTH, PICTURE_HEIGHT, learnt.sky());
            final LineDrawn before = LineBrush.draw(set, fill, grid, PICTURE, 0, SEED);
            final LineCut cut = LineCut.cut(set, fill);
            LineDrawn after = null;
            for (final Line line : List.of(PICTURE, PICTURE_EDGES, PICTURE_FLAT))
            {
                if (after == null && cut.allows(set.columns(line)))
                {
                    after = LineBrush.draw(cut.getKept(), fill, grid, line, 0, SEED);
                }
            }
            if (after == null)
            {
                after = LineBrush.draw(set, fill, grid, PICTURE_EDGES, 0, SEED);
            }
            BrushPictures.writePair(resources,
                                    learnt.tileset(),
                                    PICTURE_WIDTH,
                                    ZOOM,
                                    List.of(half(before), half(after)),
                                    new BrushPictures.Colors(JOINED_COLOR, REPORTED_COLOR, GAP_COLOR, GAP),
                                    new File(folder, "swamp-line-edges-" + (i + 1) + PNG));
        }
    }

    /**
     * Get the half of a picture of a line drawn.
     * 
     * @param drawn The line drawn.
     * @return The half.
     */
    private static BrushPictures.Half half(LineDrawn drawn)
    {
        final LineGrid after = drawn.getAfter();
        final boolean[] reported = new boolean[after.width() * after.height()];
        final boolean[] joined = new boolean[reported.length];
        for (int ty = 0; ty < after.height(); ty++)
        {
            for (int tx = 0; tx < after.width(); tx++)
            {
                reported[ty * after.width() + tx] = drawn.isReported(tx, ty);
                joined[ty * after.width() + tx] = drawn.isJoinedByEdges(tx, ty);
            }
        }
        return new BrushPictures.Half(after.values(), reported, joined);
    }

    /**
     * Get the table of the measures judged by the edges, as docs/editor.md gives it (batch F9).
     * 
     * @param measures The measures, {@link Joins#EDGES}.
     * @return The lines of the table, Markdown.
     */
    public static String tableEdges(Iterable<Measure> measures)
    {
        final StringBuilder table = new StringBuilder();
        table.append("| Tiles | Threshold side, over | Pairs by edges only, side | Pairs by edges only, over |")
             .append(" Kept | Joins kept | Solved before | Lines kept | Solved after, same lines |")
             .append(" Solved after, new lines | Cells by edges only, new lines |\n")
             .append(RULE);
        for (final Measure measure : measures)
        {
            table.append(ROW_START).append(shortName(measure.tileset()));
            final Edges edges = measure.edges();
            table.append(CELL)
                 .append(String.format(Locale.ROOT, "%.3f, %.3f", Double.valueOf(edges.horizontal()),
                                       Double.valueOf(edges.vertical())))
                 .append(CELL)
                 .append(edges.edgesHorizontal())
                 .append(SEEN)
                 .append(edges.seenHorizontal())
                 .append(')')
                 .append(CELL)
                 .append(edges.edgesVertical())
                 .append(SEEN)
                 .append(edges.seenVertical())
                 .append(')');
            if (measure.columns() == null)
            {
                table.append(" | - | - | - | - | - | - | - |\n");
                continue;
            }
            final Columns columns = measure.columns();
            table.append(CELL)
                 .append(columns.kept())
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
                 .append(CELL)
                 .append(joined(measure.after()))
                 .append(ROW_END);
        }
        return table.toString();
    }

    /**
     * Get the joins of kinds kept by the cut of each tileset, named (batch F9).
     * 
     * @param measures The measures.
     * @return One line per tileset with a line.
     */
    public static String joins(Iterable<Measure> measures)
    {
        final StringBuilder text = new StringBuilder();
        for (final Measure measure : measures)
        {
            if (measure.columns() == null)
            {
                continue;
            }
            text.append("- ").append(shortName(measure.tileset())).append(':');
            for (final List<LineSet.Kind> join : measure.joins())
            {
                text.append(' ').append(name(join.get(0))).append(" > ").append(name(join.get(1))).append(';');
            }
            text.append('\n');
        }
        return text.toString();
    }

    /**
     * Get the name of a kind: {@code floor}, or {@code up} or {@code down} with its rows per column, the half of a
     * slope of two columns per row {@code a} for the one that starts on a whole cell, {@code b} for the other.
     * 
     * @param kind The kind.
     * @return The name.
     */
    public static String name(LineSet.Kind kind)
    {
        final int rise = kind.right() - kind.left();
        if (rise == 0)
        {
            return "floor";
        }
        final StringBuilder name = new StringBuilder(rise > 0 ? "up " : "down ");
        final int halves = Math.abs(rise);
        if (halves < Line.HALVES)
        {
            name.append("1:").append(Line.HALVES / halves).append(kind.left() % Line.HALVES == 0 ? " a" : " b");
        }
        else
        {
            name.append(halves / Line.HALVES).append(":1");
        }
        return name.toString();
    }

    /**
     * Get the share of the drawn cells joined by edges only.
     * 
     * @param outcome The outcome.
     * @return The share, {@code -} for no cell.
     */
    private static String joined(Outcome outcome)
    {
        return share(outcome, outcome.joined(), outcome.joined());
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
             .append(RULE);
        for (final Measure measure : measures)
        {
            table.append(ROW_START).append(shortName(measure.tileset()));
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
                 .append(ROW_END);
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
        return share(outcome, outcome.drawn() - outcome.reported(), outcome.drawn());
    }

    /**
     * Get a share of the drawn cells.
     * 
     * @param outcome The outcome.
     * @param part The cells of the share.
     * @param shown The count shown after the share.
     * @return The share, {@code -} for no cell.
     */
    private static String share(Outcome outcome, int part, int shown)
    {
        if (outcome.drawn() == 0)
        {
            return "-";
        }
        return String.format(Locale.ROOT,
                             "%.1f %% (%d)",
                             Double.valueOf(part * PERCENT / outcome.drawn()),
                             Integer.valueOf(shown));
    }

    /**
     * Get the short name of a tileset: its file name without extension.
     * 
     * @param tileset The tileset.
     * @return The name.
     */
    private static String shortName(ResourceKey tileset)
    {
        final String path = tileset.path();
        return path.substring(path.lastIndexOf(SLASH) + 1).replace(".json", "");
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
     * @param edges The edges of its tiles.
     * @param adjacency The pairs seen in its maps.
     */
    record Learnt(ResourceKey tileset, LineSet set, int sky, LineEdges edges, TileAdjacency adjacency)
    {
        /**
         * Get the columns judged as given.
         * 
         * @param joins The judge of the pairs.
         * @return The columns.
         */
        LineSet set(Joins joins)
        {
            return joins == Joins.EDGES ? set.withEdges(edges) : set;
        }
    }

    /**
     * The judge of the pairs of the line tool (batch F9).
     */
    public enum Joins
    {
        /** A pair fits when it was seen in the maps (batch F6). */
        SEEN,
        /**
         * A pair fits when it was seen or when the pixels of its touching edges agree ({@link LineEdges}), the default
         * since batch F9: it keeps the gentle slopes of the swamp.
         */
        EDGES;

        /** The judge of the tool. */
        public static final Joins DEFAULT = EDGES;
    }

    /**
     * The edges of a tileset (batch F9).
     * 
     * @param horizontal The threshold of the pairs side by side.
     * @param vertical The threshold of the pairs one over the other.
     * @param seenHorizontal The distinct pairs side by side seen.
     * @param edgesHorizontal The pairs side by side of the values seen accepted by edges only.
     * @param seenVertical The distinct pairs one over the other seen.
     * @param edgesVertical The pairs one over the other of the values seen accepted by edges only.
     */
    public record Edges(double horizontal,
                        double vertical,
                        int seenHorizontal,
                        int edgesHorizontal,
                        int seenVertical,
                        int edgesVertical)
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
     * @param joined The drawn cells joined by edges only.
     */
    public record Outcome(int lines, int drawn, int reported, int joined)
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
     * @param edges The edges, {@code null} for the pairs seen only.
     * @param joins The joins of kinds kept by the cut, left then right.
     */
    public record Measure(ResourceKey tileset,
                          int fill,
                          Columns columns,
                          Outcome before,
                          Outcome same,
                          Outcome after,
                          Edges edges,
                          List<List<LineSet.Kind>> joins)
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
        /** Cells joined by edges only. */
        private int joined;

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
        void add(LineDrawn line)
        {
            lines++;
            drawn += line.getDrawn();
            reported += line.getReported();
            joined += line.getJoinedByEdges();
        }

        /**
         * Get the outcome.
         * 
         * @return The outcome.
         */
        Outcome outcome()
        {
            return new Outcome(lines, drawn, reported, joined);
        }
    }
}
