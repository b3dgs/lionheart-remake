import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import javax.imageio.ImageIO;

/**
 * Draws a new world, "desert", with the shapes, the layers and the colour lists of world 1 (swamp) and world 4 (lava), in three
 * themes: dusk, day, dawn. See themes/desert/README.md.
 * <pre>
 * java tools/Desert.java build          writes themes/desert
 * java tools/Desert.java verify         draws again, compares, checks the limits
 * java tools/Desert.java frames folder  writes the pictures of the video
 * java tools/Desert.java boss-frames folder  writes the pictures of the video of the boss
 * </pre>
 * Everything is drawn by this program. Only the hero and the panel of the previews come from the original.
 */
public final class Desert
{
    static final Path FOLDER = Path.of("themes/desert");
    static Path out = FOLDER;
    static final Path ORIGINAL = Path.of("decoded/assets");
    /** Period of the textures of the ground: pieces of this width join. */
    static final int PERIOD = 192;
    static final int VIEW_W = 426;
    static final int VIEW_H = 240;
    /** Surface of the quicksand: 48 lines above the bottom of the map, as the water of the swamp. */
    static final int SAND = 48;
    /** A layer repeats every 256 pixels and its picture holds three periods: enough for a view of 426. */
    static final int LAYER_P = 256;
    static final int LAYER_W = 3 * LAYER_P;
    static final int CLOUDS_H = 128;
    static final int FAR_H = 51;
    static final int NEAR_H = 13;
    static final int PLAIN_H = 128;
    /** Lines of the lists above the top of the mountains, as in world 1. */
    static final int ABOVE = 160;
    static final int SKY_ENTRIES = ABOVE + FAR_H + NEAR_H + PLAIN_H;
    static final int BCK_ENTRIES = 32 + SKY_ENTRIES;

    public static void main(String[] args) throws IOException
    {
        final Scene scene = new Scene();
        if ("build".equals(args[0]))
        {
            scene.write();
        }
        else if ("verify".equals(args[0]))
        {
            verify(scene);
        }
        else if ("frames".equals(args[0]))
        {
            scene.frames(Path.of(args[1]));
        }
        else if ("boss-frames".equals(args[0]))
        {
            scene.bossFrames(Path.of(args[1]));
        }
        else
        {
            throw new IllegalArgumentException(args[0]);
        }
    }

    /** Same pictures and lists as in the folder, the limits of world 1, and stages that are what their tiles say. */
    static void verify(Scene scene) throws IOException
    {
        final List<String> errors = new ArrayList<>();
        out = Files.createTempDirectory("desert");
        scene.write();
        final List<Path> files;
        try (var walk = Files.walk(out))
        {
            files = walk.filter(Files::isRegularFile).sorted().toList();
        }
        final List<String> names = new ArrayList<>();
        for (Path file : files)
        {
            final String name = out.relativize(file).toString().replace('\\', '/');
            names.add(name);
            final Path kept = FOLDER.resolve(name);
            if (!Files.exists(kept))
            {
                errors.add("missing " + name);
            }
            else if (name.endsWith(".png") ? !same(ImageIO.read(file.toFile()), ImageIO.read(kept.toFile()))
                                           : !Arrays.equals(Files.readAllBytes(file), Files.readAllBytes(kept)))
            {
                errors.add("different " + name);
            }
        }
        // Nothing old left in the folder
        try (var walk = Files.walk(FOLDER))
        {
            for (Path kept : walk.filter(Files::isRegularFile).toList())
            {
                final String name = FOLDER.relativize(kept).toString().replace('\\', '/');
                if (!names.contains(name) && !name.endsWith(".md") && !name.endsWith(".mp4"))
                {
                    errors.add("not written by the program: " + name);
                }
            }
        }
        // Colours of each picture, as the planes of the machine allow
        final Tileset set = scene.set;
        limit(errors, "tiles", set.tiles.size(), 2047);
        for (byte[] tile : set.tiles)
        {
            for (byte b : tile)
            {
                limit(errors, "tiles", b, 7);
            }
        }
        for (Map.Entry<String, List<Plane>> entry : scene.monsters.entrySet())
        {
            entry.getValue().forEach(plane -> limit(errors, entry.getKey(), most(plane), 7));
            limit(errors, entry.getKey() + " frames", entry.getValue().size(), 16);
            if (entry.getValue().get(0).w % 16 != 0)
            {
                errors.add(entry.getKey() + " width " + entry.getValue().get(0).w);
            }
        }
        for (Part part : scene.boss.parts.values())
        {
            limit(errors, "boss " + part.name() + " pictures", part.pictures().size(), 16);
            part.pictures().forEach(plane -> limit(errors, "boss " + part.name(), most(plane), 7));
            if (part.w() % 16 != 0 || part.h() % 16 != 0)
            {
                errors.add("boss " + part.name() + " size");
            }
        }
        limit(errors, "clouds", most(scene.clouds), 3);
        limit(errors, "far", most(scene.far), 7);
        limit(errors, "near", most(scene.near), 7);
        limit(errors, "plain", most(scene.plain), 3);
        limit(errors, "sun", most(scene.sun), 3);
        limit(errors, "moon", most(scene.moon), 3);
        scene.waves.forEach(plane -> limit(errors, "waves", most(plane), 3));
        scene.bubbles.forEach(plane -> limit(errors, "bubble", most(plane), 3));
        // The sky behind the mountains is never seen from their line 30 on: it holds the colours of the sun
        for (int x = 0; x < LAYER_W; x++)
        {
            for (int y = 30; y < FAR_H + NEAR_H; y++)
            {
                if ((y < FAR_H ? scene.far.get(x, y) : scene.near.get(x, y - FAR_H)) == 0)
                {
                    errors.add("hole in the mountains at " + x + " " + y);
                }
            }
        }
        for (int i = 0; i < LAYER_W * PLAIN_H; i++)
        {
            if (scene.plain.data[i] == 0)
            {
                errors.add("hole in the plain");
                break;
            }
        }
        // Layers repeat
        for (Plane layer : List.of(scene.clouds, scene.far, scene.near))
        {
            for (int i = 0; i < layer.w * layer.h; i++)
            {
                if (layer.data[i] != layer.data[i - i % layer.w + (i % layer.w + LAYER_P) % layer.w])
                {
                    errors.add("layer does not repeat");
                    break;
                }
            }
        }
        // Lists: one colour per entry, in turn, so at most one colour changes per line
        for (Theme theme : THEMES)
        {
            for (Stage stage : List.of(scene.first, scene.second, scene.arena))
            {
                final Lists lists = new Lists(theme, stage.h);
                for (int line = 1; line < stage.h; line++)
                {
                    int changes = 0;
                    for (int c = 1; c < 7; c++)
                    {
                        changes += lists.tiles[line][c] == lists.tiles[line - 1][c] ? 0 : 1;
                    }
                    limit(errors, theme.name + " tiles at line " + line, changes, 1);
                }
                for (int line = 1; line < SKY_ENTRIES; line++)
                {
                    int changes = 0;
                    for (int c = 1; c < 8; c++)
                    {
                        changes += lists.back[line][c] == lists.back[line - 1][c] ? 0 : 1;
                    }
                    limit(errors, theme.name + " background at line " + line, changes, line == ABOVE ? 7 : line == ABOVE + FAR_H + NEAR_H ? 3 : 1);
                }
            }
        }
        // The file of the tiles holds the set
        final BufferedImage sheet = ImageIO.read(out.resolve("tiles.png").toFile());
        final Plane all = new Plane(sheet.getWidth(), sheet.getHeight());
        for (int n = 0; n < set.tiles.size(); n++)
        {
            for (int i = 0; i < 256; i++)
            {
                all.set(n % 20 * 16 + i % 16, n / 20 * 16 + i / 16, set.tiles.get(n)[i]);
            }
        }
        if (!same(sheet, Scene.picture(all, scene.reference)))
        {
            errors.add("tiles.png is not the set");
        }
        final boolean[] shown = new boolean[set.tiles.size()];
        for (Stage stage : List.of(scene.first, scene.second, scene.arena, scene.catalogue))
        {
            final String name = stage.layout.name;
            // Built from the tiles, the stage is the picture drawn straight
            if (!Arrays.equals(stage.map.data, stage.direct.data))
            {
                int x = 0;
                while (stage.map.data[x] == stage.direct.data[x])
                {
                    x++;
                }
                errors.add(name + ": the tiles do not give the picture, first at " + x % stage.w + " " + x / stage.w);
            }
            // The file of the stage gives it back
            final List<String> rows = Files.readAllLines(out.resolve(name + ".tsv"));
            final List<String> bytes = Files.readAllLines(out.resolve(name + "-ground.tsv"));
            int other = 0;
            for (int r = 0; r < stage.layout.rows(); r++)
            {
                final String[] row = rows.get(r).split("\t");
                final String[] byteRow = bytes.get(r).split("\t");
                for (int c = 0; c < stage.layout.cols(); c++)
                {
                    final int n = Integer.parseInt(row[c]);
                    if (n != stage.cells[r][c] || Integer.parseInt(byteRow[c], 16) != stage.ground[r][c])
                    {
                        errors.add(name + ": file at " + c + " " + r);
                    }
                    if (stage == scene.catalogue)
                    {
                        shown[n] = true;
                    }
                    // Ground of the cell: the usual one of its tile, but for the walls at both ends of the map
                    if (stage.ground[r][c] != set.usual.get(n))
                    {
                        other++;
                        if (c != 0 && c != stage.layout.cols() - 1)
                        {
                            errors.add(name + ": ground that is not the one of the tile at " + c + " " + r);
                        }
                    }
                }
            }
            // The ground of the cells is the ground that is drawn
            for (int x = 0; x < stage.w; x++)
            {
                final int drawn = stage.surface(x);
                final int found = found(stage.ground, x, drawn < 0 ? 0 : drawn - 16);
                if (found != drawn)
                {
                    errors.add(name + ": ground at " + x + ": drawn " + drawn + ", cells " + found);
                }
                // The corners of a cliff and the ends of a floating stone are round: there the picture starts lower
                int first = Math.max(0, drawn - 4);
                while (drawn >= 0 && first < stage.h && stage.bare.get(x, first) == 0)
                {
                    first++;
                }
                if (drawn >= 0 && !stage.corner(x) && (first < drawn || first > drawn + 4))
                {
                    errors.add(name + ": surface at " + x + ": line " + drawn + ", picture " + first);
                }
            }
            // The objects stand on flat ground that does not hurt, with nothing solid above; a vulture flies in the open
            final List<Place> places = PLACES.getOrDefault(name, List.of());
            int ends = 0;
            for (Place place : places)
            {
                final String what = name + ": " + place.object() + " at " + place.x();
                final int col = place.x() / 16;
                final int row = place.y() / 16;
                ends += "start".equals(place.object()) ? 1 : "exit".equals(place.object()) || "boss".equals(place.object()) ? 100 : 0;
                if ("vulture".equals(place.object()))
                {
                    for (int c = col - 2; c <= col + 2; c++)
                    {
                        if (stage.ground[row][c] != 0 || stage.ground[row - 1][c] != 0 || stage.ground[row + 1][c] != 0)
                        {
                            errors.add(what + " does not fly in the open");
                        }
                    }
                    continue;
                }
                final int from = place.from() == 0 ? col : place.from() / 16;
                final int to = place.to() == 0 ? col : place.to() / 16;
                if (place.y() % 16 != 0 || from > col || to < col)
                {
                    errors.add(what + " is off the cells or out of its walk");
                }
                for (int c = from; c <= to; c++)
                {
                    if (stage.ground[row][c] != 0x20 || stage.ground[row - 1][c] != 0 || stage.ground[row - 2][c] != 0)
                    {
                        errors.add(what + ": no free flat ground in the column " + c);
                    }
                }
            }
            if (stage != scene.catalogue && ends != 101)
            {
                errors.add(name + ": one start and one end are wanted");
            }
            System.out.println(name + ": " + stage.layout.cols() + " x " + stage.layout.rows() + " cells, " + stage.stamps.size() + " pieces, " + places.size()
                               + " objects, " + other + " cells whose ground is not the usual one of the tile");
        }
        final BufferedImage loading = ImageIO.read(out.resolve("loading.png").toFile());
        final java.util.Set<Integer> inLoading = new java.util.HashSet<>();
        for (int i = 0; i < loading.getWidth() * loading.getHeight(); i++)
        {
            inLoading.add(loading.getRGB(i % loading.getWidth(), i / loading.getWidth()));
        }
        inLoading.remove(0xff000000);
        limit(errors, "loading picture, colours after the black", inLoading.size(), 31);
        // The fight of the video ends, and the ends of the table change nothing in it
        final Fight shown2 = new Fight(scene.boss, 400);
        double knows = 150;
        int steps = 0;
        while (steps < 3000 && !("die".equals(shown2.mode) && shown2.f >= 299))
        {
            knows = Scene.rehearsed(shown2, knows);
            shown2.step(knows, Scene.strikes(shown2) ? 60 : 0);
            steps++;
        }
        if (steps == 3000 || shown2.stopped != 0)
        {
            errors.add("fight of the video: " + steps + " steps, " + shown2.stopped + " walks cut short");
        }
        // Whatever the hero does, the hand of the boss finds the rock: 66 pixels in front of its feet
        final Land table = ARENA.lands().get(0);
        int cut = 0;
        for (int third = 0; third < 3; third++)
        {
            final Fight wild = new Fight(scene.boss, 400);
            wild.phase = third;
            double runs = 150;
            for (int i = 0; i < 20000; i++)
            {
                final int choice = (int) (hash(i / 40, third, 77) * 4);
                runs = clamp(choice == 0 ? 48 : choice == 1 ? 528 : wild.x + (choice == 2 ? -100 : 100), 48, 528);
                wild.step(runs, 0);
                if (wild.x < table.x0 + 66 || wild.x > table.x1 - 66)
                {
                    errors.add("boss at " + wild.x + " in the third " + third);
                    break;
                }
            }
            cut += wild.stopped;
        }
        System.out.println("fight of the video: " + steps + " steps; a hero who runs anywhere: " + cut + " walks cut short by the ends of the table");
        // The catalogue shows every tile
        for (int n = 1; n < shown.length; n++)
        {
            if (!shown[n])
            {
                errors.add("tile " + n + " (" + set.kinds.get(n).replace('\t', ' ').trim() + ") is not in the catalogue");
            }
        }
        for (Path file : files)
        {
            Files.delete(file);
        }
        errors.stream().limit(20).forEach(System.out::println);
        System.out.println(files.size() + " files, " + set.tiles.size() + " tiles, " + errors.size() + " errors");
        if (!errors.isEmpty())
        {
            System.exit(1);
        }
    }

    /** Line of the ground in a column of the map, searched as the game does: three cells downward. -1 for none. */
    static int found(int[][] cells, int x, int from)
    {
        for (int row = from >> 4; row < Math.min(cells.length, (from >> 4) + 3); row++)
        {
            final int height = height(cells[row][x >> 4] & 0x3f, x & 15);
            if (height >= 0)
            {
                return row * 16 + height;
            }
        }
        return -1;
    }

    /** Height of the ground in a cell, from its top: the table of formats/map.md. -1: no ground here. */
    static int height(int ground, int c)
    {
        final boolean left = (ground & 8) != 0;
        final boolean half = (ground & 0x20) != 0;
        return switch (ground & 3)
        {
            case 0 -> half ? 0 : -1;
            case 1 -> (left ? 7 - (c >> 1) : c >> 1) + (half ? 0 : 8);
            case 2 -> (left ? 15 - c : c) + (half ? 8 : 0);
            default -> half && (left ? c < 8 : c >= 8) ? -1 : left ? 14 - 2 * (c & 7) : 2 * (c & 7);
        };
    }

    static void check(boolean condition, String message)
    {
        if (!condition)
        {
            throw new IllegalStateException(message);
        }
    }

    private static void limit(List<String> errors, String name, int value, int max)
    {
        if (value > max)
        {
            errors.add(name + ": " + value + ", at most " + max);
        }
    }

    /** Highest colour number of a picture. */
    private static int most(Plane plane)
    {
        int max = 0;
        for (byte b : plane.data)
        {
            max = Math.max(max, b);
        }
        return max;
    }

    private static boolean same(BufferedImage a, BufferedImage b)
    {
        return a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight()
               && Arrays.equals(a.getRGB(0, 0, a.getWidth(), a.getHeight(), null, 0, a.getWidth()), b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth()));
    }

    // Noise
    static double hash(int x, int y, int seed)
    {
        int h = x * 374_761_393 + y * 668_265_263 + seed * 1_274_126_177;
        h = (h ^ h >>> 13) * 1_274_126_177;
        h ^= h >>> 16;
        return (h & 0xffffff) / (double) 0x1000000;
    }

    static double smooth(double t)
    {
        return t * t * (3 - 2 * t);
    }

    static double clamp(double v, double a, double b)
    {
        return Math.max(a, Math.min(b, v));
    }

    static double step(double a, double b, double x)
    {
        return smooth(clamp((x - a) / (b - a), 0, 1));
    }

    /** Value noise, 0 to 1. Repeats every "period" cells in x, 0 for never. */
    static double noise(double x, double y, int period, int seed)
    {
        final int ix = (int) Math.floor(x);
        final int iy = (int) Math.floor(y);
        final double fx = smooth(x - ix);
        final double fy = smooth(y - iy);
        final int a = period > 0 ? Math.floorMod(ix, period) : ix;
        final int b = period > 0 ? Math.floorMod(ix + 1, period) : ix + 1;
        final double top = hash(a, iy, seed) * (1 - fx) + hash(b, iy, seed) * fx;
        final double low = hash(a, iy + 1, seed) * (1 - fx) + hash(b, iy + 1, seed) * fx;
        return top * (1 - fy) + low * fy;
    }

    static double fbm(double x, double y, int period, int seed, int octaves)
    {
        double sum = 0;
        double size = 0;
        double amp = 1;
        for (int i = 0; i < octaves; i++)
        {
            sum += amp * noise(x * (1 << i), y * (1 << i), period << i, seed + i);
            size += amp;
            amp /= 2;
        }
        return sum / size;
    }

    // Painter

    interface Skin
    {
        /** Change of the light. t: along, 0 to 1. s: across, -1 to 1. */
        double bump(double t, double s, int x, int y);
    }

    static final Skin PLAIN = (t, s, x, y) -> 0.1 * (noise(x / 2.0, y / 2.0, 0, 5) - 0.5);

    /** Light and depth, made of round shapes. */
    static final class Pic
    {
        static final double[] SUN =
        {
            -0.52, -0.70, 0.49
        };
        final int w;
        final int h;
        final double[] z;
        final double[] v;

        Pic(int w, int h)
        {
            this.w = w;
            this.h = h;
            z = new double[w * h];
            v = new double[w * h];
            Arrays.fill(z, Double.NEGATIVE_INFINITY);
        }

        boolean on(int x, int y)
        {
            return x >= 0 && y >= 0 && x < w && y < h && z[y * w + x] != Double.NEGATIVE_INFINITY;
        }

        void dot(int x, int y, double depth, double value)
        {
            if (x >= 0 && y >= 0 && x < w && y < h && depth > z[y * w + x])
            {
                z[y * w + x] = depth;
                v[y * w + x] = value;
            }
        }

        static double light(double nx, double ny, double nz)
        {
            return 0.10 + 0.95 * Math.max(0, nx * SUN[0] + ny * SUN[1] + nz * SUN[2]);
        }

        /** Tapered limb, round. "tone" multiplies the light. */
        void limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, double tone, Skin skin)
        {
            final double dx = x1 - x0;
            final double dy = y1 - y0;
            final double len2 = Math.max(1e-6, dx * dx + dy * dy);
            final double len = Math.sqrt(len2);
            final double r = Math.max(r0, r1) + 1;
            for (int y = (int) Math.floor(Math.min(y0, y1) - r); y <= Math.max(y0, y1) + r; y++)
            {
                for (int x = (int) Math.floor(Math.min(x0, x1) - r); x <= Math.max(x0, x1) + r; x++)
                {
                    final double t = clamp(((x - x0) * dx + (y - y0) * dy) / len2, 0, 1);
                    final double px = x - x0 - t * dx;
                    final double py = y - y0 - t * dy;
                    final double rad = r0 + t * (r1 - r0);
                    final double d = Math.sqrt(px * px + py * py);
                    if (d < Math.max(0.55, rad))
                    {
                        final double k = Math.min(1, d / Math.max(0.55, rad));
                        final double nz = Math.sqrt(1 - k * k);
                        final double nx = d == 0 ? 0 : px / d * k;
                        final double ny = d == 0 ? 0 : py / d * k;
                        final double side = (px * -dy + py * dx) / len / Math.max(0.55, rad);
                        dot(x, y, z0 + t * (z1 - z0) + rad * nz, tone * light(nx, ny, nz) + skin.bump(t, side, x, y));
                    }
                }
            }
        }

        void ball(double cx, double cy, double cz, double rx, double ry, double angle, double tone, Skin skin)
        {
            final double c = Math.cos(angle);
            final double s = Math.sin(angle);
            final double r = Math.max(rx, ry) + 1;
            for (int y = (int) Math.floor(cy - r); y <= cy + r; y++)
            {
                for (int x = (int) Math.floor(cx - r); x <= cx + r; x++)
                {
                    final double u = ((x - cx) * c + (y - cy) * s) / rx;
                    final double w2 = (-(x - cx) * s + (y - cy) * c) / ry;
                    final double d = u * u + w2 * w2;
                    if (d < 1)
                    {
                        final double nz = Math.sqrt(1 - d);
                        dot(x, y, cz + Math.min(rx, ry) * nz, tone * light(u * c - w2 * s, u * s + w2 * c, nz) + skin.bump((u + 1) / 2, w2, x, y));
                    }
                }
            }
        }

        /** Dark where something nearer stands beside, and at the edge on the shadow side. */
        void relief(double strength)
        {
            final double[] copy = v.clone();
            for (int y = 0; y < h; y++)
            {
                for (int x = 0; x < w; x++)
                {
                    if (!on(x, y))
                    {
                        continue;
                    }
                    final double here = z[y * w + x];
                    double dark = 0;
                    for (int k = 0; k < 4; k++)
                    {
                        final int nx = x + (k == 0 ? -1 : k == 1 ? 1 : 0);
                        final int ny = y + (k == 2 ? -1 : k == 3 ? 1 : 0);
                        if (on(nx, ny))
                        {
                            if (z[ny * w + nx] - here > 1.6)
                            {
                                dark = Math.max(dark, strength);
                            }
                        }
                        else if (nx >= 0 && ny >= 0 && nx < w && ny < h && (k == 1 || k == 3))
                        {
                            dark = Math.max(dark, strength * 0.8);
                        }
                    }
                    copy[y * w + x] -= dark;
                }
            }
            System.arraycopy(copy, 0, v, 0, v.length);
        }

        /** Colours 1, light, to 7, black. 0 is transparent. */
        Plane colors(double grain, boolean outline)
        {
            final Plane out = new Plane(w, h);
            for (int y = 0; y < h; y++)
            {
                for (int x = 0; x < w; x++)
                {
                    if (on(x, y))
                    {
                        out.set(x, y, level(v[y * w + x], x, y, grain));
                    }
                    else if (outline && (on(x - 1, y) || on(x + 1, y) || on(x, y - 1) || on(x, y + 1)))
                    {
                        out.set(x, y, 7);
                    }
                }
            }
            return out;
        }
    }

    static int level(double value, int x, int y, double grain)
    {
        final double bayer = ((x ^ y) & 1) * 0.5 + (y & 1) * 0.25 - 0.375;
        final double v = value + grain * (bayer * 0.12 + (hash(Math.floorMod(x, PERIOD), y & 15, 77) - 0.5) * 0.06);
        return (int) clamp(Math.floor((1 - v) * 7.4) + 1, 1, 7);
    }

    /** Colour numbers. */
    static final class Plane
    {
        final int w;
        final int h;
        final byte[] data;

        Plane(int w, int h)
        {
            this.w = w;
            this.h = h;
            data = new byte[w * h];
        }

        int get(int x, int y)
        {
            return x < 0 || y < 0 || x >= w || y >= h ? 0 : data[y * w + x];
        }

        void set(int x, int y, int c)
        {
            if (x >= 0 && y >= 0 && x < w && y < h)
            {
                data[y * w + x] = (byte) c;
            }
        }

        void put(Plane other, int x0, int y0)
        {
            for (int y = 0; y < other.h; y++)
            {
                for (int x = 0; x < other.w; x++)
                {
                    if (other.get(x, y) != 0)
                    {
                        set(x0 + x, y0 + y, other.get(x, y));
                    }
                }
            }
        }
    }

    // Skins

    /** Layers of sandstone: ledges across, stains along. */
    static Skin strata(int seed, double force)
    {
        return (t, s, x, y) ->
        {
            final double warp = y + 5 * noise(x / 17.0, y / 23.0, 0, seed) + 2 * noise(x / 5.0, y / 7.0, 0, seed + 1);
            final double band = noise(0, warp / 4.3, 0, seed + 2);
            final double next = noise(0, (warp + 1.6) / 4.3, 0, seed + 2);
            final double stain = noise(x / 2.1, y / 11.0, 0, seed + 3) - 0.5;
            final double pit = noise(x / 3.2, y / 2.4, 0, seed + 4);
            return force * ((band - next) * 1.5 + stain * 0.28 - (pit > 0.8 ? 0.22 : 0));
        };
    }

    static Skin bark(int seed)
    {
        return (t, s, x, y) ->
        {
            final double n = noise(s * 3.4 + 9, t * 5 + s, 0, seed);
            final double m = noise(s * 6.5 + 3, t * 9, 0, seed + 1);
            return 0.62 * (n - 0.5) + 0.3 * (m - 0.5) - 0.05;
        };
    }

    static final Skin BONE = (t, s, x, y) -> 0.22 + 0.12 * (noise(x / 2.5, y / 2.5, 0, 31) - 0.5);

    // Ground: a crust of sand with a fringe, then round stones and dry roots that sink into the dark, as the ground of the swamp

    /**
     * Nearest points of a grid whose points are moved at random. Returns the distance to the nearest, to the second, a number for
     * the cell, and the offset from the nearest point, in cells. x repeats every "period" cells, 0 for never.
     */
    static double[] cells(double x, double y, double w, double h, int period, int seed)
    {
        final double u = x / w;
        final double v = y / h;
        final int iu = (int) Math.floor(u);
        final int iv = (int) Math.floor(v);
        double f1 = 9;
        double f2 = 9;
        double id = 0;
        double du = 0;
        double dv = 0;
        for (int j = iv - 1; j <= iv + 1; j++)
        {
            for (int i = iu - 1; i <= iu + 1; i++)
            {
                final int k = period > 0 ? Math.floorMod(i, period) : i;
                final double pu = i + 0.15 + 0.7 * hash(k, j, seed);
                final double pv = j + 0.15 + 0.7 * hash(k, j, seed + 1);
                final double d = Math.hypot(u - pu, v - pv);
                if (d < f1)
                {
                    f2 = f1;
                    f1 = d;
                    id = hash(k, j, seed + 2);
                    du = u - pu;
                    dv = v - pv;
                }
                else if (d < f2)
                {
                    f2 = d;
                }
            }
        }
        return new double[]
        {
            f1, f2, id, du, dv
        };
    }

    /** Thickness of the crust: its lower edge hangs in teeth, as the moss of the swamp. */
    static double crust(int x)
    {
        final int p = PERIOD;
        final int xm = Math.floorMod(x, p);
        double tooth = 0;
        for (int k = xm / 8 - 1; k <= xm / 8 + 1; k++)
        {
            final int c = Math.floorMod(k, p / 8);
            final double centre = k * 8 + 1.5 + 5 * hash(c, 1, 301);
            final double length = 2 + 14 * Math.pow(hash(c, 2, 301), 1.7);
            final double width = 2.6 + 2.8 * hash(c, 3, 301);
            tooth = Math.max(tooth, length * Math.pow(Math.max(0, 1 - Math.abs(xm - centre) / width), 0.75));
        }
        return 6.5 + 2.5 * noise(xm / 12.0, 4, p / 12, 1) + tooth;
    }

    /** Light of the ground at the depth d under its surface. Below 0: black. */
    static double ground(int x, double d, double slope)
    {
        final int p = PERIOD;
        final int xm = Math.floorMod(x, p);
        final double thick = crust(x);
        if (d < thick)
        {
            if (d < 1.2)
            {
                return 0.97 - slope * 0.25;
            }
            if (thick - d < 1.1)
            {
                return -1;
            }
            // Scales of hard sand
            final double[] c = cells(xm, d * 1.2, 6, 5, p / 6, 310);
            double v = 0.60 + 0.42 * (-0.52 * c[3] - 0.70 * c[4]) * 1.6 - 0.024 * d - slope * 0.25;
            if (c[1] - c[0] < 0.17)
            {
                v -= 0.20;
            }
            if (d < 3.2)
            {
                v += 0.17;
            }
            if (thick - d < 2.6)
            {
                v -= 0.20;
            }
            return Math.max(0.2, v + 0.10 * (noise(xm / 2.0, d, p / 2, 311) - 0.5));
        }
        // Big round bulbs, smooth as those of the swamp or cracked as the rock of the volcano, among small stones
        final double row = d + 2;
        final double[] big = cells(xm, row, 48, 34, p / 48, 320);
        final double size = 0.30 + 0.14 * big[2];
        final double r = Math.hypot(big[3], big[4]) / size;
        double v;
        if (big[2] < 0.72 && r < 1)
        {
            final double nx = big[3] / size * 0.97;
            final double ny = big[4] / size * 0.97;
            v = Pic.light(nx, ny, Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny))) * (0.86 + 0.5 * big[2]);
            if (big[2] < 0.30)
            {
                // Dots in rows and a point of light
                if (Math.hypot(nx + 0.38, ny + 0.46) < 0.22)
                {
                    v += 0.45;
                }
                v += (xm + 2 * (int) row) % 4 == 0 && (int) row % 2 == 0 ? 0.10 : 0;
            }
            else
            {
                final double[] f = cells(xm, row, 8, 7, p / 8, 330);
                v += 0.20 * (f[2] - 0.5);
                if ((f[1] - f[0]) * 4 < 0.5)
                {
                    v -= 0.28;
                }
            }
            if (r > 0.90)
            {
                v = -1;
            }
        }
        else
        {
            final double[] c = cells(xm, row, 16, 12, p / 16, 325);
            final double gap = (c[1] - c[0]) * 7;
            final double hole = 1.2 + Math.max(0, d - 40) * 0.035;
            if (gap < hole || big[2] < 0.72 && r < 1.12)
            {
                v = -1;
            }
            else
            {
                double nx = c[3] * 1.5;
                double ny = c[4] * 1.5;
                final double len = Math.hypot(nx, ny);
                if (len > 0.97)
                {
                    nx *= 0.97 / len;
                    ny *= 0.97 / len;
                }
                v = Pic.light(nx, ny, Math.sqrt(1 - nx * nx - ny * ny)) * (0.52 + 0.40 * c[2]) - (gap < hole + 2 ? 0.15 : 0);
            }
        }
        if (d - thick < 3.5)
        {
            // Shadow of the crust
            v = Math.min(v, 0.5) * 0.45;
        }
        // Dry roots that wind in front of the stones, each one for a while
        for (int k = 0; k < 3; k++)
        {
            final double a = 2 * Math.PI * xm / p;
            final double centre = 17 + 15 * k + 6.5 * Math.sin(a * (1 + k % 2) + k * 2.1) + 2.6 * Math.sin(a * (3 + k) + k * 1.3);
            final double there = step(0.30, 0.44, noise(xm / 48.0 + k * 0.37, k * 3.7, p / 48, 340));
            final double radius = (4.1 - 0.55 * k) * there * (0.80 + 0.30 * Math.sin(a * 5 + 2 * k));
            if (radius > 2.0)
            {
                final double s = (d - centre) / radius;
                if (Math.abs(s) < 1)
                {
                    v = s > 0.58 || s < -0.86 ? 0.04 : 0.74 - 0.46 * s + 0.10 * Math.sin(xm * 0.9 + s * 4 + k) - (Math.floorMod(xm + (int) (s * 3) + k * 5, 7) == 0 ? 0.16 : 0);
                }
                else if (s > 0 && s < 1.9 && v > 0)
                {
                    v *= 0.5;
                }
            }
        }
        // Black from 128 lines down: under 8 cells every ground is the same tile
        return v > 0 ? v * Math.exp(-Math.max(0, d - 46) / 80) * (1 - step(100, 128, d)) : v;
    }

    /**
     * A piece of ground: from, to, height of both ends, free sides, and the cell row where it ends: 0 for the bottom of the map.
     * A slope rises or falls by 1 line for 2 pixels: 30 degrees. Everything is on the cells of 16 pixels.
     */
    record Land(int x0, int x1, int y0, int y1, boolean left, boolean right, int bottom)
    {
        /** First line of the ground, the one the cells of the map give. */
        int top(int x)
        {
            final int dx = Math.max(0, Math.min(x1 - 1, x) - x0);
            return y1 < y0 ? y0 - 1 - dx / 2 : y1 > y0 ? y0 + dx / 2 : y0;
        }
    }

    /** Lower edge of the last cell of a ground that hangs: teeth, as the fringe of the crust. */
    static double under(int x)
    {
        return Math.min(15, 5 + (crust(x + 37) - 6.5) * 0.8);
    }

    /** Draws a land down to its last row. What it draws in a cell only depends on the place of the cell in the land: see Tileset. */
    static void land(Pic pic, Land land, int rows)
    {
        final double slope = (double) (land.y1 - land.y0) / (land.x1 - land.x0);
        final int bottom = (land.bottom == 0 ? rows : land.bottom) * 16;
        for (int x = Math.max(0, land.x0); x < Math.min(pic.w, land.x1); x++)
        {
            final int top = land.top(x);
            for (int y = top; y < Math.min(bottom, pic.h); y++)
            {
                final double d = y - top;
                double edge = 99;
                if (land.left)
                {
                    edge = x - land.x0 - inset(d, 41);
                }
                if (land.right)
                {
                    edge = Math.min(edge, land.x1 - 1 - x - inset(d, 42));
                }
                if (edge < 0)
                {
                    continue;
                }
                double v = ground(x, d, slope);
                if (edge < 6)
                {
                    v = edge < 1.2 ? -1 : v > 0 ? v * (0.5 + 0.5 * edge / 6) + 0.12 * (1 - Math.abs(edge - 3.5) / 2.5) : v;
                }
                if (land.bottom != 0 && y >= bottom - 16)
                {
                    // Underside: black, with a dark rim, round at the free sides
                    final double hang = under(x) - Math.max(0, 7 - edge) - (y - (bottom - 16));
                    if (hang <= 0)
                    {
                        continue;
                    }
                    v = hang < 1.5 ? 0.24 : -1;
                }
                pic.dot(x, y, 1000, v);
            }
        }
    }

    /** Shape of a cliff: round at the top, then bumps; never more than 9 pixels, so it stays in the first cell. From 126 lines down it repeats every 16. */
    private static double inset(double d, int seed)
    {
        if (d < 9)
        {
            return 9 - Math.sqrt(Math.max(0, 81 - (9 - d) * (9 - d)));
        }
        final double bumps = 1.5 + 6 * noise(0, d / 7, 0, seed) * step(9, 22, d);
        final double wall = 4 + 2.5 * Math.pow(Math.sin(Math.PI * (d % 16) / 16), 2);
        return mix(bumps, wall, step(104, 126, d));
    }

    /** Floating stone with sand on it: a blunt cone below, as the stones of the volcano, and roots that hang. */
    static void slab(Pic pic, int x0, int y0, int width, int seed)
    {
        for (int x = 0; x < width; x++)
        {
            final double u = (x + 0.5) / width * 2 - 1;
            final double round = Math.pow(Math.max(0, 1 - Math.pow(Math.abs(u), 3.2)), 0.5);
            final double tooth = 9 * Math.pow(noise(x / 3.0, 0, 0, seed + 5), 2.2);
            final double bottom = 9 + 21 * round * (1 - 0.5 * Math.abs(u)) * (0.75 + 0.5 * noise(x / 9.0, 0, 0, seed)) + tooth * round;
            final double top = 4 * Math.pow(Math.abs(u), 8);
            for (int d = 0; d < bottom; d++)
            {
                if (d < top)
                {
                    continue;
                }
                double v = ground(x0 + x, d, 0);
                if (v > 0)
                {
                    v = v * 0.95 + 0.10 * (1 - d / bottom) - 0.16 * Math.max(0, u);
                }
                if (bottom - d < 1.5 || x == 0 || x == width - 1)
                {
                    v = -1;
                }
                pic.dot(x0 + x, y0 + d, 900, v);
            }
        }
        for (int i = 0; i < 4; i++)
        {
            double px = x0 + width * (0.22 + 0.19 * i) + 3 * (hash(i, seed, 350) - 0.5);
            double py = y0 + 12;
            double a = Math.PI / 2 + (hash(i, seed, 351) - 0.5) * 0.5;
            final double bend = (hash(i, seed, 352) - 0.5) * 0.30;
            final int parts = 5 + (int) (5 * hash(i, seed, 353));
            for (int k = 0; k < parts; k++)
            {
                a += bend + (k > parts - 4 ? Math.signum(bend) * 0.35 : 0);
                final double nx = px + Math.cos(a) * 3;
                final double ny = py + Math.sin(a) * 3;
                pic.limb(px, py, 880, 1.3 - 0.8 * k / parts, nx, ny, 880, 1.2 - 0.8 * k / parts, 0.62, PLAIN);
                px = nx;
                py = ny;
            }
        }
    }

    // Scenery

    static void branch(Pic pic, double x, double y, double z, double angle, double radius, double length, int depth, int seed)
    {
        double a = angle;
        double px = x;
        double py = y;
        double r = radius;
        final int parts = 5;
        final double bend = (hash(seed, 1, 50) - 0.5) * 0.62;
        for (int i = 0; i < parts; i++)
        {
            // The last shoots curl, as the plants of the swamp
            a += bend + (hash(seed, i, 51) - 0.5) * 0.45 + (depth == 0 ? Math.signum(bend) * 0.22 * i : 0);
            final double nx = px + Math.cos(a) * length / parts;
            final double ny = py + Math.sin(a) * length / parts;
            final double nr = radius * (1 - 0.72 * (i + 1) / parts);
            pic.limb(px, py, z, r, nx, ny, z, nr, 1, radius > 2 ? bark(seed) : PLAIN);
            if (depth > 0 && i > 0)
            {
                final double side = (hash(seed, i, 52) < 0.5 ? -1 : 1) * (0.6 + 0.6 * hash(seed, i, 53));
                branch(pic, nx, ny, z + (hash(seed, i, 54) - 0.5) * 4, a + side, nr * 0.72, length * (0.42 + 0.3 * hash(seed, i, 55)), depth - 1,
                       seed * 7 + i);
            }
            px = nx;
            py = ny;
            r = nr;
        }
    }

    /** Dead tree, base at x, y. */
    static void tree(Pic pic, double x, double y, double size, double lean, int seed)
    {
        double px = x;
        double py = y + 6;
        double a = -Math.PI / 2 + lean;
        double r = 11 * size;
        for (int i = 0; i < 4; i++)
        {
            final double side = i < 2 ? -1 : 1;
            final double out = (14 + 9 * (i % 2)) * size * side;
            pic.limb(x + side * 2, y - 11 * size, 0, 5.5 * size, x + out, y + 3, 2, 1.6, 1, bark(seed + 20 + i));
        }
        final int parts = 9;
        for (int i = 0; i < parts; i++)
        {
            a += 0.20 * Math.sin(i * 1.3 + seed) - 0.03 * lean * i;
            final double nx = px + Math.cos(a) * 12 * size;
            final double ny = py + Math.sin(a) * 12 * size;
            final double nr = size * (9.4 - 0.84 * i);
            pic.limb(px, py, 0, r, nx, ny, 0, nr, 1, bark(seed + i));
            if (i > 2)
            {
                final double side = (i & 1) == 0 ? 1 : -1;
                branch(pic, nx, ny, 1, a + side * (0.75 + 0.35 * hash(i, seed, 60)), nr * 0.66, size * (50 - 3.0 * i), i < 7 ? 2 : 1, seed * 11 + i);
            }
            px = nx;
            py = ny;
            r = nr;
        }
    }

    static void cactus(Pic pic, double x, double y, double size, int seed)
    {
        final Skin ribs = (t, s, px, py) ->
        {
            final double k = Math.asin(clamp(s, -1, 1)) * 4.6;
            return 0.30 * (Math.abs(Math.sin(k)) - 0.6) + ((py + (int) (k / 1.5)) % 5 == 0 && Math.abs(Math.sin(k)) > 0.9 ? 0.35 : 0);
        };
        final double h = 62 * size;
        pic.limb(x, y + 5, 0, 6.5 * size, x + 2, y - h, 0, 6 * size, 0.92, ribs);
        for (int i = 0; i < 2; i++)
        {
            final double side = i == 0 ? -1 : 1;
            final double from = y - h * (0.34 + 0.16 * i);
            final double up = from - size * (30 - 8 * i + 6 * hash(i, seed, 61));
            double px = x;
            double py = from;
            for (int k = 1; k <= 6; k++)
            {
                final double a = k / 6.0 * Math.PI / 2;
                final double nx = x + side * Math.sin(a) * 17 * size;
                final double ny = from - (1 - Math.cos(a)) * 10 * size;
                pic.limb(px, py, 1, 4.2 * size, nx, ny, 2, 4.4 * size, 0.92, ribs);
                px = nx;
                py = ny;
            }
            pic.limb(px, py, 2, 4.4 * size, px + side * 1.5, up, 2, 4 * size, 0.92, ribs);
        }
        for (int i = 0; i < 46 * size; i++)
        {
            final double sy = y - h * hash(i, 1, seed);
            final int side = (i & 1) == 0 ? -1 : 1;
            pic.dot((int) Math.round(x + side * 7.4 * size + 1), (int) sy, -5, 0.8);
        }
        // Flowers on top
        for (int i = -1; i <= 1; i++)
        {
            pic.ball(x + 2 + i * 3.2, y - h - 6.5 * size + Math.abs(i), 9, 2.2, 2, 0, 1.25, PLAIN);
        }
    }

    /** Pile of flat stones worn by the wind. */
    static void hoodoo(Pic pic, double x, double y, double size, int seed)
    {
        double at = y + 8;
        double r = 24 * size;
        int i = 0;
        while (r > 5 * size && i < 9)
        {
            final double high = size * (8 + 6 * hash(i, seed, 63));
            final double wide = i == 7 ? r * 1.9 : r * (0.82 + 0.34 * hash(i, seed, 64));
            pic.ball(x + (hash(i, seed, 65) - 0.5) * 7 * size, at - high * 0.8, 10 - i, wide, high, (hash(i, seed, 66) - 0.5) * 0.22, 0.98,
                     strata(seed + i, 0.75));
            at -= high * 1.32;
            r *= 0.87;
            i++;
        }
        pic.ball(x + 2, at - 7 * size, 3, 17 * size, 10.5 * size, 0.1, 1.05, strata(seed + 33, 0.75));
    }

    static void rock(Pic pic, double x, double y, double rx, double ry, int seed)
    {
        for (int i = 0; i < 4; i++)
        {
            pic.ball(x + (hash(i, seed, 67) - 0.5) * rx * 1.3, y - ry * 0.35 * hash(i, seed, 68), i * 2 - 4, rx * (0.5 + 0.35 * hash(i, seed, 69)),
                     ry * (0.6 + 0.4 * hash(i, seed, 70)), (hash(i, seed, 71) - 0.5) * 0.9, 1, strata(seed + i, 0.7));
        }
    }

    /** Natural arch of stone between two feet. */
    static void arch(Pic pic, double x0, double x1, double y, double high)
    {
        final int parts = 34;
        double px = x0;
        double py = y + 12;
        for (int i = 1; i <= parts; i++)
        {
            final double t = (double) i / parts;
            final double a = Math.PI * (1 - t);
            final double nx = (x0 + x1) / 2 + Math.cos(a) * (x1 - x0) / 2 * (1 + 0.05 * Math.sin(t * 9));
            final double ny = y + 12 - Math.pow(Math.sin(a), 0.62) * high - 5 * Math.sin(t * 11);
            final double foot = Math.abs(t - 0.5) * 2;
            final double r = 12 + 15 * Math.pow(foot, 2.4) + 4 * noise(i / 2.4, 0, 0, 90) + (t > 0.62 && t < 0.72 ? -2 : 0);
            pic.limb(px, py, 0, r, nx, ny, 0, r, 1, strata(91, 0.95));
            px = nx;
            py = ny;
        }
        for (int i = 0; i < 9; i++)
        {
            final double foot = i < 5 ? x0 : x1;
            rock(pic, foot + (i % 5 - 2) * 13, y + 4, 10 + 5 * hash(i, 2, 92), 8 + 5 * hash(i, 3, 92), 93 + i);
        }
    }

    /** Ribs of a giant beast in the sand, then its skull. */
    static void bones(Pic pic, double x, double y)
    {
        for (int i = 0; i < 6; i++)
        {
            final double size = 1 - 0.09 * Math.abs(i - 2.2) - 0.03 * i;
            for (int far = 1; far >= 0; far--)
            {
                double px = x + i * 13 + far * 6;
                double py = y + 8;
                double a = -Math.PI / 2 - 0.42;
                for (int k = 0; k < 9; k++)
                {
                    a += 0.205;
                    final double nx = px + Math.cos(a) * 6.4 * size;
                    final double ny = py + Math.sin(a) * 6.4 * size;
                    pic.limb(px, py, -far * 9 + i, 2.9 - 0.22 * k, nx, ny, -far * 9 + i, 2.7 - 0.22 * k, far == 0 ? 0.95 : 0.40,
                             far == 0 ? BONE : PLAIN);
                    px = nx;
                    py = ny;
                }
            }
        }
        // Skull, looking left
        final double sx = x - 33;
        final double sy = y - 7;
        pic.ball(sx, sy - 4, 10, 13, 10, 0.1, 0.95, BONE);
        pic.limb(sx - 6, sy, 12, 7, sx - 24, sy + 8, 10, 3.6, 0.95, BONE);
        pic.ball(sx - 5, sy - 4, 19, 4.2, 3.6, 0.3, 0.02, (t, s, px, py) -> -0.2);
        pic.ball(sx - 22, sy + 5, 18, 1.8, 1.3, 0.3, 0.02, (t, s, px, py) -> -0.2);
        for (int i = 0; i < 5; i++)
        {
            pic.limb(sx - 24 + i * 4, sy + 9 - i * 0.6, 14, 1.3, sx - 25 + i * 4, sy + 14 - i * 0.6, 14, 0.6, 1.1, BONE);
        }
        for (int side = 0; side < 2; side++)
        {
            double px = sx + 4 + side * 5;
            double py = sy - 11 + side * 2;
            double a = -0.9 - side * 0.12;
            for (int k = 0; k < 8; k++)
            {
                a -= 0.22;
                final double nx = px + Math.cos(a) * 5;
                final double ny = py + Math.sin(a) * 5;
                pic.limb(px, py, 14 - side * 10, 3.5 - 0.38 * k, nx, ny, 14 - side * 10, 3.1 - 0.38 * k, side == 0 ? 0.9 : 0.5, bark(80));
                px = nx;
                py = ny;
            }
        }
    }

    static void grass(Pic pic, double x, double y, int count, double high, int seed)
    {
        for (int i = 0; i < count; i++)
        {
            double px = x + (hash(i, seed, 72) - 0.5) * count * 1.1;
            double py = y + 2;
            double a = -Math.PI / 2 + (hash(i, seed, 73) - 0.5) * 1.1;
            final double bend = (a + Math.PI / 2) * 0.22 + 0.03;
            final double tall = high * (0.55 + 0.45 * hash(i, seed, 74));
            for (int k = 0; k < 5; k++)
            {
                a += bend;
                final double nx = px + Math.cos(a) * tall / 5;
                final double ny = py + Math.sin(a) * tall / 5;
                pic.limb(px, py, i, 0.9, nx, ny, i, 0.6, 0.45 + 0.6 * hash(i, seed, 75), (t, s, u, v) -> 0.18);
                px = nx;
                py = ny;
            }
        }
    }

    /** Broken columns of a lost temple. */
    static void ruins(Pic pic, double x, double y)
    {
        final double[][] columns =
        {
            {0, 78, 0}, {34, 46, 0}, {66, 66, 0.05}
        };
        for (double[] column : columns)
        {
            final double cx = x + column[0];
            final double top = y - column[1];
            final double lean = column[2];
            final Skin drum = (t, s, px, py) ->
            {
                final double k = Math.asin(clamp(s, -1, 1)) * 3.4;
                final int row = Math.floorMod((int) (py - y), 15);
                return 0.26 * (Math.abs(Math.sin(k)) - 0.6) + (row == 0 ? -0.7 : row == 1 ? 0.2 : 0) + 0.34 * (noise(px / 3.0, py / 3.0, 0, 190) - 0.5)
                       - (noise(px / 6.0, py / 7.0, 0, 191) > 0.80 ? 0.35 : 0);
            };
            pic.limb(cx, y + 5, 0, 9, cx + lean * column[1], top, 0, 8, 0.95, drum);
            for (int px = (int) cx - 12; px < cx + 14; px++)
            {
                // Break
                for (int py = (int) top - 10; py < top + 1 + 6 * noise(px / 3.0, column[1], 0, 192); py++)
                {
                    if (pic.on(px, py) && px > cx + lean * column[1] - 10 && column[1] < 70)
                    {
                        pic.z[py * pic.w + px] = Double.NEGATIVE_INFINITY;
                    }
                }
            }
            pic.limb(cx - 12, y, 12, 4, cx + 12, y, 12, 4, 0.95, strata(193, 0.6));
        }
        pic.limb(x - 10, y - 80, 14, 4.2, x + 13, y - 80, 14, 4.2, 1, strata(194, 0.5));
        pic.limb(x - 13, y - 87, 15, 4.4, x + 16, y - 87, 15, 4.4, 1.05, strata(195, 0.5));
        pic.ball(x + 92, y - 4, 10, 9, 9, 0, 0.95, (t, s, px, py) -> Math.hypot(px - x - 92, py - y + 4) < 5 ? 0.15 : 0.3 * (noise(px / 2.0, py / 2.0, 0, 196) - 0.6));
    }

    static void thorns(Pic pic, double x, double y, int count, int seed)
    {
        for (int i = 0; i < count; i++)
        {
            final double tall = 12 + 13 * hash(i, seed, 76);
            pic.limb(x + i * 7, y + 4, i % 3, 2.8, x + i * 7 + (hash(i, seed, 77) - 0.5) * 9, y - tall, i % 3, 0.4, 1.05, BONE);
        }
    }

    /** Broken faces with cracks between them, as the rock of the volcano. */
    static Skin facet(int seed)
    {
        return (t, s, x, y) ->
        {
            final double[] c = cells(x, y, 7, 6, 0, seed);
            return 0.34 * (c[2] - 0.5) + ((c[1] - c[0]) * 3.5 < 0.5 ? -0.34 : 0) + 0.08 * (noise(x / 2.0, y / 2.0, 0, seed + 1) - 0.5);
        };
    }

    /** Thin shoot that ends in a curl. */
    static void tendril(Pic pic, double x, double y, double z, double angle, double length, double radius, int seed)
    {
        double px = x;
        double py = y;
        double a = angle;
        final double way = hash(seed, 0, 220) < 0.5 ? -1 : 1;
        final int parts = Math.max(4, (int) (length / 2.2));
        for (int i = 0; i < parts; i++)
        {
            final double t = (double) i / parts;
            a += way * (0.05 + 0.62 * t * t * t);
            final double nx = px + Math.cos(a) * 2.2;
            final double ny = py + Math.sin(a) * 2.2;
            pic.limb(px, py, z, radius * (1 - 0.6 * t), nx, ny, z, radius * (1 - 0.6 * (t + 1.0 / parts)), 1, PLAIN);
            px = nx;
            py = ny;
        }
    }

    /** Dry thorny vine that winds upward and ends in a curl: the tendrils of the swamp, dead. */
    static void vine(Pic pic, double x, double y, double length, double lean, int seed)
    {
        double px = x;
        double py = y + 3;
        double a = -Math.PI / 2 + lean;
        double r = 2.5;
        double turn = hash(seed, 0, 200) < 0.5 ? -0.11 : 0.11;
        final int parts = (int) (length / 3);
        final int wave = 9 + (int) (5 * hash(seed, 1, 200));
        for (int i = 0; i < parts; i++)
        {
            final double t = (double) i / parts;
            if (i % wave == wave - 1)
            {
                turn = -turn;
            }
            a += turn + (t > 0.80 ? Math.signum(turn) * (t - 0.80) * 2.4 : 0) - 0.04 * Math.cos(a) * (t < 0.8 ? 1 : 0);
            final double nx = px + Math.cos(a) * 3;
            final double ny = py + Math.sin(a) * 3;
            final double nr = 2.5 * (1 - 0.78 * t) + 0.3;
            pic.limb(px, py, -30, r, nx, ny, -30, nr, 0.95, PLAIN);
            if (i % 3 == 1 && t < 0.86)
            {
                final double ta = a + (i % 2 == 0 ? 1.3 : -1.3);
                pic.limb(nx, ny, -29, 0.9, nx + Math.cos(ta) * 4.2, ny + Math.sin(ta) * 4.2, -29, 0.3, 1.25, BONE);
            }
            if (i % 8 == 5 && t > 0.15 && t < 0.75)
            {
                tendril(pic, nx, ny, -31, a + (hash(seed, i, 201) < 0.5 ? -1.0 : 1.0), length * (0.22 + 0.16 * hash(seed, i, 202)), 1.3, seed * 5 + i);
            }
            px = nx;
            py = ny;
            r = nr;
        }
    }

    /** Sharp piece of rock with a lit face and a dark one, broken across. */
    static void shard(Pic pic, double x, double y, double z, double angle, double length, double radius, int seed)
    {
        final Skin skin = (t, s, px, py) -> (s < -0.15 ? 0.20 : s > 0.30 ? -0.26 : 0) + 0.22 * (hash((int) (t * 5), seed, 215) - 0.5)
                                            - (Math.abs(t * 5 - Math.floor(t * 5) - 0.5 + 0.25 * s) > 0.44 ? 0.30 : 0)
                                            + 0.10 * (noise(px / 2.0, py / 2.0, 0, seed) - 0.5);
        final double bend = (hash(seed, 1, 216) - 0.5) * 0.24;
        final double mx = x + Math.cos(angle) * length * 0.55;
        final double my = y + Math.sin(angle) * length * 0.55;
        pic.limb(x, y, z, radius, mx, my, z, radius * 0.72, 1, skin);
        pic.limb(mx, my, z, radius * 0.72, mx + Math.cos(angle + bend) * length * 0.45, my + Math.sin(angle + bend) * length * 0.45, z, 0.5, 1, skin);
    }

    /** Needle of broken rock among smaller ones, as the spires of the volcano. */
    static void spire(Pic pic, double x, double y, double high, int seed)
    {
        final int count = 5 + (int) (high / 22);
        for (int i = 0; i < count; i++)
        {
            final double side = (i + 0.5) / count * 2 - 1;
            final double tall = high * (0.22 + 0.36 * (1 - Math.abs(side)) * hash(i, seed, 210) + 0.10 * hash(i, seed, 211));
            shard(pic, x + side * high * 0.34, y + 6, -Math.abs(side) * 8 - 2, -Math.PI / 2 + side * 0.55, tall, 3.5 + high * 0.045, seed * 13 + i);
        }
        // The needle: pieces that lean one on the other, each broader at its foot, so the edge is a saw
        final int pieces = 4 + (int) (high / 20);
        for (int i = 0; i < pieces; i++)
        {
            final double t = (double) i / pieces;
            final double radius = high * 0.16 * Math.pow(1 - t, 0.85) + 2.4;
            final double lean = (hash(i, seed, 217) - 0.5) * 0.5;
            shard(pic, x + (hash(i, seed, 218) - 0.5) * radius * 0.9, y + 6 - t * high * 0.92, i, -Math.PI / 2 + lean, high * (1.9 / pieces) + 5, radius, seed * 17 + i);
        }
    }
    /** Cone of hard earth with holes, home of the scarabs: the cone of the swamp, dried. */
    static void mound(Pic pic, double x, double y, double high, int seed)
    {
        final Skin ridges = (t, s, px, py) -> 0.16 * Math.sin(py * 0.85 + 2.6 * s + 2 * noise(px / 7.0, py / 7.0, 0, seed)) + 0.22 * (noise(px / 2.0, py / 1.6, 0, seed + 1) - 0.5)
                                              - (noise(px / 3.6, py / 3.0, 0, seed + 2) > 0.80 ? 0.55 : 0);
        pic.limb(x, y + 5, 0, high * 0.30, x + high * 0.10, y - high * 0.55, 0, high * 0.13, 1, ridges);
        pic.limb(x + high * 0.10, y - high * 0.55, 0, high * 0.13, x + high * 0.02, y - high, 0, 1.1, 1, ridges);
        pic.limb(x - high * 0.34, y + 3, 2, high * 0.14, x - high * 0.30, y - high * 0.30, 2, 1.0, 0.95, ridges);
    }

    // Monsters, looking left

    static final Skin SHELL = (t, s, x, y) -> 0.25 * Math.max(0, 1 - Math.abs(s + 0.35) * 6) + 0.10 * (noise(x / 1.7, y / 1.7, 0, 40) - 0.5);

    static Plane finish(Pic pic)
    {
        pic.relief(0.30);
        return pic.colors(0.5, true);
    }

    static double mix(double a, double b, double t)
    {
        return a + (b - a) * t;
    }

    /** Scorpion, 96 x 64, feet at the line 61. strike: 0 tail back, 1 tail in front. */
    static Plane scorpion(double phase, double strike)
    {
        final Pic pic = new Pic(96, 64);
        final double y = 46 + Math.sin(phase * 4 * Math.PI) * 0.7;
        final double[] feet =
        {
            29, 39, 62, 74
        };
        for (int far = 1; far >= 0; far--)
        {
            for (int i = 0; i < 4; i++)
            {
                final double p = phase * 2 * Math.PI + i * Math.PI / 2 + far * Math.PI;
                final double lift = Math.max(0, Math.sin(p)) * 3.4;
                final double fx = feet[i] + Math.cos(p) * 3.4 + far * 5;
                final double fy = 61 - lift - far * 2;
                final double hip = 42 + i * 4.6 + far * 2;
                final double kx = mix(hip, fx, 0.62);
                final double ky = y - 1 - lift * 0.5 - (i == 0 || i == 3 ? 2 : 0) - far * 2;
                final double z = far == 0 ? 13 : -14;
                final double tone = far == 0 ? 1 : 0.40;
                pic.limb(hip, y + 4, z, 2.3, kx, ky, z + 1, 2.1, tone, SHELL);
                pic.limb(kx, ky, z + 1, 2.0, mix(kx, fx, 0.75), fy - 5, z, 1.4, tone, SHELL);
                pic.limb(mix(kx, fx, 0.75), fy - 5, z, 1.3, fx, fy, z, 0.6, tone, SHELL);
            }
        }
        // Flat body in plates, from the back to the head
        for (int i = 7; i >= 0; i--)
        {
            pic.ball(38 + i * 4.3, y - 1.4 * Math.sin(i / 7.0 * Math.PI), 8 - i * 0.8, 4.6, 6.8 - 0.30 * Math.abs(i - 2.6) - (i > 5 ? 0.8 : 0), 0, 0.92, SHELL);
        }
        pic.ball(35, y + 1, 11, 7.6, 5.6, 0.12, 0.98, SHELL);
        for (int i = 0; i < 2; i++)
        {
            pic.dot(30 + i * 3, (int) Math.round(y - 2 - i), 60, 1.2);
            pic.dot(30 + i * 3, (int) Math.round(y - 1 - i), 60, -0.5);
        }
        // Tail
        double px = 69;
        double py = y - 1;
        double a = mix(-0.22, -1.35, strike);
        final double curl = mix(0.50, 0.43, strike) + Math.sin(phase * 2 * Math.PI) * 0.03;
        final double reach = mix(7.7, 9.6, strike);
        for (int i = 0; i < 6; i++)
        {
            a -= curl;
            final double nx = px + Math.cos(a) * reach;
            final double ny = py + Math.sin(a) * reach;
            pic.ball((px + nx) / 2, (py + ny) / 2, 14 + i * 2, reach * 0.64, 4.9 - 0.34 * i, a, 1.02, SHELL);
            px = nx;
            py = ny;
        }
        pic.ball(px + Math.cos(a) * 2, py + Math.sin(a) * 2, 28, 5.2, 4.4, a, 1.15, SHELL);
        px += Math.cos(a) * 5;
        py += Math.sin(a) * 5;
        for (int i = 0; i < 4; i++)
        {
            a -= 0.42 - 0.3 * Math.max(0, strike);
            final double nx = px + Math.cos(a) * 2.8;
            final double ny = py + Math.sin(a) * 2.8;
            pic.limb(px, py, 30, 2.1 - 0.5 * i, nx, ny, 30, 1.7 - 0.5 * i, 1.35, BONE);
            px = nx;
            py = ny;
        }
        // Claws, both held in front of the head
        for (int far = 1; far >= 0; far--)
        {
            final double open = 0.34 + 0.14 * Math.sin(phase * 2 * Math.PI + far * 2) + 0.30 * Math.max(0, strike);
            final double z = far == 0 ? 20 : -6;
            final double tone = far == 0 ? 1.05 : 0.62;
            final double cx = 19 + far * 7 - 2 * strike;
            final double cy = y - far * 11 + 1.6 * Math.sin(phase * 2 * Math.PI + far * 2);
            pic.limb(33, y + 3, z - 4, 2.6, 28, y + 7 - far * 9, z - 2, 2.5, tone, SHELL);
            pic.limb(28, y + 7 - far * 9, z - 2, 2.5, cx + 3, cy + 1, z, 2.4, tone, SHELL);
            pic.ball(cx - 1, cy, z + 3, 6.2, 5, 0.1, tone, SHELL);
            claw(pic, cx - 4, cy - 2.6, z + 4, Math.PI + open + 0.12, -0.20, 2.9, tone * 1.1);
            claw(pic, cx - 4, cy + 2.6, z + 4, Math.PI - open - 0.12, 0.22, 2.0, tone);
        }
        return finish(pic);
    }

    private static void claw(Pic pic, double x, double y, double z, double angle, double bend, double radius, double tone)
    {
        double a = angle;
        double px = x;
        double py = y;
        for (int i = 0; i < 5; i++)
        {
            final double nx = px + Math.cos(a) * 2.5;
            final double ny = py + Math.sin(a) * 2.5;
            pic.limb(px, py, z, radius * (1 - 0.19 * i), nx, ny, z, radius * (1 - 0.19 * (i + 1)), tone, SHELL);
            px = nx;
            py = ny;
            a += bend;
        }
    }
    /** Worm, 80 x 80, sand at the line 76. rise: 0 hidden, 1 fully out. open: mouth. */
    static Plane worm(double rise, double sway, double open)
    {
        final Pic pic = new Pic(80, 80);
        final double length = 78 * rise;
        final int parts = (int) Math.max(1, length / 4.2);
        double px = 44;
        double py = 80;
        double a = -Math.PI / 2 + 0.02;
        for (int i = 0; i < parts; i++)
        {
            final double t = i * 4.2 / 78;
            a += -0.115 * Math.sin(t * 5.6 - 1.5) + 0.05 * Math.sin(sway + t * 5) - (t > 0.62 ? 0.17 : 0);
            px += Math.cos(a) * 4.2;
            py += Math.sin(a) * 4.2;
            final double r = 10.8 - 2.6 * t + (i % 2) * 0.5;
            final int ring = i;
            pic.ball(px, py, i * 1.6, 4.3, r, a, 1, (u, s, x, y) -> 0.12 * (noise(s * 4, ring, 0, 43) - 0.5) + (Math.abs(s + 0.2) < 0.14 ? 0.16 : 0));
            if (i % 3 == 1 && i > 1)
            {
                // Spines of the back
                final double bx = px + Math.cos(a + Math.PI / 2) * r;
                final double by = py + Math.sin(a + Math.PI / 2) * r;
                pic.limb(bx, by, i, 2, bx + Math.cos(a + 2.1) * 5, by + Math.sin(a + 2.1) * 5, i, 0.4, 1.1, BONE);
            }
        }
        if (rise > 0.25)
        {
            final double r = 9.2 + 2.2 * open;
            final double hx = px + Math.cos(a) * 4;
            final double hy = py + Math.sin(a) * 4;
            pic.ball(hx, hy, 40, 6.5, r, a, 1.08, SHELL);
            final double mx = hx + Math.cos(a) * 3.4;
            final double my = hy + Math.sin(a) * 3.4;
            pic.ball(mx, my, 52, 2.6 + 3.6 * open, r * 0.82, a, 0.03, (t, s, x, y) -> -0.2);
            for (int i = 0; i < 9; i++)
            {
                final double k = i / 9.0 * 2 * Math.PI;
                final double rx = Math.cos(k) * (2.8 + 3.4 * open);
                final double ry = Math.sin(k) * r * 0.84;
                final double tx = mx + Math.cos(a) * rx - Math.sin(a) * ry;
                final double ty = my + Math.sin(a) * rx + Math.cos(a) * ry;
                pic.limb(tx, ty, 62, 1.5, mx * 0.55 + tx * 0.45 + Math.cos(a) * 2, my * 0.55 + ty * 0.45 + Math.sin(a) * 2, 64, 0.5, 1.35, BONE);
            }
        }
        // Heap of sand around it
        for (int x = 0; x < 80; x++)
        {
            final double u = (x - 43) / 29.0;
            final double high = rise <= 0 ? 0 : (7 + 3 * noise(x / 4.0, rise * 5, 0, 44)) * Math.max(0, 1 - u * u) * Math.min(1, rise * 4);
            for (int y = (int) (80 - high); y < 80; y++)
            {
                pic.dot(x, y, 90, 0.66 - (y - 80 + high) * 0.05 + 0.5 * (noise(x / 2.0, y, 0, 45) - 0.5));
            }
        }
        for (int i = 0; i < 16 && rise > 0 && rise < 0.8; i++)
        {
            final double k = hash(i, (int) (rise * 100), 46);
            pic.dot((int) (43 + (hash(i, 1, 47) - 0.5) * 66), (int) (74 - k * 34 * Math.min(1, rise * 3)), 95, 0.8 - 0.4 * hash(i, 3, 46));
        }
        return finish(pic);
    }

    /** Scarab, 48 x 32, feet at the line 26. */
    static Plane scarab(double phase)
    {
        final Pic pic = new Pic(48, 32);
        for (int far = 1; far >= 0; far--)
        {
            for (int i = 0; i < 3; i++)
            {
                final double p = phase * 2 * Math.PI + i * 2.1 + far * Math.PI;
                final double lift = Math.max(0, Math.sin(p)) * 2.4;
                final double fx = 9 + i * 10 + Math.cos(p) * 2.6 + far * 2;
                final double hip = 14 + i * 5;
                pic.limb(hip, 19, far == 0 ? 10 : -10, 1.7, mix(hip, fx, 0.6), 17 - lift, far == 0 ? 11 : -10, 1.5, far == 0 ? 1 : 0.4, SHELL);
                pic.limb(mix(hip, fx, 0.6), 17 - lift, far == 0 ? 11 : -10, 1.4, fx, 26 - lift - far, far == 0 ? 11 : -10, 0.7, far == 0 ? 1 : 0.4, SHELL);
            }
        }
        final double y = 14.5 + 0.5 * Math.sin(phase * 4 * Math.PI);
        pic.ball(23, y, 0, 12.5, 8.6, 0.05, 1.05, (t, s, x, yy) -> Math.abs(s - 0.18 + 0.2 * t) < 0.09 ? -0.5 : 0.20 * (noise(t * 12, s * 2, 0, 48) - 0.5)
                                                                                          + (Math.abs(s + 0.45) < 0.13 ? 0.25 : 0));
        pic.ball(11.5, y + 1.5, 3, 5.4, 6.2, 0.1, 0.95, SHELL);
        pic.ball(6.8, y + 3.5, 4, 3.4, 3.6, 0, 1, SHELL);
        double px = 6;
        double py = y + 2;
        double a = Math.PI + 0.5;
        for (int i = 0; i < 4; i++)
        {
            final double nx = px + Math.cos(a) * 2.8;
            final double ny = py + Math.sin(a) * 2.8;
            pic.limb(px, py, 8, 1.7 - 0.3 * i, nx, ny, 8, 1.4 - 0.3 * i, 1.2, BONE);
            px = nx;
            py = ny;
            a += 0.45;
        }
        pic.dot(5, (int) Math.round(y + 3), 40, 1.2);
        return finish(pic);
    }

    /** Vulture, 96 x 80. */
    static Plane vulture(double phase)
    {
        final Pic pic = new Pic(96, 80);
        final double beat = Math.sin(phase * 2 * Math.PI);
        final double y = 49 - 3 * beat;
        for (int far = 1; far >= 0; far--)
        {
            final double tone = far == 0 ? 1 : 0.45;
            final double z = far == 0 ? 20 : -20;
            final double sx = 37 + far * 5;
            final double up = -0.2 - 0.95 * beat;
            final double ex = sx + 4 + Math.cos(up) * 10;
            final double ey = y - 4 + Math.sin(up) * 12;
            final double tip = up * 0.8 - 0.25 - 0.35 * Math.cos(phase * 2 * Math.PI);
            final double wx = ex + Math.cos(tip) * 13;
            final double wy = ey + Math.sin(tip) * 13;
            for (int i = 0; i < 13; i++)
            {
                final double t = i / 12.0;
                final double bx = t < 0.5 ? mix(sx, ex, t * 2) : mix(ex, wx, t * 2 - 1);
                final double by = t < 0.5 ? mix(y - 4, ey, t * 2) : mix(ey, wy, t * 2 - 1);
                final double fa = mix(1.35 + 0.2 * beat, tip + 0.10, Math.pow(t, 1.5));
                final double fl = mix(11, 19, t);
                pic.limb(bx, by, z - i * 0.6, 2.5, bx + Math.cos(fa) * fl, by + Math.sin(fa) * fl, z - 3 - i, 1.0, tone * 0.85,
                         (q, s, u, v) -> (s > 0.25 ? -0.28 : 0.10) - 0.12 * q);
            }
            pic.limb(sx, y - 4, z + 4, 3.6, ex, ey, z + 4, 2.9, tone, SHELL);
            pic.limb(ex, ey, z + 4, 2.9, wx, wy, z + 4, 1.6, tone, SHELL);
        }
        for (int i = -2; i <= 2; i++)
        {
            pic.limb(50, y + 2, -2, 2.6, 64, y + 6 + i * 2.4, -2 - Math.abs(i), 1.2, 0.8, (q, s, u, v) -> s > 0.3 ? -0.2 : 0.05);
        }
        pic.ball(41, y, 4, 12.5, 7.4, 0.12, 1, (t, s, u, v) -> 0.45 * (noise(u / 3.0, v / 1.6, 0, 49) - 0.5));
        // Bare neck and head
        double px = 31;
        double py = y - 1;
        double a = Math.PI + 0.1;
        for (int i = 0; i < 5; i++)
        {
            final double nx = px + Math.cos(a) * 3.4;
            final double ny = py + Math.sin(a) * 3.4;
            pic.limb(px, py, 8, 3.8 - 0.35 * i, nx, ny, 8, 3.4 - 0.35 * i, 1.05, (t, s, u, v) -> t > 0.7 ? -0.12 : 0.1);
            px = nx;
            py = ny;
            a += i < 2 ? 0.40 : -0.42;
        }
        pic.ball(30, y - 1, 12, 4, 5.2, 0.4, 1.2, (t, s, u, v) -> 0.4 * (noise(u / 1.5, v / 1.5, 0, 56) - 0.5) + 0.1);
        pic.ball(px - 2, py, 12, 4.8, 3.9, 0.1, 1.05, SHELL);
        pic.limb(px - 5, py + 0.5, 12, 2.4, px - 10, py + 2, 12, 1.4, 1.3, BONE);
        pic.limb(px - 10, py + 2, 12, 1.4, px - 10.5, py + 5, 12, 0.6, 1.2, BONE);
        pic.dot((int) Math.round(px - 3), (int) Math.round(py - 1), 60, -0.5);
        for (int i = 0; i < 2; i++)
        {
            pic.limb(42 + i * 4, y + 5, 6 - i * 10, 2, 46 + i * 4, y + 12, 6 - i * 10, 1.1, 1, SHELL);
            pic.limb(46 + i * 4, y + 12, 6 - i * 10, 1, 43 + i * 4, y + 15, 6 - i * 10, 0.6, 1.2, BONE);
            pic.limb(46 + i * 4, y + 12, 6 - i * 10, 1, 48 + i * 4, y + 15, 6 - i * 10, 0.6, 1.2, BONE);
        }
        return finish(pic);
    }

    // Colours: four bits per component, as the machine

    record Stop(double line, int color)
    {
    }

    static double[] rgb(int color)
    {
        return new double[]
        {
            color >> 8 & 15, color >> 4 & 15, color & 15
        };
    }

    static double[] between(List<Stop> stops, double line)
    {
        int i = 0;
        while (i < stops.size() - 2 && line > stops.get(i + 1).line)
        {
            i++;
        }
        final double t = clamp((line - stops.get(i).line) / (stops.get(i + 1).line - stops.get(i).line), 0, 1);
        final double[] a = rgb(stops.get(i).color);
        final double[] b = rgb(stops.get(i + 1).color);
        return new double[]
        {
            mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)
        };
    }

    static int pack(double[] c, double add)
    {
        return (int) clamp(Math.floor(c[0] + add), 0, 15) << 8 | (int) clamp(Math.floor(c[1] + add), 0, 15) << 4 | (int) clamp(Math.floor(c[2] + add), 0, 15);
    }

    static int screen(int color)
    {
        return (color >> 8 & 15) * 17 << 16 | (color >> 4 & 15) * 17 << 8 | (color & 15) * 17;
    }

    static int mean(int a, int b)
    {
        return ((a >> 16 & 255) + (b >> 16 & 255)) / 2 << 16 | ((a >> 8 & 255) + (b >> 8 & 255)) / 2 << 8 | ((a & 255) + (b & 255)) / 2;
    }

    /** Fade of the colours under the quicksand, in the form of the game: a digit per component, subtracted when its bit 14, 13 or 12 is set. */
    static final int FADE = 0x7233;

    static int faded(int color)
    {
        final int r = (color >> 8 & 15) + ((FADE & 0x4000) != 0 ? -1 : 1) * (FADE >> 8 & 15);
        final int g = (color >> 4 & 15) + ((FADE & 0x2000) != 0 ? -1 : 1) * (FADE >> 4 & 15);
        final int b = (color & 15) + ((FADE & 0x1000) != 0 ? -1 : 1) * (FADE & 15);
        return (int) clamp(r, 0, 15) << 8 | (int) clamp(g, 0, 15) << 4 | (int) clamp(b, 0, 15);
    }

    /**
     * A theme: the same pictures with other lists of colours, as the three stages of the swamp. Lines are counted from the top of
     * the mountains. From its line 32 the sky is behind the mountains and the plain and is never seen: it holds the colours of the
     * sun or the moon, which takes the sky "offsets" lines lower than its own, as the moon of the game does.
     */
    record Theme(String name, String body, int[] offsets, List<Stop> sky, List<List<Stop>> clouds, int[] rockTop, int[] rockLow, List<List<Stop>> plain,
                 int[][] tiles, int[] waves, int sand)
    {
    }

    private static List<Stop> stops(double... values)
    {
        final List<Stop> list = new ArrayList<>();
        for (int i = 0; i < values.length; i += 2)
        {
            list.add(new Stop(values[i], (int) values[i + 1]));
        }
        return list;
    }

    static final Theme DUSK = new Theme("dusk", "moon", new int[] {130, 100, 36},
                                        stops(-160, 0x102, -120, 0x214, -84, 0x427, -52, 0x738, -28, 0xb36, -10, 0xe54, 0, 0xf73, 14, 0xfa4, 31, 0xfc6, 32, 0x96b,
                                              60, 0xcbe, 90, 0xfef, 191, 0xfff),
                                        List.of(stops(-160, 0x536, -90, 0x857, -40, 0xe86, 0, 0xfc8), stops(-160, 0x425, -90, 0x646, -40, 0xc55, 0, 0xf95),
                                                stops(-160, 0x213, -90, 0x435, -40, 0x845, 0, 0xb56)),
                                        new int[] {0xfd9, 0xfa6, 0xe75, 0xc55, 0x945, 0x634, 0x423}, new int[] {0xc9b, 0xa7a, 0x869, 0x758, 0x647, 0x536, 0x425},
                                        List.of(stops(0, 0xe97, 50, 0xb65, 127, 0x633), stops(0, 0xc75, 50, 0x944, 127, 0x422), stops(0, 0x846, 50, 0x523, 127, 0x201)),
                                        new int[][] {{0xfda, 0xe96, 0xc64, 0x943, 0x623, 0x312}, {0xfc9, 0xe85, 0xb53, 0x833, 0x522, 0x312},
                                                     {0xfb8, 0xd74, 0xa43, 0x723, 0x412, 0x202}, {0xe96, 0xb53, 0x832, 0x512, 0x302, 0x201}},
                                        new int[] {0xe96, 0xb64, 0x843}, 0x633);
    static final Theme DAY = new Theme("day", "sun", new int[] {130, 100, 70},
                                       stops(-160, 0x04a, -110, 0x16c, -64, 0x28d, -32, 0x5ad, -14, 0x9ce, -4, 0xdec, 0, 0xfdb, 20, 0xfc8, 31, 0xfc7, 32, 0xfd7,
                                             60, 0xfe9, 90, 0xffd, 191, 0xfff),
                                       List.of(stops(-160, 0xfff, -40, 0xfff, 0, 0xffe), stops(-160, 0xbdf, -60, 0xcde, 0, 0xfdb), stops(-160, 0x7ad, -60, 0x9bc, 0, 0xda9)),
                                       new int[] {0xffd, 0xfd9, 0xeb6, 0xc85, 0x964, 0x643, 0x432}, new int[] {0xedc, 0xdcb, 0xcb9, 0xba8, 0xa98, 0x987, 0x876},
                                       List.of(stops(0, 0xfda, 60, 0xeb7, 127, 0xb85), stops(0, 0xeb8, 60, 0xc95, 127, 0x963), stops(0, 0xb86, 60, 0x853, 127, 0x532)),
                                       new int[][] {{0xffe, 0xfd9, 0xeb6, 0xb84, 0x853, 0x432}, {0xffd, 0xfd8, 0xea5, 0xb73, 0x842, 0x422},
                                                    {0xfec, 0xec7, 0xd94, 0xa63, 0x742, 0x421}, {0xfda, 0xeb6, 0xc84, 0x952, 0x632, 0x311}},
                                       new int[] {0xfda, 0xda7, 0xa74}, 0x964);
    static final Theme DAWN = new Theme("dawn", "sun", new int[] {130, 100, 70},
                                        stops(-160, 0x86c, -110, 0x67d, -64, 0x6ad, -32, 0x8cc, -12, 0xcdb, -3, 0xeda, 0, 0xfe8, 16, 0xfc6, 31, 0xfb6, 32, 0xfc5,
                                              60, 0xfd8, 90, 0xffc, 191, 0xfff),
                                        List.of(stops(-160, 0xedf, -50, 0xfef, 0, 0xfff), stops(-160, 0xb9d, -50, 0xecd, 0, 0xfd9), stops(-160, 0x86b, -50, 0xb9b, 0, 0xea8)),
                                        new int[] {0xfff, 0xfdc, 0xeba, 0xc98, 0x977, 0x656, 0x435}, new int[] {0xdde, 0xccd, 0xbbc, 0xaab, 0x99a, 0x889, 0x778},
                                        List.of(stops(0, 0xfdc, 60, 0xdba, 127, 0xa87), stops(0, 0xdba, 60, 0xb98, 127, 0x866), stops(0, 0xa89, 60, 0x767, 127, 0x434)),
                                        new int[][] {{0xffe, 0xfcb, 0xd98, 0xa66, 0x745, 0x423}, {0xfed, 0xecb, 0xc97, 0x965, 0x644, 0x423},
                                                     {0xfdc, 0xeb9, 0xc86, 0x955, 0x643, 0x322}, {0xeca, 0xc97, 0xa75, 0x754, 0x533, 0x312}},
                                        new int[] {0xfdc, 0xcb9, 0x987}, 0x866);
    static final List<Theme> THEMES = List.of(DUSK, DAY, DAWN);

    /** The three lists of a theme in the form of the game, and the colours they leave on each line. */
    static final class Lists
    {
        final Theme theme;
        final int height;
        /** Sky: entry = line + 160. Two colours, shown in turn. */
        final int[][] sky = new int[SKY_ENTRIES][2];
        /** Tiles, as a `.FOR`: colour number and value of each entry, 0 for an empty one. Entry k is for the line k - 16 of the map. */
        final int[][] front;
        /** Second playfield, as a `.BCK`: entry k is for the line k - 192 of the background. Numbers 1 to 7 are the colours 9 to 15. */
        final int[][] behind = new int[BCK_ENTRIES][2];
        /** Colours 1 to 6 on each line of the map. */
        final int[][] tiles;
        /** Colours 1 to 7 of the second playfield on each line, from 160 lines above the mountains. */
        final int[][] back = new int[SKY_ENTRIES][8];
        final int[] rock = new int[8];
        final int[] plain = new int[4];

        /** height: the one of the map, in lines. The list of the tiles is as long as the map, plus 32. */
        Lists(Theme theme, int height)
        {
            this.theme = theme;
            this.height = height;
            front = new int[height + 32][2];
            tiles = new int[height][7];
            for (int e = 0; e < SKY_ENTRIES; e++)
            {
                final double[] c = between(theme.sky, e - ABOVE);
                sky[e][0] = pack(c, 0.25);
                sky[e][1] = pack(c, 0.75);
            }
            int[] now = new int[7];
            for (int c = 1; c < 7; c++)
            {
                now[c] = tile(c, 0);
            }
            for (int k = 32; k < front.length; k++)
            {
                front[k][0] = (k - 32) % 6 + 1;
                front[k][1] = tile(front[k][0], k - 16);
            }
            for (int line = 0; line < height; line++)
            {
                now[front[line + 16][0]] = front[line + 16][1];
                now[0] = 0;
                tiles[line] = now.clone();
            }
            for (int c = 1; c < 8; c++)
            {
                rock[c] = rock(c, 0);
            }
            for (int c = 1; c < 4; c++)
            {
                plain[c] = pack(between(theme.plain.get(c - 1), 0), 0.5);
            }
            for (int k = 32; k < BCK_ENTRIES; k++)
            {
                final int line = k - 32 - ABOVE;
                if (line < 0)
                {
                    behind[k][0] = (k - 32) % 3 + 1;
                    behind[k][1] = pack(between(theme.clouds.get(behind[k][0] - 1), line), 0.5);
                }
                else if (line < FAR_H + NEAR_H)
                {
                    behind[k][0] = line % 7 + 1;
                    behind[k][1] = rock(behind[k][0], line);
                }
                else
                {
                    behind[k][0] = (line - FAR_H - NEAR_H) % 3 + 1;
                    behind[k][1] = pack(between(theme.plain.get(behind[k][0] - 1), line - FAR_H - NEAR_H), 0.5);
                }
            }
            now = new int[8];
            for (int c = 1; c < 4; c++)
            {
                now[c] = pack(between(theme.clouds.get(c - 1), -ABOVE), 0.5);
            }
            for (int e = 0; e < SKY_ENTRIES; e++)
            {
                if (e == ABOVE)
                {
                    System.arraycopy(rock, 1, now, 1, 7);
                }
                if (e == ABOVE + FAR_H + NEAR_H)
                {
                    System.arraycopy(plain, 1, now, 1, 3);
                }
                now[behind[e + 32][0]] = behind[e + 32][1];
                now[0] = 0;
                back[e] = now.clone();
            }
        }

        private int tile(int color, int line)
        {
            final int[][] sets = theme.tiles;
            final double at = clamp(line, 0, height - 1) / (height - 1.0) * (sets.length - 1);
            final int i = (int) Math.min(sets.length - 2, Math.floor(at));
            final double[] a = rgb(sets[i][color - 1]);
            final double[] b = rgb(sets[i + 1][color - 1]);
            final double t = at - i;
            return pack(new double[]
            {
                mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)
            }, 0.5);
        }

        private int rock(int color, int line)
        {
            final double[] a = rgb(theme.rockTop[color - 1]);
            final double[] b = rgb(theme.rockLow[color - 1]);
            final double t = step(8, 62, line);
            return pack(new double[]
            {
                mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)
            }, 0.5);
        }

        /** Colour of the sky as the eye sees it, both frames mixed. */
        int skyAt(int entry)
        {
            final int[] pair = sky[(int) clamp(entry, 0, SKY_ENTRIES - 1)];
            return mean(screen(pair[0]), screen(pair[1]));
        }
    }

    // Layers

    static final int[] BANDS =
    {
        33, 29, 21, 19, 13, 13
    };

    /** Six bands of heaped clouds with flat bases and thin streaks, the biggest at the top, as the clouds of the swamp. Colours 1, light, to 3. */
    static Plane clouds()
    {
        final Plane one = new Plane(LAYER_P, CLOUDS_H);
        final int[] counts =
        {
            3, 3, 4, 5, 6, 7
        };
        int top = 0;
        for (int band = 0; band < BANDS.length; band++)
        {
            final int h = BANDS[band];
            final int base = top + h - 2;
            final List<double[]> puffs = new ArrayList<>();
            final List<double[]> wisps = new ArrayList<>();
            for (int i = 0; i < counts[band]; i++)
            {
                final int key = band * 9 + i;
                if (hash(i, band, 410) < 0.22)
                {
                    continue;
                }
                final double cx = LAYER_P * (i + 0.20 + 0.60 * hash(i, band, 400)) / counts[band];
                final double high = (h - 5) * (0.58 + 0.42 * hash(i, band, 401));
                final double wide = high * (2.0 + 1.1 * hash(i, band, 407));
                final int count = 3 + (int) (2.99 * hash(i, band, 408));
                for (int j = 0; j < count; j++)
                {
                    final double u = (j + 0.5) / count;
                    final double r = Math.max(2, high * (0.30 + 0.26 * Math.sin(Math.PI * u)) * (0.85 + 0.35 * hash(j, key, 402)));
                    puffs.add(new double[] {cx + (u - 0.5) * wide * 0.85, base - r * 0.80, r});
                }
                final double r = Math.max(2.2, high * 0.50);
                puffs.add(new double[] {cx + (hash(i, band, 409) - 0.5) * wide * 0.30, base - high + r, r});
                for (int j = 0; j < 3; j++)
                {
                    wisps.add(new double[] {cx + (hash(j, key, 403) - 0.5) * (wide + 40), base - (int) (h * 0.45 * hash(j, key, 404)), 3 + 8 * hash(j, key, 405)});
                }
            }
            for (int y = top + 1; y <= base; y++)
            {
                for (int x = 0; x < LAYER_P; x++)
                {
                    double lit = -9;
                    double near = 9;
                    for (double[] puff : puffs)
                    {
                        for (int turn = -1; turn <= 1; turn++)
                        {
                            final double dx = x - puff[0] - turn * LAYER_P;
                            final double dy = y - puff[1];
                            final double d = Math.hypot(dx, dy) / puff[2];
                            near = Math.min(near, (d - 1) * puff[2]);
                            if (d < 1)
                            {
                                lit = Math.max(lit, -dy / puff[2] * 0.80 - dx / puff[2] * 0.45 + (1 - d) * 0.30);
                            }
                        }
                    }
                    if (lit > -9)
                    {
                        final double v = lit + (((x ^ y) & 1) - 0.5) * 0.20 - (y >= base ? 0.9 : y == base - 1 ? 0.35 : 0);
                        one.set(x, y, v > 0.20 ? 1 : v > -0.34 ? 2 : 3);
                    }
                    else if (near < 1.5 && ((x + y) & 1) == 0 && hash(x, y, 406) < 0.40)
                    {
                        one.set(x, y, 2);
                    }
                    else
                    {
                        for (double[] wisp : wisps)
                        {
                            final double dx = Math.abs(Math.floorMod((int) (x - wisp[0] + LAYER_P / 2), LAYER_P) - LAYER_P / 2);
                            if (y == (int) wisp[1] && dx < wisp[2])
                            {
                                one.set(x, y, dx < wisp[2] * 0.5 ? 2 : 3);
                            }
                        }
                    }
                }
            }
            top += h;
        }
        return repeat(one);
    }
    private static Plane repeat(Plane one)
    {
        final Plane out = new Plane(LAYER_W, one.h);
        for (int i = 0; i < 3; i++)
        {
            out.put(one, i * LAYER_P, 0);
        }
        return out;
    }

    /** Layers of sandstone that follow the rock, with cracks. */
    static Skin waves(int seed)
    {
        return (t, s, x, y) -> 0.20 * Math.sin(y * 1.05 + 2.4 * s + 3 * noise(x / 8.0, y / 9.0, 32, seed)) + 0.24 * (noise(x / 4.0, y / 2.2, 64, seed + 1) - 0.5)
                               - (noise(x / 4.0, y / 6.0, 64, seed + 2) > 0.83 ? 0.30 : 0);
    }

    /** Peak that curls over as a wave: the mountains of the swamp and of the volcano have this shape. */
    static void horn(Pic pic, double bx, double by, double wide, double high, double way, double z, int seed)
    {
        final Skin skin = waves(seed);
        for (int turn = -1; turn <= 1; turn++)
        {
            double px = bx + turn * LAYER_P;
            double py = by;
            double a = -Math.PI / 2 - way * 0.16;
            double r = wide;
            final int parts = 16;
            final double length = high * 1.10 / parts;
            pic.ball(px, by + 1, z - 1, wide * 2.1, high * 0.20, 0, 1, skin);
            for (int i = 1; i <= parts; i++)
            {
                final double t = (double) i / parts;
                a += way * (0.015 + 0.36 * t * t * t);
                final double nx = px + Math.cos(a) * length;
                final double ny = py + Math.sin(a) * length;
                final double nr = Math.max(0.6, wide * Math.pow(1 - t, 0.80));
                pic.limb(px, py, z, r, nx, ny, z, nr, 1, skin);
                px = nx;
                py = ny;
                r = nr;
            }
        }
    }

    /** Far mountains, 51 lines: a dark range, then peaks that curl, then low hills. Colours 1, light, to 7. */
    static Plane far()
    {
        final Plane one = new Plane(LAYER_P, FAR_H);
        // A low range far away, in the two darkest colours: no hole from its line 30 on
        for (int x = 0; x < LAYER_P; x++)
        {
            final double ridge = 29 - 7 * fbm(x / 32.0, 0, LAYER_P / 32, 420, 2) - 3 * Math.max(0, noise(x / 8.0, 1, LAYER_P / 8, 421) - 0.6) * 6;
            for (int y = (int) ridge; y < FAR_H; y++)
            {
                one.set(x, y, y - ridge < 1.2 || noise(x / 4.0 + (y - ridge) * 0.4, y / 3.0, LAYER_P / 4, 423) > 0.70 ? 5 : 6);
            }
        }
        final double[][] back =
        {
            {14, 7, 30, -1}, {46, 10, 41, 1}, {84, 6, 25, 1}, {118, 11, 45, -1}, {154, 7, 29, -1}, {178, 5, 20, 1}, {206, 9, 37, 1}, {240, 7, 27, -1}
        };
        final Pic behind = new Pic(LAYER_P, FAR_H);
        for (double[] h : back)
        {
            horn(behind, h[0], FAR_H + 2, h[1], h[2], h[3], 0, 430 + (int) h[0]);
        }
        behind.relief(0.25);
        final Plane dark = behind.colors(0.9, false);
        for (int i = 0; i < dark.data.length; i++)
        {
            if (dark.data[i] != 0)
            {
                one.data[i] = (byte) (4 + (dark.data[i] - 1) / 2);
            }
        }
        final double[][] front =
        {
            {8, 12, 30, 1}, {62, 15, 50, 1}, {96, 7, 22, -1}, {138, 13, 42, -1}, {188, 9, 27, 1}, {236, 14, 46, -1}
        };
        final Pic peaks = new Pic(LAYER_P, FAR_H);
        for (double[] h : front)
        {
            horn(peaks, h[0], FAR_H + 3, h[1], h[2], h[3], h[2], 440 + (int) h[0]);
        }
        peaks.relief(0.30);
        final Plane light = peaks.colors(0.9, false);
        for (int i = 0; i < light.data.length; i++)
        {
            if (light.data[i] != 0)
            {
                one.data[i] = (byte) Math.min(6, light.data[i]);
            }
        }
        // Low hills of sand in front
        for (int x = 0; x < LAYER_P; x++)
        {
            final double n = fbm(x / 64.0, 3, LAYER_P / 64, 450, 2);
            final double next = fbm((x + 3) / 64.0, 3, LAYER_P / 64, 450, 2);
            final double top = 40 + 9 * (n - 0.5) * 2;
            for (int y = (int) Math.ceil(top); y < FAR_H; y++)
            {
                final double d = y - top;
                final double v = 0.58 + (n - next) * 9 - 0.035 * d + 0.20 * (noise(x / 8.0 + d * 0.3, d / 1.5, 32, 451) - 0.5) + (d < 1 ? 0.22 : 0);
                one.set(x, y, Math.min(5, level(v, x, y, 1.1)));
            }
        }
        return repeat(one);
    }

    /** Near strip, 13 lines: dunes and teeth of rock, no hole. */
    static Plane near()
    {
        final Plane one = new Plane(LAYER_P, NEAR_H);
        for (int x = 0; x < LAYER_P; x++)
        {
            final double n = fbm(x / 32.0, 5, LAYER_P / 32, 460, 2);
            final double next = fbm((x + 2) / 32.0, 5, LAYER_P / 32, 460, 2);
            final double top = 5.5 + 7 * (n - 0.5) * 1.6;
            final double rock = noise(x / 4.0, 7, 64, 461);
            final double tooth = rock > 0.70 ? (rock - 0.70) * 34 : 0;
            for (int y = 0; y < NEAR_H; y++)
            {
                final double d = y - top;
                if (d < -tooth)
                {
                    one.set(x, y, 5);
                }
                else if (d < 0)
                {
                    one.set(x, y, noise(x / 2.0, y / 2.0, 128, 462) > 0.62 ? 5 : 6);
                }
                else
                {
                    final double v = 0.62 + (n - next) * 8 - 0.03 * d + 0.22 * (noise(x / 8.0 + d * 0.4, d / 1.4, 32, 463) - 0.5) + (d < 1 ? 0.25 : 0);
                    one.set(x, y, Math.min(5, level(v, x, y, 1.1)));
                }
            }
        }
        return repeat(one);
    }

    /** Dry cracked ground seen from near to far, as the lava: the line n is 161 + 4 n wide, so the picture slides as the marsh does. */
    static Plane plain()
    {
        final Plane out = new Plane(LAYER_W, PLAIN_H);
        for (int n = 0; n < PLAIN_H; n++)
        {
            for (int x = 0; x < out.w; x++)
            {
                out.set(x, n, cracked(x * 256.0 / (161 + 4 * n), n, x));
            }
        }
        return out;
    }

    private static int cracked(double across, int n, int x)
    {
        final double deep = 5200.0 / (n + 34);
        final double[] c = cells(across, deep * 1.2, 16, 16, 8, 470);
        final double edge = (c[1] - c[0]) * (2.2 + n * 0.055);
        if (edge < 0.42)
        {
            return 3;
        }
        // Ripples of sand on the plates, and plates of two tones
        final double ripple = Math.sin(deep * 1.7 + 3 * noise(across / 16, deep / 9, 8, 471));
        final double v = (c[2] < 0.5 ? 0.62 : 0.40) + 0.10 * ripple - (edge < 0.8 ? 0.18 : 0) + (-c[3] * 0.5 - c[4] * 0.7) * 0.5 + (((x ^ n) & 1) - 0.5) * 0.14;
        return v > 0.5 ? 1 : 2;
    }

    static final int BODY = 32;

    /** Sun, 32 x 32: 1 the heart, 2 its edge, 3 a ring that melts in the sky. */
    static Plane sun()
    {
        final Plane out = new Plane(BODY, BODY);
        for (int y = 0; y < BODY; y++)
        {
            for (int x = 0; x < BODY; x++)
            {
                final double d = Math.hypot(x - 15.5, y - 15.5);
                if (d < 10.2)
                {
                    out.set(x, y, d > 9.2 && ((x ^ y) & 1) == 0 ? 2 : 1);
                }
                else if (d < 13.2)
                {
                    out.set(x, y, d > 12.2 && ((x ^ y) & 1) == 0 ? 3 : 2);
                }
                else if (d < 16 && (d < 14.6 || ((x ^ y) & 1) == 0))
                {
                    out.set(x, y, 3);
                }
            }
        }
        return out;
    }

    /** Moon, 32 x 32, a crescent: 1 lit, 2 the grey between, 3 the dark side, hardly seen. */
    static Plane moon()
    {
        final Plane out = new Plane(BODY, BODY);
        for (int y = 0; y < BODY; y++)
        {
            for (int x = 0; x < BODY; x++)
            {
                final double d = Math.hypot(x - 15.5, y - 15.5);
                if (d < 14.5)
                {
                    final double shade = Math.hypot(x - 21.5, y - 12.5);
                    final boolean crater = noise(x / 3.2, y / 3.2, 0, 480) > 0.74;
                    out.set(x, y, shade < 13.2 ? 3 : shade < 14.6 && ((x ^ y) & 1) == 0 || crater ? 2 : 1);
                }
            }
        }
        return out;
    }

    /** Surface of the quicksand: 7 pictures of 32 x 16, as the waves of the water. 1 the crest, 2, 3. */
    static Plane wave(int frame)
    {
        final Plane out = new Plane(32, 16);
        final double p = frame / 7.0 * 2 * Math.PI;
        for (int x = 0; x < 32; x++)
        {
            final double a = x / 32.0 * 2 * Math.PI;
            final double top = 6.2 + 1.5 * Math.sin(a + p) + 0.9 * Math.sin(2 * a - p);
            final double slope = Math.cos(a + p) * 1.5 + Math.cos(2 * a - p) * 1.8;
            for (int y = (int) Math.ceil(top); y < 16; y++)
            {
                final double d = y - top;
                if (d < 1)
                {
                    out.set(x, y, slope > 1.4 ? 2 : 1);
                }
                else if (d < 3.4 + 1.2 * Math.sin(a * 3 + p))
                {
                    out.set(x, y, 2);
                }
                else if (d < 7 || ((x ^ y) & 1) == 0 && d < 10)
                {
                    out.set(x, y, 3);
                }
            }
        }
        return out;
    }

    /** Bubble that grows then bursts: 8 pictures of 16 x 16, in the colours of the waves. */
    static Plane bubble(int frame)
    {
        final Plane out = new Plane(16, 16);
        if (frame < 6)
        {
            final double r = 1.4 + frame * 0.95;
            for (int y = 0; y < 13; y++)
            {
                for (int x = 0; x < 16; x++)
                {
                    final double d = Math.hypot(x - 7.5, (y - 12) * 1.05) / r;
                    if (d < 1)
                    {
                        final double lit = Math.hypot(x - 7.5 + r * 0.35, y - 12 + r * 0.55) / r;
                        out.set(x, y, d > 0.80 ? 3 : lit < 0.30 ? 1 : 2);
                    }
                }
            }
        }
        else
        {
            for (int i = 0; i < 9; i++)
            {
                final double a = -Math.PI * i / 8;
                final double r = frame == 6 ? 5.5 : 7.4;
                out.set((int) Math.round(7.5 + Math.cos(a) * r), (int) Math.round(11 + Math.sin(a) * r * 0.9 + (frame - 6) * 1.5), i % 3 == 0 ? 1 : 2);
            }
        }
        return out;
    }

    /** Speed of each band of clouds, pixels per frame, and where it starts: the values of the swamp, from the top. */
    static final double[] SPEEDS =
    {
        1.5, 4 / 3.0, 1.0, 2 / 3.0, 0.5, 1 / 3.0
    };
    static final int[] STARTS =
    {
        111, 12, 73, 142, 45, 30
    };

    // Tiles. The number of a tile of the ground can be computed from the place of its cell: see README

    /** The picture of the ground repeats every 12 cells: "phase" is the column modulo 12. */
    static final int PHASES = PERIOD / 16;
    /** Rows of cells with a picture under a flat surface; under a slope, one more. Below: black. */
    static final int DEPTH = 8;
    static final int FLAT = 1;
    static final int FILL = FLAT + DEPTH * PHASES;
    static final int CLIFF_LEFT = FILL + 1;
    static final int CLIFF_RIGHT = CLIFF_LEFT + DEPTH * PHASES;
    static final int RISE = CLIFF_RIGHT + DEPTH * PHASES;
    static final int FALL = RISE + 2 * (DEPTH + 1) * PHASES;
    static final int WALL_LEFT = FALL + 2 * (DEPTH + 1) * PHASES;
    static final int WALL_RIGHT = WALL_LEFT + 1;
    static final int CEILING = WALL_RIGHT + 1;
    static final int CEILING_LEFT = CEILING + PHASES;
    static final int CEILING_RIGHT = CEILING_LEFT + PHASES;
    static final int THORN = CEILING_RIGHT + PHASES;
    static final int PIECES = THORN + PHASES;

    /** Scenery or floating stone: a block of cells placed as a whole. "numbers": tile of each cell, row by row, 0 for none. */
    record Piece(String name, boolean stone, int cols, int rows, Plane picture, int[] numbers)
    {
    }

    /** A piece on a stage: its left column, and the row of the ground it stands on; for a stone, its own first row. */
    record Stamp(String piece, int col, int row)
    {
    }

    /** A stage as its author gives it. thorns: first column, number of groups of 3 cells, row of the flat ground. */
    record Layout(String name, int cols, int rows, List<Land> lands, List<Stamp> stamps, int[][] thorns)
    {
    }

    /** Sprouts of the thorns in the first lines of a cell: the only difference between a tile "thorn" and the flat one. */
    static void sprouts(Plane plane, int x, int y)
    {
        final int[][] dots =
        {
            {3, 0, 1}, {3, 1, 1}, {3, 2, 1}, {4, 1, 3}, {4, 2, 3}, {11, 0, 1}, {11, 1, 1}, {12, 1, 3}
        };
        for (int[] dot : dots)
        {
            plane.set(x + dot[0], y + dot[1], dot[2]);
        }
    }

    /** Every tile, in the order of the numbers, and the pieces made of them. */
    static final class Tileset
    {
        final List<byte[]> tiles = new ArrayList<>();
        /** Columns of tiles.tsv after the number: kind, phase or column in the piece, row, half. */
        final List<String> kinds = new ArrayList<>();
        /** Usual ground of the tile, the byte of a `.MAP`, with the flag of the tile in the third digit. */
        final List<Integer> usual = new ArrayList<>();
        final Map<String, Piece> pieces = new LinkedHashMap<>();

        Tileset()
        {
            add(new byte[256], "empty\t\t\t", 0);
            for (int row = 0; row < DEPTH; row++)
            {
                for (int p = 0; p < PHASES; p++)
                {
                    add(cell(draw(new Land(16 * p, 16 * p + 16, 16, 16, false, false, 0)), p, 1 + row), "flat\t" + p + "\t" + row + "\t", row == 0 ? 0x20 : 0);
                }
            }
            add(cell(draw(new Land(0, 16, 16, 16, false, false, 0)), 0, 1 + DEPTH), "fill\t\t\t", 0);
            for (int side = 0; side < 2; side++)
            {
                for (int row = 0; row < DEPTH; row++)
                {
                    for (int p = 0; p < PHASES; p++)
                    {
                        add(cell(draw(cliff(p, side == 0, 0)), p, 1 + row), (side == 0 ? "cliff-left\t" : "cliff-right\t") + p + "\t" + row + "\t",
                            row == 0 ? 0x20 : side == 0 ? 0x08 : 0x04);
                    }
                }
            }
            for (int way = 0; way < 2; way++)
            {
                for (int half = 0; half < 2; half++)
                {
                    for (int row = 0; row <= DEPTH; row++)
                    {
                        for (int p = 0; p < PHASES; p++)
                        {
                            final int x0 = 16 * (p - half);
                            final Land land = new Land(x0, x0 + 32, way == 0 ? 48 : 32, way == 0 ? 32 : 48, false, false, 0);
                            final int ground = way == 0 ? half == 0 ? 0x09 : 0x29 : half == 0 ? 0x21 : 0x01;
                            add(cell(draw(land), p, 2 + row), (way == 0 ? "rise\t" : "fall\t") + p + "\t" + row + "\t" + half, row == 0 ? ground : 0);
                        }
                    }
                }
            }
            add(cell(draw(cliff(0, true, 0)), 0, 1 + DEPTH), "wall-left\t\t\t", 0x08);
            add(cell(draw(cliff(0, false, 0)), 0, 1 + DEPTH), "wall-right\t\t\t", 0x04);
            for (int p = 0; p < PHASES; p++)
            {
                add(cell(draw(new Land(16 * p, 16 * p + 16, 16, 16, false, false, 12)), p, 11), "ceiling\t" + p + "\t\t", 0x10);
            }
            for (int side = 0; side < 2; side++)
            {
                for (int p = 0; p < PHASES; p++)
                {
                    add(cell(draw(cliff(p, side == 0, 12)), p, 11), (side == 0 ? "ceiling-left\t" : "ceiling-right\t") + p + "\t\t", 0x10);
                }
            }
            for (int p = 0; p < PHASES; p++)
            {
                final Plane one = new Plane(16, 16);
                System.arraycopy(tiles.get(FLAT + p), 0, one.data, 0, 256);
                sprouts(one, 0, 0);
                add(one.data, "thorn\t" + p + "\t0\t", 0x420);
            }
            check(tiles.size() == PIECES, "numbers of the ground");
            piece("tree", p -> tree(p, 160, 256, 1.2, 0.1, 3));
            piece("arch", p -> arch(p, 112, 208, 250, 112));
            piece("hoodoo", p -> hoodoo(p, 160, 256, 1, 4));
            piece("spire", p -> spire(p, 160, 256, 104, 14));
            piece("spire-small", p -> spire(p, 160, 256, 46, 15));
            piece("mound", p -> mound(p, 160, 256, 40, 61));
            piece("mound-small", p -> mound(p, 160, 256, 28, 62));
            piece("vine-a", p -> vine(p, 160, 256, 92, 0.25, 31));
            piece("vine-b", p -> vine(p, 160, 256, 70, -0.2, 32));
            piece("vine-c", p -> vine(p, 160, 256, 118, 0.15, 41));
            piece("vine-d", p -> vine(p, 160, 256, 104, -0.1, 44));
            piece("cactus", p -> cactus(p, 160, 256, 0.95, 5));
            piece("cactus-big", p -> cactus(p, 160, 256, 1.12, 8));
            piece("bones", p -> bones(p, 170, 248));
            piece("rocks-a", p -> rock(p, 160, 252, 14, 11, 24));
            piece("rocks-b", p -> rock(p, 160, 252, 12, 9, 21));
            piece("grass-a", p -> grass(p, 160, 254, 16, 18, 2));
            piece("grass-b", p -> grass(p, 160, 254, 14, 16, 1));
            piece("grass-c", p -> grass(p, 160, 254, 19, 20, 7));
            piece("thorns", p -> thorns(p, 152, 252, 5, 3));
            check(pieces.get("thorns").cols == 3, "thorns must be 3 cells wide");
            piece("ruins", p -> ruins(p, 110, 251));
            for (int cells : new int[] {2, 3, 4, 6})
            {
                final Pic pic = new Pic(cells * 16, 48);
                slab(pic, 0, 0, cells * 16, 31 + cells);
                store("stone-" + cells, true, pic.colors(1, false));
            }
        }

        private static Land cliff(int phase, boolean left, int bottom)
        {
            return left ? new Land(16 * phase, 16 * phase + 32, 16, 16, true, false, bottom) : new Land(16 * phase - 16, 16 * phase + 16, 16, 16, false, true, bottom);
        }

        private static Plane draw(Land land)
        {
            final Pic pic = new Pic(16 * (PHASES + 2), 16 * 13);
            land(pic, land, 13);
            return pic.colors(1, false);
        }

        private static byte[] cell(Plane plane, int col, int row)
        {
            final byte[] tile = new byte[256];
            for (int i = 0; i < 256; i++)
            {
                tile[i] = (byte) plane.get(col * 16 + i % 16, row * 16 + i / 16);
            }
            return tile;
        }

        private void add(byte[] tile, String kind, int ground)
        {
            tiles.add(tile);
            kinds.add(kind);
            usual.add(ground);
        }

        /** Scenery: drawn with the ground on the last line of a big picture, then cut to the cells it touches. */
        private void piece(String name, java.util.function.Consumer<Pic> painter)
        {
            final Pic pic = new Pic(320, 256);
            painter.accept(pic);
            pic.relief(0.22);
            final Plane all = pic.colors(1, true);
            int left = all.w;
            int right = 0;
            int top = all.h;
            for (int y = 0; y < all.h; y++)
            {
                for (int x = 0; x < all.w; x++)
                {
                    if (all.get(x, y) != 0)
                    {
                        left = Math.min(left, x / 16 * 16);
                        right = Math.max(right, x / 16 * 16 + 16);
                        top = Math.min(top, y / 16 * 16);
                    }
                }
            }
            check(left > 0 && right < all.w && top > 0, name + " does not fit");
            final Plane cut = new Plane(right - left, all.h - top);
            for (int y = 0; y < cut.h; y++)
            {
                for (int x = 0; x < cut.w; x++)
                {
                    cut.set(x, y, all.get(left + x, top + y));
                }
            }
            store(name, false, cut);
        }

        private void store(String name, boolean stone, Plane picture)
        {
            final int cols = picture.w / 16;
            final int rows = picture.h / 16;
            final int[] numbers = new int[cols * rows];
            for (int r = 0; r < rows; r++)
            {
                for (int c = 0; c < cols; c++)
                {
                    final byte[] tile = cell(picture, c, r);
                    boolean empty = true;
                    for (byte b : tile)
                    {
                        empty &= b == 0;
                    }
                    if (!empty)
                    {
                        numbers[r * cols + c] = tiles.size();
                        add(tile, name + "\t" + c + "\t" + r + "\t", stone && r == 0 ? 0x20 : 0);
                    }
                }
            }
            pieces.put(name, new Piece(name, stone, cols, rows, picture, numbers));
        }
    }

    /** A stage built with the tiles: number and ground of each cell, and its picture. */
    static final class Stage
    {
        final Layout layout;
        final int w;
        final int h;
        final int[][] cells;
        final int[][] ground;
        /** Every stamp, the thorns included. */
        final List<Stamp> stamps = new ArrayList<>();
        /** Put together from the tiles. */
        final Plane map;
        /** Lands and pieces drawn straight: must be the same picture. */
        final Plane direct;
        /** Lands and stones alone, to compare the surface with the cells. */
        final Plane bare;

        Stage(Layout layout, Tileset set)
        {
            this.layout = layout;
            w = layout.cols * 16;
            h = layout.rows * 16;
            cells = new int[layout.rows][layout.cols];
            ground = new int[layout.rows][layout.cols];
            final Pic front = new Pic(w, h);
            for (Land l : layout.lands)
            {
                check(l.x0 % 16 == 0 && l.x1 % 16 == 0 && l.y0 % 16 == 0 && l.y1 % 16 == 0 && l.x1 > l.x0, layout.name + ": land off the cells");
                final boolean flat = l.y0 == l.y1;
                final int c0 = l.x0 / 16;
                final int c1 = l.x1 / 16;
                check(flat || (c1 - c0) % 2 == 0 && Math.abs(l.y1 - l.y0) == (c1 - c0) * 8, layout.name + ": slope that is not of 30 degrees at " + l.x0);
                check(flat || !l.left && !l.right, layout.name + ": free side on a slope at " + l.x0);
                check(!l.left || !l.right || c1 - c0 >= 2, layout.name + ": land of one cell at " + l.x0);
                final int end = l.bottom == 0 ? layout.rows : l.bottom;
                land(front, l, layout.rows);
                for (int c = c0; c < c1; c++)
                {
                    final int i = c - c0;
                    final int phase = c % PHASES;
                    final int first = flat ? l.y0 / 16 : l.y1 < l.y0 ? l.y0 / 16 - 1 - i / 2 : l.y0 / 16 + i / 2;
                    final int deep = flat ? DEPTH : DEPTH + 1;
                    final boolean lc = l.left && c == c0;
                    final boolean rc = l.right && c == c1 - 1;
                    for (int r = first; r < end; r++)
                    {
                        final int k = r - first;
                        final int n;
                        if (l.bottom != 0 && r == end - 1)
                        {
                            check(k >= deep, layout.name + ": underside less than " + (deep + 1) + " cells under the surface at column " + c);
                            n = (lc ? CEILING_LEFT : rc ? CEILING_RIGHT : CEILING) + phase;
                        }
                        else if (k >= deep)
                        {
                            n = lc ? WALL_LEFT : rc ? WALL_RIGHT : FILL;
                        }
                        else if (flat)
                        {
                            n = (lc ? CLIFF_LEFT : rc ? CLIFF_RIGHT : FLAT) + k * PHASES + phase;
                        }
                        else
                        {
                            n = (l.y1 < l.y0 ? RISE : FALL) + i % 2 * (DEPTH + 1) * PHASES + k * PHASES + phase;
                        }
                        check(cells[r][c] == 0, layout.name + ": two lands in the cell " + c + " " + r);
                        cells[r][c] = n;
                    }
                }
            }
            final Plane lands = front.colors(1, false);
            stamps.addAll(layout.stamps);
            for (int[] thorn : layout.thorns)
            {
                for (int c = thorn[0]; c < thorn[0] + 3 * thorn[1]; c++)
                {
                    final int row = thorn[2];
                    check(cells[row][c] == FLAT + c % PHASES, layout.name + ": thorns not on flat ground at column " + c);
                    cells[row][c] = THORN + c % PHASES;
                    sprouts(lands, c * 16, row * 16);
                    if ((c - thorn[0]) % 3 == 0)
                    {
                        stamps.add(new Stamp("thorns", c, row));
                    }
                }
            }
            direct = new Plane(w, h);
            direct.put(lands, 0, 0);
            bare = new Plane(w, h);
            bare.put(lands, 0, 0);
            final List<String> clashes = new ArrayList<>();
            for (Stamp stamp : stamps)
            {
                final Piece piece = set.pieces.get(stamp.piece);
                check(piece != null, "no piece " + stamp.piece);
                final int top = piece.stone ? stamp.row : stamp.row - piece.rows;
                for (int r = 0; r < piece.rows; r++)
                {
                    for (int c = 0; c < piece.cols; c++)
                    {
                        final int n = piece.numbers[r * piece.cols + c];
                        if (n != 0)
                        {
                            if (top + r < 0 || top + r >= layout.rows || stamp.col + c >= layout.cols || cells[top + r][stamp.col + c] != 0)
                            {
                                clashes.add(stamp.piece + " at " + stamp.col + " in the cell " + (stamp.col + c) + " " + (top + r));
                                continue;
                            }
                            cells[top + r][stamp.col + c] = n;
                        }
                    }
                }
                direct.put(piece.picture, stamp.col * 16, top * 16);
                if (piece.stone)
                {
                    bare.put(piece.picture, stamp.col * 16, top * 16);
                }
            }
            check(clashes.isEmpty(), layout.name + ": " + clashes);
            map = new Plane(w, h);
            for (int r = 0; r < layout.rows; r++)
            {
                for (int c = 0; c < layout.cols; c++)
                {
                    final byte[] tile = set.tiles.get(cells[r][c]);
                    for (int i = 0; i < 256; i++)
                    {
                        map.set(c * 16 + i % 16, r * 16 + i / 16, tile[i]);
                    }
                    ground[r][c] = set.usual.get(cells[r][c]);
                }
                // Walls at both ends of the map: the only cells whose ground is not the usual one of their tile
                ground[r][0] |= 0x04;
                ground[r][layout.cols - 1] |= 0x08;
            }
        }

        /** First line of the ground in a column: the one the cells give. -1 for none. */
        int surface(int x)
        {
            for (Land land : layout.lands)
            {
                if (x >= land.x0 && x < land.x1)
                {
                    return land.top(x);
                }
            }
            for (Stamp stamp : stamps)
            {
                if (stamp.piece.startsWith("stone-") && x >= stamp.col * 16 && x < (stamp.col + Integer.parseInt(stamp.piece.substring(6))) * 16)
                {
                    return stamp.row * 16;
                }
            }
            return -1;
        }

        /** Within 12 pixels of the free side of a cliff, where the picture is round. */
        boolean corner(int x)
        {
            for (Land land : layout.lands)
            {
                if (land.left && x >= land.x0 && x < land.x0 + 12 || land.right && x < land.x1 && x >= land.x1 - 12)
                {
                    return true;
                }
            }
            return false;
        }

        double floor(double x)
        {
            final int line = surface((int) x);
            return line < 0 ? h - 96 : line;
        }
    }

    private static List<Land> lands(int... v)
    {
        final List<Land> list = new ArrayList<>();
        for (int i = 0; i < v.length; i += 7)
        {
            list.add(new Land(v[i] * 16, v[i + 1] * 16, v[i + 2] * 16, v[i + 3] * 16, v[i + 4] != 0, v[i + 5] != 0, v[i + 6]));
        }
        return list;
    }

    private static List<Stamp> stamps(Object... v)
    {
        final List<Stamp> list = new ArrayList<>();
        for (int i = 0; i < v.length; i += 3)
        {
            list.add(new Stamp((String) v[i], (Integer) v[i + 1], (Integer) v[i + 2]));
        }
        return list;
    }

    /** First stage, the one of the previews. Lands in cells: from, to, row of both ends, free left, free right, last row. */
    static final Layout FIRST = new Layout("stage-1", 112, 20,
                                           lands(0, 18, 14, 14, 0, 0, 0, 18, 22, 14, 12, 0, 0, 0, 22, 32, 12, 12, 0, 1, 0, 43, 56, 14, 14, 1, 0, 0, 56, 62, 14, 11, 0, 0, 0,
                                                 62, 78, 11, 11, 0, 0, 0, 78, 84, 11, 14, 0, 0, 0, 84, 112, 14, 14, 0, 0, 0),
                                           stamps("stone-3", 34, 13, "stone-3", 38, 11, "spire-small", 0, 14, "tree", 3, 14, "rocks-b", 12, 14, "cactus", 14, 14,
                                                  "mound-small", 22, 12, "vine-a", 24, 12, "hoodoo", 28, 12, "arch", 43, 14, "bones", 62, 11, "rocks-b", 76, 11,
                                                  "spire", 84, 14, "cactus-big", 91, 14, "vine-c", 95, 14, "ruins", 100, 14, "grass-c", 109, 14),
                                           new int[][] {{73, 1, 11}});
    /** Second stage: a climb, stones as stairs, a ground that hangs with a way under it, stairs down, a last hill. */
    static final Layout SECOND = new Layout("stage-2", 128, 28,
                                            lands(0, 10, 22, 22, 0, 0, 0, 10, 18, 22, 18, 0, 0, 0, 18, 28, 18, 18, 0, 1, 0, 34, 84, 23, 23, 1, 0, 0, 84, 92, 23, 19, 0, 0, 0,
                                                  92, 104, 19, 19, 0, 0, 0, 104, 112, 19, 23, 0, 0, 0, 112, 128, 23, 23, 0, 0, 0, 44, 76, 9, 9, 1, 1, 19),
                                            stamps("stone-2", 30, 21, "stone-3", 30, 16, "stone-2", 35, 14, "stone-3", 38, 12, "stone-2", 42, 10, "stone-3", 78, 11,
                                                   "stone-6", 82, 14, "stone-3", 87, 16, "tree", 0, 22, "hoodoo", 18, 18, "cactus", 22, 18, "rocks-b", 26, 18,
                                                   "spire", 45, 9, "vine-c", 53, 9, "bones", 58, 9, "cactus-big", 69, 9, "grass-a", 73, 9, "vine-d", 35, 23, "mound", 40, 23,
                                                   "mound-small", 46, 23, "rocks-a", 49, 23, "vine-b", 63, 23, "grass-c", 68, 23, "spire-small", 71, 23, "ruins", 93, 19,
                                                   "arch", 113, 23, "grass-b", 77, 23, "vine-a", 80, 23),
                                            new int[][] {{56, 2, 23}});
    /**
     * An object of a stage, a proposal. x: its middle. y: the first line of the ground under it, or the middle of its flight for a vulture.
     * from, to: the ends of its walk, 0 for none. next: the stage an exit leads to.
     */
    record Place(String object, int x, int y, int from, int to, String next)
    {
    }

    private static List<Place> places(Object... v)
    {
        final List<Place> list = new ArrayList<>();
        for (int i = 0; i < v.length; i += 6)
        {
            list.add(new Place((String) v[i], (Integer) v[i + 1], (Integer) v[i + 2], (Integer) v[i + 3], (Integer) v[i + 4], (String) v[i + 5]));
        }
        return list;
    }

    /** Start, checkpoint, monsters and end of each stage, from the left to the right. */
    static final Map<String, List<Place>> PLACES = Map.of(
        "stage-1", places("start", 40, 224, 0, 0, "-", "scarab", 232, 224, 200, 280, "-", "scorpion", 416, 192, 376, 456, "-", "vulture", 592, 112, 0, 0, "-",
                          "checkpoint", 728, 224, 0, 0, "-", "worm", 808, 224, 0, 0, "-", "scarab", 1064, 176, 1000, 1144, "-", "vulture", 1304, 96, 0, 0, "-",
                          "scorpion", 1464, 224, 1400, 1560, "-", "exit", 1768, 224, 0, 0, "stage-2"),
        "stage-2", places("start", 40, 352, 0, 0, "-", "scarab", 376, 288, 312, 424, "-", "vulture", 600, 112, 0, 0, "-", "worm", 872, 144, 0, 0, "-",
                          "scorpion", 1016, 144, 936, 1096, "-", "scarab", 792, 368, 744, 872, "-", "scarab", 1096, 368, 1016, 1192, "-",
                          "checkpoint", 1512, 304, 0, 0, "-", "vulture", 1560, 160, 0, 0, "-", "scorpion", 1880, 368, 1832, 1960, "-",
                          "exit", 2024, 368, 0, 0, "stage-boss"),
        "stage-boss", places("start", 152, 192, 0, 0, "-", "boss", 400, 192, 0, 0, "-"));

    /** Every tile in its place: lands with free sides at every phase, slopes of both halves at every phase, then every piece. */
    static Layout catalogue(Tileset set)
    {
        final List<Land> lands = new ArrayList<>();
        final List<Stamp> stamps = new ArrayList<>();
        for (int i = 0; i < PHASES; i++)
        {
            lands.add(new Land((1 + 7 * i) * 16, (6 + 7 * i) * 16, 32, 32, true, true, 13));
        }
        int at = 0;
        for (int i = 0; i < PHASES; i++)
        {
            lands.add(new Land(at * 16, (at + 4) * 16, 18 * 16, 16 * 16, false, false, 30));
            lands.add(new Land((at + 4) * 16, (at + 8) * 16, 16 * 16, 18 * 16, false, false, 30));
            lands.add(new Land((at + 8) * 16, (at + 11) * 16, 18 * 16, 18 * 16, false, false, 30));
            at += 11;
        }
        final int row = 48;
        int col = 1;
        for (Piece piece : set.pieces.values())
        {
            if (!piece.stone && !"thorns".equals(piece.name))
            {
                stamps.add(new Stamp(piece.name, col, row));
                col += piece.cols + 1;
            }
        }
        final int thorns = col;
        final int cols = Math.max(at, thorns + 3 * 4 + 1);
        lands.add(new Land(0, cols * 16, row * 16, row * 16, false, false, 0));
        col = 1;
        for (Piece piece : set.pieces.values())
        {
            if (piece.stone)
            {
                stamps.add(new Stamp(piece.name, col, 32));
                col += piece.cols + 2;
            }
        }
        return new Layout("catalogue", cols, row + DEPTH + 2, lands, stamps, new int[][] {{thorns, 4, row}});
    }

    /**
     * Picture for the loading of the world, 320x169 as those of the six worlds of the game: their golden frame, and in its opening a
     * painting of its own, not a view of the game. The hero from behind on a rock, the sun going down behind an arch, the ribs of a giant
     * in the sand. The frame is what is the same and not black in the six pictures; the opening is what it encloses.
     */
    static final class Loading
    {
        static final int[] SKY = {0x213, 0x424, 0x736, 0xb45, 0xe73, 0xfa4, 0xfd8};
        static final int[] EARTH = {0x201, 0x412, 0x723, 0xa43, 0xc64, 0xe96, 0xfc9};
        static final int[] CLOTH = {0x224, 0x335, 0x557, 0x889};
        /** Opening of the frame, given by the owner on 2026-12-24: for each line from 38 on, its runs of columns, counted from 83. */
        static final String[] OPENING = {
            "61-61 90-90",
            "60-63 69-69 82-82 88-91",
            "60-62 68-70 80-83 89-91",
            "60-62 66-69 81-85 89-91",
            "61-63 65-68 82-86 88-90",
            "53-53 62-68 82-89 96-99",
            "50-53 63-69 81-88 95-101",
            "50-54 64-70 75-75 80-88 93-101",
            "37-39 50-55 59-60 65-89 91-101 112-114",
            "34-40 49-56 58-62 64-102 111-117",
            "32-41 46-46 48-103 105-105 110-119",
            "31-120",
            "30-121",
            "29-122",
            "27-124",
            "25-126",
            "26-125",
            "25-126",
            "23-128",
            "22-129",
            "20-131",
            "18-133",
            "16-135",
            "15-136",
            "12-139",
            "11-140",
            "10-141",
            "9-142",
            "9-143",
            "9-142",
            "8-143",
            "7-144",
            "7-144",
            "6-145",
            "6-145",
            "5-146",
            "5-146",
            "4-147",
            "4-147",
            "3-148",
            "3-148",
            "2-149",
            "2-149",
            "2-149",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "0-151",
            "0-151",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "1-150",
            "0-151",
            "0-151",
            "0-151",
            "0-151",
            "0-151",
            "1-150",
            "1-150",
            "2-149",
            "3-148",
            "4-147",
            "5-146",
            "6-145",
            "7-144",
            "8-143",
            "9-142",
            "10-141",
            "11-139",
            "12-138",
            "13-137",
            "14-136",
            "15-135",
            "17-134",
            "18-133",
            "20-131",
            "21-130",
            "23-128",
            "24-127",
            "27-126",
            "29-125",
            "30-124",
            "32-119",
            "34-117",
            "38-113",
            "41-66 71-74 78-80 85-110",
            "43-65 73-73 78-78 86-108",
            "47-65 86-104",
            "51-64 87-99",
            "56-63 88-95",
            "62-63 88-89",
        };
        /**
         * The hero from behind, as he stands in the picture of world 1 (decoded/assets/pictures/1_x.png, at 149, 85): each letter is one of
         * its colours there, a dot is not him. His colours are given again for this light in {@link #hero}.
         */
        static final String[] HERO = {
            ".......0000................",
            "......078790...............",
            ".....07888790..............",
            "....098887870..............",
            "....077878771..............",
            "...0989877790..............",
            "...098978797000............",
            "...37778987B3530...........",
            "..358978789C03530..........",
            ".0C0979797AC1DC0...........",
            ".0DDD79797ADACD1...........",
            ".1FFC9A799DFCCFCA..........",
            ".18DCCA9ACF8CA8F1..........",
            ".0FC0CCACDFDC1DFA..........",
            ".CDC1CDCDDCCA1CCC..........",
            "173010DCDFDCA1AFDA.........",
            "177310DCF8DA12ADC7.........",
            "17531ACCFDCA1B1577A........",
            "155A13333533A.A357A........",
            "0531.3505F53...13351.......",
            "3331.A50553AC...35531......",
            "570.1CA3A31CCA...355.......",
            "551..DCAAACCCA....171......",
            ".....DDCACCDDA.....1I1.....",
            ".....DFCACDFDA......1I1....",
            ".....D8DACD8FA.......171...",
            ".....DFD1ACFFA........171..",
            "....ADFD11CFDA.........151.",
            "....ACDCA1CFDA..........151",
            "...ACCD0BA0DCA...........1.",
            "...175C1..1CA7.............",
            "...17751..1575.............",
            "...1333....353.............",
            "...1753....135.............",
            "....351....175.............",
            "....331....133.............",
            "....7531....753............",
            "....753.....7553...........",
        };

        static int W;
        static int H;
        static int hz;
        static double su;
        static double sv;

        static int rgb(int c)
        {
            return 0xff000000 | (c >> 8 & 15) * 17 << 16 | (c >> 4 & 15) * 17 << 8 | (c & 15) * 17;
        }

        static int pick(int[] ramp, double s, int u, int v)
        {
            s = Math.max(0, Math.min(ramp.length - 1, s));
            int i = (int) Math.floor(s);
            final double f = s - i;
            if (i < ramp.length - 1 && (f > 0.68 || f > 0.34 && (u + v & 1) == 0))
            {
                i++;
            }
            return ramp[i];
        }

        static double hash(int a, int b)
        {
            int n = a * 374761393 + b * 668265263;
            n = (n ^ n >>> 13) * 1274126177;
            return ((n ^ n >>> 16) & 0xffff) / 65535.0;
        }

        static boolean arch(double u, double v)
        {
            final double base = hz + 10;
            final double top = hz - 33;
            if (v > base || v < top)
            {
                return false;
            }
            final double dx = u - su + 2 * Math.sin(v * 0.21);
            final double down = (v - top) / (base - top);
            final double half = 25 + 7 * down + 1.3 * Math.sin(v * 0.75);
            final boolean outer = Math.abs(dx) < half && v >= top + 24 * Math.pow(Math.abs(dx) / 33, 3) + 1.2 * Math.sin(u * 0.5);
            final double ix = (u - su - 2) / (13 + 2.5 * down);
            final double iy = (v - base) / 27.0;
            return outer && ix * ix + iy * iy >= 1;
        }
        static double far(double u)
        {
            final double[][] mesas = {{8, 14, 9}, {34, 9, 13}, {58, 16, 7}, {150, 18, 10}, {128, 6, 14}, {84, 7, 5}};
            double h = 2 + Math.sin(u * 0.11) + 0.5 * Math.sin(u * 0.37);
            for (double[] m : mesas)
            {
                h = Math.max(h, m[2] * Math.max(0, Math.min(1, (m[1] - Math.abs(u - m[0])) / 2.5)) + Math.sin(u * 0.9) * 0.4);
            }
            return h;
        }

        static double ledge(double u)
        {
            return H - 17 - 9 * Math.exp(-Math.pow((u - 84) / 36, 2)) + 1.5 * Math.sin(u * 0.21) + (u > 96 ? (u - 96) * 0.22 : 0);
        }

        /** Left side of the hero in the opening, and the line of his feet. */
        static final int HU = 75;

        static int feet()
        {
            return (int) Math.round(ledge(HU + 10)) + 1;
        }

        /** Foot of rib k in the sand: column and line. */
        static double[] rib(int k)
        {
            return new double[] {14 + k * 7.5, hz + 13 + k * 0.8};
        }

        /**
         * The sun is low and in front of us, so a shadow comes towards us along the line that leaves the point of the horizon under the sun
         * and passes by the foot of what makes it. The arch and the hero are higher on the picture than the sun: their shadows have no end.
         * Returns 2 in the shadow of the arch, 1 in the one of the hero or of a rib, else 0.
         */
        static int shadow(double u, double v)
        {
            if (v <= hz)
            {
                return 0;
            }
            final double base = hz + 10;
            if (v >= base && arch(su + (u - su) * (base - hz) / (v - hz), base - 1))
            {
                return 2;
            }
            final double feet = feet();
            final double from = su + (u - su) * (feet - hz) / (v - hz);
            if (v >= feet - 1 && from >= HU + 4 && from <= HU + 14)
            {
                return 1;
            }
            for (int k = 0; k < 5; k++)
            {
                final double[] rib = rib(k);
                final double at = su + (u - su) * (rib[1] - hz) / (v - hz);
                if (v >= rib[1] && v < rib[1] + 16 - 2 * k && at >= rib[0] - 0.5 && at <= rib[0] + 2.5)
                {
                    return 1;
                }
            }
            return 0;
        }

        static BufferedImage picture() throws IOException
        {
            final List<BufferedImage> worlds = new ArrayList<>();
            for (String world : List.of("1", "3", "4", "5", "6", "7"))
            {
                worlds.add(ImageIO.read(Path.of("decoded/assets/pictures", world + "_x.png").toFile()));
            }
            final int w = worlds.get(0).getWidth();
            final int h = worlds.get(0).getHeight();
            // Frame: the same in the six and not black. Opening: what the frame encloses around the middle
            final boolean[] frame = new boolean[w * h];
            for (int i = 0; i < frame.length; i++)
            {
                final int c = worlds.get(0).getRGB(i % w, i / w);
                frame[i] = (c & 0xffffff) != 0;
                for (BufferedImage world : worlds)
                {
                    frame[i] &= world.getRGB(i % w, i / w) == c;
                }
            }
            final boolean[] open = new boolean[w * h];
            int x0 = w;
            int x1 = -1;
            final int y0 = 38;
            final int y1 = y0 + OPENING.length - 1;
            for (int row = 0; row < OPENING.length; row++)
            {
                for (String run : OPENING[row].split(" "))
                {
                    final int from = 83 + Integer.parseInt(run.substring(0, run.indexOf('-')));
                    final int to = 83 + Integer.parseInt(run.substring(run.indexOf('-') + 1));
                    Arrays.fill(open, (y0 + row) * w + from, (y0 + row) * w + to + 1, true);
                    x0 = Math.min(x0, from);
                    x1 = Math.max(x1, to);
                }
            }
            W = x1 - x0 + 1;
            H = y1 - y0 + 1;
            hz = H * 54 / 100;
            su = W * 0.66;
            sv = hz - 9;
            final int[] scene = new int[W * H];
            for (int v = 0; v < H; v++)
            {
                for (int u = 0; u < W; u++)
                {
                    scene[v * W + u] = paint(u, v);
                }
            }
            // Ribs of a giant, half in the sand
            for (int k = 0; k < 5; k++)
            {
                final double bx = rib(k)[0];
                final double gv = rib(k)[1];
                final double top = 21 - k * 2.2;
                for (double t = 0; t <= 1; t += 0.01)
                {
                    final double x = (1 - t) * (1 - t) * bx + 2 * t * (1 - t) * (bx - 5) + t * t * (bx + 11);
                    final double y = (1 - t) * (1 - t) * gv + 2 * t * (1 - t) * (gv - top - 4) + t * t * (gv - top + 3);
                    final int u = (int) Math.round(x);
                    final int v = (int) Math.round(y);
                    put(scene, u, v, EARTH[2]);
                    put(scene, u + 1, v, EARTH[4]);
                    put(scene, u + 2, v, t > 0.2 ? EARTH[6] : EARTH[5]);
                }
            }
            // Two vultures
            for (int[] bird : new int[][] {{38, 14}, {52, 9}})
            {
                for (int d = -3; d <= 3; d++)
                {
                    put(scene, bird[0] + d, bird[1] - Math.abs(d) / 2 + (Math.abs(d) == 3 ? 1 : 0), SKY[0]);
                }
            }
            // The hero, from behind, and his shadow towards us
            final int hu = HU;
            final int feet = feet();
            for (int r = 0; r < HERO.length; r++)
            {
                for (int c = 0; c < HERO[r].length(); c++)
                {
                    if (HERO[r].charAt(c) != '.')
                    {
                        // On the edge: the next pixel to the right, or the one after his outline, is no longer him
                        final String line = HERO[r] + "..";
                        final boolean edge = line.charAt(c + 1) == '.' || "01".indexOf(line.charAt(c + 1)) >= 0 && line.charAt(c + 2) == '.';
                        put(scene, hu + c, feet - HERO.length + r, hero(HERO[r].charAt(c), r, edge));
                    }
                }
            }            // Colour 0 is black, as the screen around the picture; then the colours in the order they come
            final List<Integer> used = new ArrayList<>();
            used.add(0xff000000);
            final byte[] data = new byte[w * h];
            for (int i = 0; i < open.length; i++)
            {
                // Around the opening: the colour that at least four of the six pictures have there, else black
                int c = 0xff000000;
                if (open[i])
                {
                    c = rgb(scene[(i / w - y0) * W + i % w - x0]);
                }
                else
                {
                    final int px = i % w;
                    final int py = i / w;
                    for (BufferedImage world : worlds)
                    {
                        final int colour = world.getRGB(px, py);
                        if (worlds.stream().filter(other -> other.getRGB(px, py) == colour).count() >= 4)
                        {
                            c = colour | 0xff000000;
                        }
                    }
                }
                if (!used.contains(c))
                {
                    used.add(c);
                }
                data[i] = (byte) used.indexOf(c);
            }
            final byte[] r = new byte[32];
            final byte[] g = new byte[32];
            final byte[] b = new byte[32];
            for (int i = 0; i < Math.min(32, used.size()); i++)
            {
                r[i] = (byte) (used.get(i) >> 16);
                g[i] = (byte) (used.get(i) >> 8);
                b[i] = (byte) (int) used.get(i);
            }
            final BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_INDEXED, new IndexColorModel(8, 32, r, g, b));
            out.getRaster().setDataElements(0, 0, w, h, data);
            return out;
        }
        /**
         * Colour here of a colour of the hero in the picture of world 1. He faces the sun, so his back is in his own shadow: the same
         * shades, each one step darker than in the open light, and the light only on the edge that the sun reaches, to his right.
         */
        static int hero(char colour, int row, boolean edge)
        {
            final boolean hair = row <= (colour == '7' ? 14 : 12);
            if (edge && "789".indexOf(colour) >= 0 && hair)
            {
                return SKY[5];
            }
            if (edge && "FDC8".indexOf(colour) >= 0)
            {
                return EARTH[5];
            }
            if (edge && "357".indexOf(colour) >= 0)
            {
                return CLOTH[3];
            }
            return switch (colour)
            {
                case '8' -> hair ? EARTH[4] : EARTH[3];
                case '7' -> hair ? EARTH[3] : CLOTH[2];
                case '9', 'D' -> EARTH[2];
                case 'F' -> EARTH[3];
                case 'C', '2' -> EARTH[1];
                case '5' -> CLOTH[1];
                case '3' -> CLOTH[0];
                case 'I' -> CLOTH[3];
                default -> EARTH[0];
            };
        }
        static void put(int[] scene, int u, int v, int colour)
        {
            if (u >= 0 && u < W && v >= 0 && v < H)
            {
                scene[v * W + u] = colour;
            }
        }

        static int paint(int u, int v)
        {
            final double ds = Math.hypot(u - su, (v - sv) * 1.05);
            // Foreground rock, against the light
            final double edge = ledge(u);
            if (v >= edge)
            {
                final double d = v - edge;
                double s = d < 1.2 ? 3.2 : 0.9 - d * 0.05 + 0.9 * (hash(u / 2, v / 2) - 0.5) + 0.6 * Math.sin(u * 0.45 + v * 0.8);
                if (d >= 1.2 && d < 3)
                {
                    s += 0.8;
                }
                // The top of the rock takes the light that comes through the arch, but for the shadows
                final int dark = shadow(u, v);
                s += dark == 0 ? 0.6 + 2.2 * Math.exp(-d / 7) : dark == 1 ? -0.4 : 0;
                return pick(EARTH, s, u, v);
            }
            if (arch(u, v))
            {
                // Lit where the next pixel towards the sun is free
                final double dx = (su - u) / Math.max(1, ds);
                final double dy = (sv - v) / Math.max(1, ds);
                final boolean rim = !arch(u + 1.6 * dx, v + 1.6 * dy);
                final boolean rim2 = !arch(u + 3.2 * dx, v + 3.2 * dy);
                double s = 1.3 + 0.7 * Math.sin(v * 0.8 + 0.8 * Math.sin(u * 0.22)) + 0.5 * (hash(u, v / 2) - 0.5);
                s += rim ? 3.6 : rim2 ? 1.6 : 0;
                return pick(EARTH, s, u, v);
            }
            if (v < hz)
            {
                if (ds < 13)
                {
                    return SKY[6];
                }
                final double mesa = far(u);
                if (v >= hz - mesa)
                {
                    // Far table mountains, in the haze
                    final double s = 1.7 + 1.6 * Math.exp(-Math.abs(u - su) / 40) + (v == (int) Math.ceil(hz - mesa) ? 0.9 : 0)
                                     + 0.25 * Math.sin(v * 1.3);
                    return pick(SKY, s, u, v);
                }
                final double t = (double) v / hz;
                double s = 0.2 + 3.2 * Math.pow(t, 1.5) + 2.6 * Math.exp(-ds / 26);
                s += 0.55 * Math.sin(v * 0.55 - u * 0.035 + 1.8 * Math.sin(u * 0.045 + v * 0.02)) * (0.4 + t);
                return pick(SKY, Math.min(s, 5.4), u, v);
            }
            // Sand, with the light of the sun coming over it and the lines of the wind
            final double p = (double) (v - hz) / (H - hz);
            double s = 4.3 - 2.3 * p;
            s += 2.2 * Math.exp(-Math.pow((u - su) / (5 + 34 * p), 2)) * (1 - 0.5 * p);
            s += (0.35 + 0.5 * p) * Math.sin(26 * Math.log(1.5 + (v - hz)) + 0.07 * u + 1.6 * Math.sin(u * 0.05 + p * 3));
            for (double[] dune : new double[][] {{7, 3.5, 0.045, 0.6}, {17, 5, 0.032, 2.4}, {30, 7, 0.024, 4.4}})
            {
                final double crest = hz + dune[0] + dune[1] * Math.sin(u * dune[2] + dune[3]);
                final double d = v - crest;
                if (d >= 0 && d < dune[1] * 1.2)
                {
                    s -= 1.5 * (1 - d / (dune[1] * 1.2));
                }
                else if (d < 0 && d > -1.5)
                {
                    s += 1.1;
                }
            }
            final int dark = shadow(u, v);
            if (dark > 0)
            {
                s = Math.min(s, 4.2) - (dark == 2 ? 1.5 : 1.9);
            }
            return pick(EARTH, Math.max(1, s), u, v);
        }
    }

    /** The stages and all that goes with them. */
    static final class Scene
    {
        final Tileset set = new Tileset();
        final Stage first = new Stage(FIRST, set);
        final Stage second = new Stage(SECOND, set);
        final Stage catalogue = new Stage(catalogue(set), set);
        final Stage arena = new Stage(ARENA, set);
        final Boss boss = new Boss();
        final Plane clouds = clouds();
        final Plane far = far();
        final Plane near = near();
        final Plane plain = plain();
        final Plane sun = sun();
        final Plane moon = moon();
        final List<Plane> waves = new ArrayList<>();
        final List<Plane> bubbles = new ArrayList<>();
        final Map<String, List<Plane>> monsters = new LinkedHashMap<>();
        /** Colours of the pictures of the tiles as files: those of the day on the first line of the low ground of the first stage. */
        final int[] reference = new int[8];
        final BufferedImage running = ImageIO.read(ORIGINAL.resolve("hero/running.png").toFile());
        final BufferedImage standing = ImageIO.read(ORIGINAL.resolve("hero/standing.png").toFile());

        Scene() throws IOException
        {
            System.arraycopy(new Lists(DAY, first.h).tiles[224], 0, reference, 0, 7);
            for (int i = 0; i < 7; i++)
            {
                waves.add(wave(i));
            }
            for (int i = 0; i < 8; i++)
            {
                bubbles.add(bubble(i));
            }
            final List<Plane> walk = new ArrayList<>();
            final List<Plane> beetle = new ArrayList<>();
            final List<Plane> bird = new ArrayList<>();
            for (int i = 0; i < 8; i++)
            {
                walk.add(scorpion(i / 8.0, 0));
                beetle.add(scarab(i / 8.0));
                bird.add(vulture(i / 8.0));
            }
            monsters.put("scorpion-walk", walk);
            monsters.put("scorpion-strike", List.of(scorpion(0, 0), scorpion(0, -0.35), scorpion(0, 0.45), scorpion(0, 1), scorpion(0, 0.75), scorpion(0, 0.3)));
            monsters.put("scarab-walk", beetle);
            monsters.put("vulture-fly", bird);
            monsters.put("worm-rise", List.of(worm(0.08, 0, 0), worm(0.22, 0.4, 0), worm(0.42, 0.8, 0.2), worm(0.62, 1.2, 0.4), worm(0.82, 1.6, 0.6),
                                              worm(1, 2, 0.8)));
            final List<Plane> sway = new ArrayList<>();
            for (int i = 0; i < 8; i++)
            {
                sway.add(worm(1, 2 + i / 8.0 * 2 * Math.PI, 0.55 + 0.45 * Math.cos(i / 8.0 * 2 * Math.PI)));
            }
            monsters.put("worm-sway", sway);
        }

        /** Line of the surface of the quicksand on the screen: it rises and falls by 2 lines in 256 frames, as the lava. */
        private static int sandLine(Stage stage, int cy, int step)
        {
            return stage.h - SAND - cy + (int) Math.floor(2 * Math.sin(step * 2 * Math.PI / 256));
        }

        /** Picture of the game: view at cx, cy, at the time "step" in 1/50 s. */
        BufferedImage view(Stage stage, Lists list, int cx, int cy, int w, int h, int step, List<Actor> actors)
        {
            final Theme theme = list.theme;
            final Plane map = stage.map;
            final int[] out = new int[w * h];
            // Line of the top of the mountains, bergePos in the game: it moves four times slower than the map
            final int horizon = (int) Math.floor(h - 240 + 62 + (stage.h - h - cy) / 4.0);
            final int s = ABOVE - horizon;
            final Plane body = "moon".equals(theme.body) ? moon : sun;
            final int bx = w / 2 + 29;
            final int by = 26;
            for (int y = 0; y < h; y++)
            {
                final int line = y - horizon;
                final int behind = list.skyAt(s + y);
                final int[] colors = list.back[(int) clamp(s + y, 0, SKY_ENTRIES - 1)];
                for (int x = 0; x < w; x++)
                {
                    // The sun is the sky of lower lines, as the moon of the game
                    final int b = s + by < 0 ? 0 : body.get(x - bx, y - by);
                    out[y * w + x] = b == 0 ? behind : list.skyAt(s + theme.offsets[b - 1] + y - by);
                }
                if (line < 0)
                {
                    // Clouds: the bands are stacked from the mountains upward, each with its own speed
                    final int row = CLOUDS_H + line;
                    if (row >= 0)
                    {
                        int band = 0;
                        int top = 0;
                        while (row >= top + BANDS[band])
                        {
                            top += BANDS[band];
                            band++;
                        }
                        final int shift = (int) (STARTS[band] + step * SPEEDS[band]) % LAYER_P;
                        for (int x = 0; x < w; x++)
                        {
                            final int c = clouds.get((x + shift) % LAYER_P, row);
                            if (c != 0)
                            {
                                out[y * w + x] = screen(colors[c]);
                            }
                        }
                    }
                }
                else if (line < FAR_H + NEAR_H)
                {
                    final boolean distant = line < FAR_H;
                    for (int x = 0; x < w; x++)
                    {
                        final int c = distant ? far.get((x + cx / 8) % LAYER_P, line) : near.get((x + cx / 4) % LAYER_P, line - FAR_H);
                        if (c != 0)
                        {
                            out[y * w + x] = screen(colors[c]);
                        }
                    }
                }
                else if (line - FAR_H - NEAR_H < PLAIN_H)
                {
                    // Each line slides by its own width, as the marsh
                    final int n = line - FAR_H - NEAR_H;
                    final int shift = (161 + 4 * n) * (cx / 2 % 128) / 256;
                    for (int x = 0; x < w; x++)
                    {
                        final int c = x + shift < LAYER_W ? plain.get(x + shift, n) : cracked((x + shift) * 256.0 / (161 + 4 * n), n, x + shift);
                        out[y * w + x] = screen(colors[c]);
                    }
                }
            }
            // Under the surface the lists stop: the colours of the surface, faded, and the colour of the quicksand behind
            final int surface = sandLine(stage, cy, step);
            final int[] under = new int[7];
            final int[] kept = list.tiles[(int) clamp(surface + cy - 1, 0, stage.h - 1)];
            for (int c = 1; c < 7; c++)
            {
                under[c] = faded(kept[c]);
            }
            for (int y = 0; y < h; y++)
            {
                final boolean below = y >= surface;
                final int[] colors = below ? under : list.tiles[(int) clamp(y + cy, 0, stage.h - 1)];
                for (int x = 0; x < w; x++)
                {
                    final int c = map.get(x + cx, y + cy);
                    if (c != 0)
                    {
                        out[y * w + x] = screen(c == 7 ? 0 : colors[c]);
                    }
                    else if (below)
                    {
                        out[y * w + x] = screen(theme.sand);
                    }
                }
            }
            for (Actor actor : actors)
            {
                for (int y = 0; y < actor.picture.h; y++)
                {
                    for (int x = 0; x < actor.picture.w; x++)
                    {
                        final int c = actor.picture.get(actor.flip ? actor.picture.w - 1 - x : x, y);
                        final int px = actor.x + x - cx;
                        final int py = actor.y + y - cy;
                        if (c != 0 && px >= 0 && py >= 0 && px < w && py < h)
                        {
                            final int[] colors = py >= surface ? under : list.tiles[(int) clamp(py + cy, 0, stage.h - 1)];
                            out[py * w + px] = screen(c == 7 ? 0 : colors[c]);
                        }
                    }
                }
            }
            final BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            image.setRGB(0, 0, w, h, out, 0, w);
            return image;
        }

        /** Waves of the quicksand in front of everything, hero included: 16 lines, shown one frame in two, so half seen through. */
        void front(Stage stage, BufferedImage image, Theme theme, int cx, int cy, int step)
        {
            final int surface = sandLine(stage, cy, step);
            final Plane wave = waves.get(step / 8 % 7);
            for (int x = 0; x < image.getWidth(); x++)
            {
                for (int y = 0; y < wave.h; y++)
                {
                    final int c = wave.get((x + cx) % 32, y);
                    final int py = surface - 8 + y;
                    if (c != 0 && py >= 0 && py < image.getHeight())
                    {
                        image.setRGB(x, py, mean(image.getRGB(x, py) & 0xffffff, screen(theme.waves[c - 1])));
                    }
                }
            }
            for (int i = 0; i < stage.w / 37; i++)
            {
                final int at = step + (int) (hash(i, 0, 182) * 400);
                final int frame = at % 200 / 7;
                if (frame < 8)
                {
                    final int bx = i * 37 + (int) (hash(i, at / 200, 183) * 37) - cx;
                    for (int y = 0; y < 16; y++)
                    {
                        for (int x = 0; x < 16; x++)
                        {
                            final int c = bubbles.get(frame).get(x, y);
                            if (c != 0 && bx + x >= 0 && bx + x < image.getWidth() && surface - 11 + y >= 0 && surface - 11 + y < image.getHeight())
                            {
                                image.setRGB(bx + x, surface - 11 + y, screen(theme.waves[c - 1]));
                            }
                        }
                    }
                }
            }
        }

        static void sprite(BufferedImage image, BufferedImage sheet, int sx, int sy, int w, int h, int x0, int y0)
        {
            for (int y = 0; y < h; y++)
            {
                for (int x = 0; x < w; x++)
                {
                    final int c = sheet.getRGB(sx + x, sy + y);
                    if (c >>> 24 != 0 && x0 + x >= 0 && y0 + y >= 0 && x0 + x < image.getWidth() && y0 + y < image.getHeight())
                    {
                        image.setRGB(x0 + x, y0 + y, c);
                    }
                }
            }
        }

        /** Monsters for the previews. */
        List<Actor> actors(Stage stage, int step)
        {
            final List<Actor> list = new ArrayList<>();
            if (stage != first)
            {
                list.add(new Actor(monsters.get("vulture-fly").get(step / 5 % 8), stage.w / 2 - step / 2 % 500, 40 + (int) (10 * Math.sin(step / 40.0)), false));
                return list;
            }
            final List<Plane> walk = monsters.get("scorpion-walk");
            walker(stage, list, walk, 420 - step / 3 % 56, step / 6, 61);
            walker(stage, list, monsters.get("scarab-walk"), 250 - step / 2 % 110 + 10, step / 4, 26);
            walker(stage, list, monsters.get("scarab-walk"), 1070 - step / 2 % 90, step / 4 + 3, 26);
            walker(stage, list, walk, 1470 - step / 3 % 110, step / 6 + 2, 61);
            final int cycle = step % 300;
            final Plane worm = cycle < 48 ? monsters.get("worm-rise").get(cycle / 8) : cycle < 240 ? monsters.get("worm-sway").get(cycle / 8 % 8)
                                                                                                    : monsters.get("worm-rise").get(Math.max(0, 5 - (cycle - 240) / 8));
            if (cycle < 288)
            {
                list.add(new Actor(worm, 762, (int) stage.floor(800) - 77, false));
            }
            list.add(new Actor(monsters.get("vulture-fly").get(step / 5 % 8), 330 - step / 2 % 500, 96 + (int) (10 * Math.sin(step / 40.0)), false));
            list.add(new Actor(monsters.get("vulture-fly").get((step / 5 + 3) % 8), 1160 - step / 2 % 620, 84 + (int) (9 * Math.sin(step / 33.0)), false));
            return list;
        }

        private static void walker(Stage stage, List<Actor> list, List<Plane> frames, int x, int frame, int feet)
        {
            final Plane picture = frames.get(frame % frames.size());
            list.add(new Actor(picture, x, (int) Math.round(stage.floor(x + picture.w / 2.0)) - feet + 1, false));
        }

        /** The game on the first stage, the view at the bottom of the map. */
        BufferedImage game(Lists list, int hero, boolean run, int step, int w, int h) throws IOException
        {
            final int cx = (int) clamp(hero - w / 2.0 + 30, 0, first.w - w);
            return game(first, list, hero, heroLine(hero), run, step, cx, first.h - h, w, h);
        }

        BufferedImage game(Stage stage, Lists list, int hero, double feet, boolean run, int step, int cx, int cy, int w, int h) throws IOException
        {
            final BufferedImage image = view(stage, list, cx, cy, w, h, step, actors(stage, step));
            final BufferedImage sheet = run ? running : standing;
            final int frame = run ? step / 4 % Math.min(10, sheet.getWidth() / 160 * (sheet.getHeight() / 160)) : 0;
            final int columns = sheet.getWidth() / 160;
            sprite(image, sheet, frame % columns * 160, frame / columns * 160, 160, 160, hero - cx + heroX, (int) Math.round(feet) - cy + heroY);
            front(stage, image, list.theme, cx, cy, step);
            panel(image);
            return image;
        }

        /** Place of the sheet from the feet, found by its lowest pixels. */
        final int heroX = -80;
        final int heroY = -bottom(standing);

        private static int bottom(BufferedImage sheet)
        {
            for (int y = 159; y >= 0; y--)
            {
                for (int x = 0; x < 160; x++)
                {
                    if (sheet.getRGB(x, y) >>> 24 != 0)
                    {
                        return y;
                    }
                }
            }
            return 0;
        }

        /** The hero jumps over the gap from stone to stone. */
        private double heroLine(int x)
        {
            final int[][] jumps =
            {
                {500, 566}, {574, 636}, {646, 706}
            };
            for (int[] jump : jumps)
            {
                if (x > jump[0] && x < jump[1])
                {
                    final double t = (double) (x - jump[0]) / (jump[1] - jump[0]);
                    return mix(first.floor(jump[0]), first.floor(jump[1]), t) - 4 * 40 * t * (1 - t);
                }
            }
            return first.floor(x);
        }

        private static void panel(BufferedImage image) throws IOException
        {
            final BufferedImage hearts = clear("hearts");
            final BufferedImage digits = clear("digits");
            final BufferedImage face = clear("face");
            for (int i = 0; i < 4; i++)
            {
                sprite(image, hearts, 0, 0, 8, 8, 4 + i * 8, 4);
            }
            sprite(image, face, 0, 0, 16, 16, image.getWidth() - 38, 3);
            sprite(image, digits, 0, 0, 8, 16, image.getWidth() - 20, 3);
            sprite(image, digits, 24, 0, 8, 16, image.getWidth() - 12, 3);
        }

        /** Picture of the panel, without its ground. The digits are grey in the game. */
        private static BufferedImage clear(String name) throws IOException
        {
            final BufferedImage in = ImageIO.read(ORIGINAL.resolve("sprites/" + name + ".png").toFile());
            final BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
            final int ground = in.getRGB(0, 0);
            for (int y = 0; y < in.getHeight(); y++)
            {
                for (int x = 0; x < in.getWidth(); x++)
                {
                    final int c = in.getRGB(x, y);
                    final int grey = (c >> 8 & 255) > 128 ? 0xffdddddd : 0xff444444;
                    out.setRGB(x, y, c == ground ? 0 : "digits".equals(name) ? grey : c);
                }
            }
            return out;
        }

        static BufferedImage zoom(BufferedImage image, int z)
        {
            final BufferedImage out = new BufferedImage(image.getWidth() * z, image.getHeight() * z, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < out.getHeight(); y++)
            {
                for (int x = 0; x < out.getWidth(); x++)
                {
                    out.setRGB(x, y, image.getRGB(x / z, y / z));
                }
            }
            return out;
        }

        /** The hero crosses the first stage: a third of the way in each theme. */
        void frames(Path folder) throws IOException
        {
            Files.createDirectories(folder);
            final List<Lists> lists = new ArrayList<>();
            for (Theme theme : THEMES)
            {
                lists.add(new Lists(theme, first.h));
            }
            for (int i = 0; i < 1250; i++)
            {
                final int hero = 130 + (int) (i * 1.2);
                ImageIO.write(zoom(game(lists.get(Math.min(2, i * 3 / 1250)), hero, true, i + 60, VIEW_W, VIEW_H), 2), "png",
                              folder.resolve(String.format("%04d.png", i)).toFile());
            }
        }

        // Boss

        static final int[] QUAKE =
        {
            3, -3, -3, 2, 2, -2, -2, 1, 1, -1, -1, 0, 0, 0, 0, 0
        };

        /** The hero of the previews standing or running at x on the ground of the arena, with what the boss shows. */
        private BufferedImage duel(Lists list, List<Actor> actors, int hero, boolean run, boolean left, int step, int cx, int cy) throws IOException
        {
            final BufferedImage image = view(arena, list, cx, cy, VIEW_W, VIEW_H, step, actors);
            final BufferedImage sheet = run ? running : standing;
            final int frame = run ? step / 4 % Math.min(10, sheet.getWidth() / 160 * (sheet.getHeight() / 160)) : 0;
            final int columns = sheet.getWidth() / 160;
            final BufferedImage one = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 160; y++)
            {
                for (int x = 0; x < 160; x++)
                {
                    one.setRGB(left ? 159 - x : x, y, sheet.getRGB(frame % columns * 160 + x, frame / columns * 160 + y));
                }
            }
            sprite(image, one, 0, 0, 160, 160, hero - cx + heroX, 192 - cy + heroY);
            front(arena, image, list.theme, cx, cy, step);
            panel(image);
            return image;
        }

        /** Picture for the loading of the world. */
        BufferedImage loading() throws IOException
        {
            return Loading.picture();
        }

        /** The hero of the video knows the fight: he keeps away from the hand and changes side after each fall. Where he is after this step. */
        static double rehearsed(Fight fight, double hero)
        {
            final double side = hero < fight.x ? -1 : 1;
            double next = hero;
            if ("slam".equals(fight.mode))
            {
                final double wanted = fight.x + side * (fight.f < 26 ? 104 : 70);
                next += clamp(wanted - hero, -2, 2);
            }
            else if ("fall".equals(fight.mode) || "assemble".equals(fight.mode) && fight.phase > 0)
            {
                next += clamp((fight.phase == 1 ? 440 : 140) - hero, -2, 2);
            }
            else if ("spit".equals(fight.mode) || !fight.thrown.isEmpty())
            {
                next += clamp(fight.x + side * 150 - hero, -2, 2);
            }
            return clamp(next, 48, 528);
        }

        /** He strikes twice while the skull is low. */
        static boolean strikes(Fight fight)
        {
            return "slam".equals(fight.mode) && (fight.f == 34 || fight.f == 56);
        }

        /** The whole fight with the hero who knows it. */
        void bossFrames(Path folder) throws IOException
        {
            Files.createDirectories(folder);
            final Lists list = new Lists(DUSK, arena.h);
            final Fight fight = new Fight(boss, 400);
            double hero = 150;
            int count = 0;
            for (int i = 0; i < 3000 && !("die".equals(fight.mode) && fight.f >= 299); i++)
            {
                final double old = hero;
                hero = rehearsed(fight, hero);
                fight.step(hero, strikes(fight) ? 60 : 0);
                final int cx = (int) clamp((hero + fight.x) / 2 - VIEW_W / 2.0, 0, arena.w - VIEW_W);
                final int cy = 16 + (fight.quake > 0 ? QUAKE[16 - fight.quake] : 0);
                final BufferedImage image = duel(list, fight.actors(192, i), (int) hero, hero != old, hero > fight.x, i, cx, cy);
                ImageIO.write(zoom(image, 2), "png", folder.resolve(String.format("%04d.png", count++)).toFile());
            }
        }

        private void writeBoss() throws IOException
        {
            final StringBuilder table = new StringBuilder("part\tmode\tpictures\tplaces\n");
            for (Part part : boss.parts.values())
            {
                save("boss/" + part.name() + ".png", picture(strip(part.pictures(), true), reference));
            }
            save("boss/bone.png", picture(strip(boss.bone, true), reference));
            for (int m = 0; m < Boss.MODES.length; m++)
            {
                final int[][][] frames = boss.frames.get(Boss.MODES[m]);
                for (int i = 0; i < Boss.ORDER.length; i++)
                {
                    final StringBuilder pictures = new StringBuilder();
                    final StringBuilder places = new StringBuilder();
                    for (int[][] frame : frames)
                    {
                        pictures.append(pictures.length() == 0 ? "" : " ").append(frame[i][0]);
                        places.append(places.length() == 0 ? "" : " ").append(frame[i][1]).append(',').append(frame[i][2]);
                    }
                    table.append(Boss.ORDER[i]).append('\t').append(Boss.MODES[m]).append('\t').append(pictures).append('\t').append(places).append('\n');
                }
            }
            text("boss/animations.tsv", table);
            final StringBuilder list = new StringBuilder("part\twidth\theight\tpictures\tpoint_x\tpoint_y\thurts\n");
            for (String name : Boss.ORDER)
            {
                final Part part = boss.parts.get(name);
                list.append(String.format("%s\t%d\t%d\t%d\t%s\t%s\t%s\n", name, part.w(), part.h(), part.pictures().size(), Double.toString(part.ax()).replace(".0", ""),
                                          Double.toString(part.ay()).replace(".0", ""), part.hurts() ? "yes" : "no"));
            }
            text("boss/parts.tsv", list);
            // One row per move, six pictures of each
            final Lists day = new Lists(DAY, arena.h);
            final String[] rows =
            {
                "rise", "assemble", "stand", "walk", "slam", "spit", "hurt", "fall", "die"
            };
            final int w = 208;
            final int h = 176;
            final BufferedImage sheet = new BufferedImage(6 * w, rows.length * h, BufferedImage.TYPE_INT_RGB);
            for (int r = 0; r < rows.length; r++)
            {
                for (int c = 0; c < 6; c++)
                {
                    final List<Actor> actors;
                    if ("rise".equals(rows[r]))
                    {
                        actors = boss.actors("stand", 0, 288, 192, false, true, Boss.RISE - (c + 1) * Boss.RISE / 6);
                    }
                    else
                    {
                        final int length = boss.frames.get(rows[r]).length;
                        actors = boss.actors(rows[r], Math.min(length - 1, c * length / 6 + ("slam".equals(rows[r]) ? 5 : 0)), 288, 192, false, false, 0);
                    }
                    sheet.getGraphics().drawImage(view(arena, day, 288 - 124, 24, w, h, 0, actors), c * w, r * h, null);
                }
            }
            save("boss/moves.png", sheet);
        }

        /** Picture with a palette: the number of a pixel is its colour number, 0 is transparent. */
        static BufferedImage picture(Plane plane, int[] colors)
        {
            final byte[] r = new byte[16];
            final byte[] g = new byte[16];
            final byte[] b = new byte[16];
            for (int i = 0; i < Math.min(16, colors.length); i++)
            {
                final int c = screen(colors[i]);
                r[i] = (byte) (c >> 16);
                g[i] = (byte) (c >> 8);
                b[i] = (byte) c;
            }
            final BufferedImage out = new BufferedImage(plane.w, plane.h, BufferedImage.TYPE_BYTE_INDEXED, new IndexColorModel(8, 16, r, g, b, 0));
            out.getRaster().setDataElements(0, 0, plane.w, plane.h, plane.data);
            return out;
        }

        static void save(String name, BufferedImage image) throws IOException
        {
            final Path path = out.resolve(name);
            Files.createDirectories(path.getParent());
            ImageIO.write(image, "png", path.toFile());
        }

        static void text(String name, CharSequence text) throws IOException
        {
            final Path path = out.resolve(name);
            Files.createDirectories(path.getParent());
            Files.writeString(path, text, StandardCharsets.UTF_8);
        }

        private static String hex(int[] colors, int from, int to)
        {
            final StringBuilder text = new StringBuilder();
            for (int i = from; i <= to; i++)
            {
                text.append(i == from ? "" : " ").append(String.format("%03x", colors[i]));
            }
            return text.toString();
        }

        private static CharSequence grid(int[][] cells, boolean hexadecimal)
        {
            final StringBuilder text = new StringBuilder();
            for (int[] row : cells)
            {
                for (int i = 0; i < row.length; i++)
                {
                    text.append(i == 0 ? "" : "\t").append(hexadecimal ? String.format("%02x", row[i]) : Integer.toString(row[i]));
                }
                text.append('\n');
            }
            return text;
        }

        void write() throws IOException
        {
            final BufferedImage three = new BufferedImage(VIEW_W * 2, (VIEW_H * 2 + 8) * 3 - 8, BufferedImage.TYPE_INT_RGB);
            for (Theme theme : THEMES)
            {
                final Lists list = new Lists(theme, first.h);
                final Lists tall = new Lists(theme, second.h);
                final Lists pit = new Lists(theme, arena.h);
                final String folder = theme.name + "/";
                final BufferedImage start = game(list, 196, true, 130, VIEW_W, VIEW_H);
                save(folder + "preview.png", zoom(start, 3));
                save(folder + "preview-arch.png", zoom(game(list, 720, false, 168, VIEW_W, VIEW_H), 3));
                save(folder + "preview-bones.png", zoom(game(list, 1130, false, 250, VIEW_W, VIEW_H), 3));
                three.getGraphics().drawImage(zoom(start, 2), 0, THEMES.indexOf(theme) * (VIEW_H * 2 + 8), null);
                final BufferedImage all = view(first, list, 0, 0, first.w, first.h, 120, actors(first, 120));
                front(first, all, theme, 0, 0, 120);
                save(folder + "stage-1.png", all);
                final BufferedImage other = view(second, tall, 0, 0, second.w, second.h, 120, actors(second, 120));
                front(second, other, theme, 0, 0, 120);
                save(folder + "stage-2.png", other);
                final BufferedImage place = view(arena, pit, 0, 0, arena.w, arena.h, 120, boss.actors("stand", 0, 380, 192, false, false, 0));
                front(arena, place, theme, 0, 0, 120);
                save(folder + "stage-boss.png", place);
                save(folder + "preview-boss.png", zoom(duel(pit, boss.actors("slam", 30, 310, 192, false, false, 0), 222, false, false, 120, 75, 16), 3));
                final StringBuilder rows = new StringBuilder("file\tentry\tcolor\tvalue\n");
                for (Lists stage : List.of(list, tall, pit))
                {
                    for (int k = 32; k < stage.front.length; k++)
                    {
                        rows.append(String.format("FOR-%s\t%d\t%d\t%03x\n", stage == list ? "1" : stage == tall ? "2" : "boss", k, stage.front[k][0], stage.front[k][1]));
                    }
                }
                for (int k = 32; k < BCK_ENTRIES; k++)
                {
                    rows.append(String.format("BCK\t%d\t%d\t%03x\n", k, 8 + list.behind[k][0], list.behind[k][1]));
                }
                text(folder + "lists.tsv", rows);
                final StringBuilder sky = new StringBuilder("entry\tcolor\tcolor_odd_frames\n");
                for (int e = 0; e < SKY_ENTRIES; e++)
                {
                    sky.append(String.format("%d\t%03x\t%03x\n", e, list.sky[e][0], list.sky[e][1]));
                }
                text(folder + "sky.tsv", sky);
                final StringBuilder values = new StringBuilder("key\tvalue\n");
                values.append("body\t").append(theme.body).append('\n');
                values.append("body_offsets\t").append(theme.offsets[0]).append(' ').append(theme.offsets[1]).append(' ').append(theme.offsets[2]).append('\n');
                for (int i = 0; i < theme.tiles.length; i++)
                {
                    values.append("tiles_").append(i).append('\t').append(hex(theme.tiles[i], 0, 5)).append('\n');
                }
                values.append("clouds\t").append(hex(list.back[0], 1, 3)).append('\n');
                values.append("mountains\t").append(hex(list.rock, 1, 7)).append('\n');
                values.append("plain\t").append(hex(list.plain, 1, 3)).append('\n');
                values.append("waves\t").append(hex(theme.waves, 0, 2)).append('\n');
                values.append("quicksand\t").append(String.format("%03x", theme.sand)).append('\n');
                values.append("fade\t").append(String.format("%04x", FADE)).append('\n');
                text(folder + "theme.tsv", values);
            }
            save("themes.png", three);
            // The set: 20 tiles per row, in the order of the numbers
            final Plane sheet = new Plane(320, (set.tiles.size() + 19) / 20 * 16);
            final StringBuilder table = new StringBuilder("tile\tkind\tphase_or_column\trow\thalf\tground\n");
            for (int n = 0; n < set.tiles.size(); n++)
            {
                for (int i = 0; i < 256; i++)
                {
                    sheet.set(n % 20 * 16 + i % 16, n / 20 * 16 + i / 16, set.tiles.get(n)[i]);
                }
                table.append(n).append('\t').append(set.kinds.get(n)).append('\t').append(String.format("%02x", set.usual.get(n))).append('\n');
            }
            save("tiles.png", picture(sheet, reference));
            text("tiles.tsv", table);
            final StringBuilder list = new StringBuilder("piece\tkind\tcolumns\trows\ttiles\n");
            for (Piece piece : set.pieces.values())
            {
                list.append(piece.name).append('\t').append(piece.stone ? "stone" : "scenery").append('\t').append(piece.cols).append('\t').append(piece.rows).append('\t');
                for (int i = 0; i < piece.numbers.length; i++)
                {
                    list.append(i == 0 ? "" : i % piece.cols == 0 ? " | " : " ").append(piece.numbers[i]);
                }
                list.append('\n');
                save("pieces/" + piece.name + ".png", picture(piece.picture, reference));
            }
            text("pieces.tsv", list);
            for (Stage stage : List.of(first, second, arena, catalogue))
            {
                text(stage.layout.name + ".tsv", grid(stage.cells, false));
                text(stage.layout.name + "-ground.tsv", grid(stage.ground, true));
            }
            for (Stage stage : List.of(first, second, arena))
            {
                final StringBuilder places = new StringBuilder("object\tx\ty\tfrom\tto\tnext\n");
                for (Place place : PLACES.get(stage.layout.name))
                {
                    places.append(place.object()).append('\t').append(place.x()).append('\t').append(place.y()).append('\t')
                          .append(place.from() == 0 ? "-" : Integer.toString(place.from())).append('\t')
                          .append(place.to() == 0 ? "-" : Integer.toString(place.to())).append('\t').append(place.next()).append('\n');
                }
                text(stage.layout.name + "-objects.tsv", places);
            }
            save("catalogue.png", picture(catalogue.map, reference));
            save("loading.png", loading());
            writeBoss();
            for (Map.Entry<String, List<Plane>> entry : monsters.entrySet())
            {
                save("monsters/" + entry.getKey() + ".png", picture(strip(entry.getValue(), true), reference));
            }
            final Lists day = new Lists(DAY, first.h);
            save("layers/clouds.png", picture(clouds, day.back[ABOVE - 1]));
            save("layers/mountains_far.png", picture(far, day.rock));
            save("layers/mountains_near.png", picture(near, day.rock));
            save("layers/plain.png", picture(plain, day.plain));
            save("layers/sun.png", picture(sun, new int[] {0, 0xfff, 0xfe9, 0xfc7}));
            save("layers/moon.png", picture(moon, new int[] {0, 0xfff, 0xcbe, 0x96b}));
            final int[] sand =
            {
                0, DAY.waves[0], DAY.waves[1], DAY.waves[2]
            };
            save("layers/waves.png", picture(strip(waves, false), sand));
            save("layers/bubble.png", picture(strip(bubbles, true), sand));
            System.out.println(set.tiles.size() + " tiles, " + set.pieces.size() + " pieces, " + monsters.values().stream().mapToInt(List::size).sum() + " pictures of monsters");
        }

        /** Pictures of an animation side by side, or one under the other as the waves of the game. */
        private static Plane strip(List<Plane> frames, boolean across)
        {
            final Plane one = frames.get(0);
            final Plane all = across ? new Plane(one.w * frames.size(), one.h) : new Plane(one.w, one.h * frames.size());
            for (int i = 0; i < frames.size(); i++)
            {
                all.put(frames.get(i), across ? i * one.w : 0, across ? 0 : i * one.h);
            }
            return all;
        }
    }

    // Boss: a giant made of bones that the sand holds together. Rules and numbers in themes/desert/BOSS.md

    /** Where the boss fights: a table of rock between two pits of quicksand, four stones to climb on. */
    static final Layout ARENA = new Layout("stage-boss", 36, 16, lands(2, 34, 12, 12, 1, 1, 0),
                                           stamps("stone-3", 5, 9, "stone-4", 10, 6, "stone-4", 22, 6, "stone-3", 28, 9, "mound-small", 3, 12, "spire-small", 30, 12,
                                                  "grass-a", 13, 12, "rocks-b", 20, 12),
                                           new int[][] {});

    static final Skin DARK = (t, s, x, y) -> -0.2;
    static final Skin DIM = (t, s, x, y) -> 0.04 + 0.08 * (noise(x / 2.5, y / 2.5, 0, 33) - 0.5);

    /** Unit vector of a bone: 0 hangs down, a quarter turn points forward, which is to the left. */
    static double[] way(double angle)
    {
        return new double[]
        {
            -Math.sin(angle), Math.cos(angle)
        };
    }

    static double rad(double degrees)
    {
        return degrees * Math.PI / 180;
    }

    /** A part of the boss: pictures of one size, and the point of them that the animations place. */
    record Part(String name, int w, int h, double ax, double ay, boolean hurts, List<Plane> pictures)
    {
    }

    static final class Boss
    {
        /** From the back to the front. */
        static final String[] ORDER =
        {
            "foot-far", "shin-far", "thigh-far", "hand-far", "arm-far", "pelvis", "chest", "thigh", "shin", "foot", "jaw", "skull", "arm", "hand"
        };
        static final String[] MODES =
        {
            "assemble", "stand", "walk", "slam", "spit", "hurt", "fall", "die"
        };
        static final int[] LENGTHS =
        {
            30, 20, 30, 60, 40, 20, 50, 150
        };
        static final double UPPER = 26;
        static final double FORE = 40;
        static final double THIGH = 18;
        static final double SHIN = 17;
        /** Lines the skull is under its place when it starts to rise. */
        static final int RISE = 140;
        /** No walk goes on nearer than this to the end of the table. */
        static final int MARGIN = 96;
        static final int HIT_POINTS = 360;
        static final int FLASH = 21;
        static final int[] DELAYS =
        {
            60, 40, 24
        };
        static final double[] SPEEDS =
        {
            1, 1.5, 2
        };
        final Map<String, Part> parts = new LinkedHashMap<>();
        /** Per mode and picture: for each part of ORDER, picture, x and y of its corner from the middle of the feet, looking left. */
        final Map<String, int[][][]> frames = new LinkedHashMap<>();
        final List<Plane> bone = new ArrayList<>();
        /** Angle of the first picture of a limb and step between two pictures. */
        private final Map<String, double[]> turns = new HashMap<>();

        // Skeleton of a picture: indices of the values
        private static final int PX = 0;
        private static final int PY = 1;
        private static final int CX = 2;
        private static final int CY = 3;
        private static final int SX = 4;
        private static final int SY = 5;
        private static final int JAW = 6;
        private static final int FACE = 7;
        private static final int A1 = 8;
        private static final int A2 = 9;
        private static final int B1 = 10;
        private static final int B2 = 11;
        private static final int NX = 12;
        private static final int NY = 13;
        private static final int FX = 14;
        private static final int FY = 15;

        Boss()
        {
            // Angles of each limb in the animations with a skeleton, to draw only the pictures that are used
            final String[] limbs =
            {
                "arm", "hand", "arm-far", "hand-far", "thigh", "shin", "thigh-far", "shin-far"
            };
            final Map<String, double[]> range = new HashMap<>();
            for (int m = 1; m <= 5; m++)
            {
                for (int f = 0; f < LENGTHS[m]; f++)
                {
                    final double[] angles = angles(skeleton(MODES[m], f));
                    for (int i = 0; i < limbs.length; i++)
                    {
                        final double[] r = range.computeIfAbsent(limbs[i], k -> new double[] {9, -9});
                        r[0] = Math.min(r[0], angles[i]);
                        r[1] = Math.max(r[1], angles[i]);
                    }
                }
            }
            single("skull", 96, 96, 48, 48, true, List.of(skull(false), skull(true)));
            single("jaw", 64, 32, 50, 6, false, List.of(jaw()));
            single("chest", 64, 48, 32, 24, false, List.of(chest()));
            single("pelvis", 48, 32, 24, 16, false, List.of(pelvis()));
            single("foot", 48, 32, 26, 28, true, List.of(foot(false)));
            single("foot-far", 48, 32, 26, 28, true, List.of(foot(true)));
            for (String limb : limbs)
            {
                final double[] r = range.get(limb);
                final int count = (int) clamp(Math.ceil((r[1] - r[0]) / rad(11.25)) + 1, 2, 16);
                final double step = (r[1] - r[0]) / (count - 1);
                turns.put(limb, new double[] {r[0], step, count});
                final boolean far = limb.endsWith("-far");
                final String kind = limb.replace("-far", "");
                final int size = "thigh".equals(kind) || "shin".equals(kind) ? 32 : 48;
                final List<Plane> pictures = new ArrayList<>();
                for (int k = 0; k < count; k++)
                {
                    pictures.add(limb(kind, r[0] + k * step, size, far));
                }
                single(limb, size, size, size / 2.0, size / 2.0, "hand".equals(kind), pictures);
            }
            for (int m = 1; m <= 5; m++)
            {
                final int[][][] list = new int[LENGTHS[m]][][];
                for (int f = 0; f < LENGTHS[m]; f++)
                {
                    list[f] = place(skeleton(MODES[m], f));
                }
                frames.put(MODES[m], list);
            }
            frames.put("fall", fall());
            frames.put("assemble", assemble());
            frames.put("die", die());
            for (int i = 0; i < 8; i++)
            {
                final Pic pic = new Pic(32, 32);
                shaft(pic, 16, 16, i * Math.PI / 8, 16, 3.2, 1, BONE);
                bone.add(finish(pic));
            }
        }

        private void single(String name, int w, int h, double ax, double ay, boolean hurts, List<Plane> pictures)
        {
            parts.put(name, new Part(name, w, h, ax, ay, hurts, pictures));
        }

        // Pictures

        private static void horn(Pic pic, double x, double y, double z, double tone, Skin skin)
        {
            double px = x;
            double py = y;
            double a = -0.75;
            for (int k = 0; k < 9; k++)
            {
                a -= 0.25;
                final double nx = px + Math.cos(a) * 5.5;
                final double ny = py + Math.sin(a) * 5.5;
                pic.limb(px, py, z, 5 - 0.5 * k, nx, ny, z, 4.5 - 0.5 * k, tone, skin);
                px = nx;
                py = ny;
            }
        }

        /** Skull of a horned beast, looking left. angry: a light in its eye. */
        static Plane skull(boolean angry)
        {
            final Pic pic = new Pic(96, 96);
            horn(pic, 68, 34, -10, 0.5, DIM);
            horn(pic, 60, 30, 12, 0.95, bark(80));
            pic.ball(57, 46, 0, 27, 24, 0.1, 0.95, BONE);
            pic.limb(42, 54, 2, 16, 18, 63, 2, 9, 0.95, BONE);
            pic.limb(30, 41, 6, 5.5, 54, 34, 6, 7, 1.0, BONE);
            pic.ball(61, 63, 4, 9, 8, 0, 0.88, BONE);
            pic.ball(40, 49, 14, 8.5, 7.5, 0.3, 0.02, DARK);
            pic.ball(23, 52, 14, 3.6, 3.2, 0.2, 0.02, DARK);
            pic.ball(13, 62, 14, 3.2, 2.4, 0.3, 0.02, DARK);
            // Cracks of an old skull
            pic.limb(62, 26, 20, 0.6, 70, 38, 20, 0.6, 0.05, DARK);
            pic.limb(70, 38, 20, 0.6, 66, 46, 20, 0.6, 0.05, DARK);
            if (angry)
            {
                pic.ball(39, 49, 18, 2.8, 2.8, 0, 1.6, BONE);
            }
            for (int i = 0; i < 6; i++)
            {
                final double x = 13 + i * 5.2;
                pic.limb(x, 68 + i * 0.3, 8, 1.8, x - 0.6, 75 + (i == 1 ? 4 : i % 2), 8, 0.5, 1.2, BONE);
            }
            return finish(pic);
        }

        static Plane jaw()
        {
            final Pic pic = new Pic(64, 32);
            pic.limb(50, 6, 0, 5.5, 47, 20, 0, 6, 0.9, BONE);
            pic.limb(47, 20, 0, 6, 13, 23, 0, 4.4, 0.95, BONE);
            for (int i = 0; i < 6; i++)
            {
                final double x = 14 + i * 5.3;
                pic.limb(x, 19, 6, 1.7, x - 0.5, 12 - (i == 1 ? 3 : i % 2), 6, 0.5, 1.2, BONE);
            }
            return finish(pic);
        }

        static Plane chest()
        {
            final Pic pic = new Pic(64, 48);
            for (int far = 1; far >= 0; far--)
            {
                for (int i = 0; i < 4; i++)
                {
                    double px = 39 + far * 5;
                    double py = 6 + i * 9 + far * 2;
                    for (int k = 1; k <= 8; k++)
                    {
                        final double u = k / 8.0;
                        final double nx = 39 + far * 5 - (24 - 2.0 * i) * Math.sin(Math.PI * u * 0.85);
                        final double ny = 6 + i * 9 + far * 2 + 7 * u + 4 * (1 - Math.cos(Math.PI * u));
                        pic.limb(px, py, far == 0 ? 6 + i : -8, 2.5 - 0.1 * k, nx, ny, far == 0 ? 6 + i : -8, 2.4 - 0.1 * k, far == 0 ? 0.95 : 0.42, far == 0 ? BONE : DIM);
                        px = nx;
                        py = ny;
                    }
                }
            }
            for (int i = 0; i < 8; i++)
            {
                pic.ball(40 + 0.5 * i, 3 + i * 6, 2, 4.6, 3.4, 0.1, 0.9, BONE);
            }
            return finish(pic);
        }

        static Plane pelvis()
        {
            final Pic pic = new Pic(48, 32);
            pic.ball(33, 13, -2, 12, 8.5, 0.35, 0.6, DIM);
            pic.ball(16, 14, 2, 12, 9, -0.35, 0.95, BONE);
            pic.limb(25, 4, 4, 4.4, 25, 24, 4, 3.6, 0.95, BONE);
            pic.ball(16, 17, 12, 3.6, 2.8, 0, 0.02, DARK);
            return finish(pic);
        }

        static Plane foot(boolean far)
        {
            final Pic pic = new Pic(48, 32);
            final double tone = far ? 0.5 : 1;
            final Skin skin = far ? DIM : BONE;
            pic.ball(31, 15, 0, 4, 4, 0, tone * 0.95, skin);
            pic.ball(33, 23, 0, 5, 4.5, 0, tone * 0.95, skin);
            pic.limb(31, 23, 2, 4.6, 14, 25, 2, 3.2, tone, skin);
            for (int i = -1; i <= 1; i++)
            {
                pic.limb(15, 25 + i * 1.5, 4 + i, 2.3, 4 + Math.abs(i) * 2, 28 - Math.abs(i) * 1.5, 4 + i, 0.5, tone * 1.15, skin);
            }
            return finish(pic);
        }

        /** Long bone with a knob at each end, its middle at cx, cy. */
        static void shaft(Pic pic, double cx, double cy, double angle, double length, double r, double tone, Skin skin)
        {
            final double[] d = way(angle);
            final double x0 = cx - d[0] * length / 2;
            final double y0 = cy - d[1] * length / 2;
            final double x1 = cx + d[0] * length / 2;
            final double y1 = cy + d[1] * length / 2;
            pic.limb(x0, y0, 0, r * 0.8, x1, y1, 0, r * 0.72, tone, skin);
            for (int end = 0; end < 2; end++)
            {
                final double ex = end == 0 ? x0 : x1;
                final double ey = end == 0 ? y0 : y1;
                pic.ball(ex - d[1] * r * 0.55, ey + d[0] * r * 0.55, 1, r * 0.9, r * 0.9, 0, tone, skin);
                pic.ball(ex + d[1] * r * 0.55, ey - d[0] * r * 0.55, 1, r * 0.9, r * 0.9, 0, tone * 0.95, skin);
            }
        }

        /** Picture of a limb at an angle: its middle is the middle of the picture. */
        static Plane limb(String kind, double angle, int size, boolean far)
        {
            final Pic pic = new Pic(size, size);
            final double c = size / 2.0;
            final double tone = far ? 0.5 : 1;
            final Skin skin = far ? DIM : BONE;
            final double[] d = way(angle);
            switch (kind)
            {
                case "arm" -> shaft(pic, c, c, angle, UPPER, 5, tone, skin);
                case "thigh" -> shaft(pic, c, c, angle, THIGH, 5, tone, skin);
                case "shin" -> shaft(pic, c, c, angle, SHIN, 4, tone, skin);
                default ->
                {
                    // Two thin bones, then a hand of three claws
                    final double x0 = c - d[0] * FORE / 2;
                    final double y0 = c - d[1] * FORE / 2;
                    final double mx = x0 + d[0] * 21;
                    final double my = y0 + d[1] * 21;
                    pic.limb(x0 - d[1] * 2.2, y0 + d[0] * 2.2, 0, 2.6, mx - d[1] * 2.2, my + d[0] * 2.2, 0, 2.4, tone, skin);
                    pic.limb(x0 + d[1] * 2.2, y0 - d[0] * 2.2, -1, 2.6, mx + d[1] * 2.2, my - d[0] * 2.2, -1, 2.4, tone * 0.9, skin);
                    pic.ball(x0, y0, 1, 4.6, 4.6, 0, tone, skin);
                    pic.ball(mx + d[0] * 3, my + d[1] * 3, 2, 6.6, 6, 0, tone, skin);
                    for (int i = -1; i <= 1; i++)
                    {
                        final double[] out = way(angle + i * 0.5);
                        final double[] tip = way(angle + i * 0.5 + 0.6);
                        final double kx = mx + d[0] * 5 + out[0] * 8;
                        final double ky = my + d[1] * 5 + out[1] * 8;
                        pic.limb(mx + d[0] * 5, my + d[1] * 5, 3 + i, 3, kx, ky, 3 + i, 2.2, tone * 1.1, skin);
                        pic.limb(kx, ky, 3 + i, 2.2, kx + tip[0] * 7, ky + tip[1] * 7, 3 + i, 0.5, tone * 1.25, skin);
                    }
                }
            }
            return finish(pic);
        }

        // Poses

        private static double[] blend(double[] a, double[] b, double t)
        {
            final double[] out = new double[a.length];
            for (int i = 0; i < a.length; i++)
            {
                out[i] = mix(a[i], b[i], t);
            }
            out[FACE] = t < 0.5 ? a[FACE] : b[FACE];
            return out;
        }

        private static double[] stride(double base, double phase)
        {
            final double p = (phase % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI);
            if (p < Math.PI)
            {
                return new double[] {base - 7.5 + 15 * p / Math.PI, 0};
            }
            final double s = (p - Math.PI) / Math.PI;
            return new double[] {base + 7.5 - 15 * smooth(s), -7 * Math.sin(Math.PI * s)};
        }

        /** Bones of the picture f of a mode, looking left, from the middle of the feet on the ground. */
        static double[] skeleton(String mode, int f)
        {
            final double[] k = new double[16];
            final double t = 2 * Math.PI * f / 20;
            // Standing
            k[PY] = -44 + 1.5 * Math.sin(t);
            k[CX] = -4;
            k[CY] = k[PY] - 28 + 0.8 * Math.sin(t + 0.6);
            k[SX] = k[CX] - 8;
            k[SY] = k[CY] - 30 + Math.sin(t + 1.2);
            k[JAW] = 1.5 + Math.sin(t);
            k[A1] = rad(14 + 4 * Math.sin(t));
            k[A2] = k[A1] + rad(28);
            k[B1] = rad(-10 - 4 * Math.sin(t));
            k[B2] = k[B1] + rad(24);
            k[NX] = -10;
            k[FX] = 13;
            if ("walk".equals(mode))
            {
                final double p = 2 * Math.PI * f / 30;
                final double[] near = stride(-6, p);
                final double[] far = stride(10, p + Math.PI);
                k[NX] = near[0];
                k[NY] = near[1];
                k[FX] = far[0];
                k[FY] = far[1];
                k[PY] = -43.5 - 1.5 * Math.abs(Math.sin(p));
                k[CX] = -5 + 1.5 * Math.sin(p);
                k[CY] = k[PY] - 28;
                k[SX] = k[CX] - 8 + Math.sin(p + 1);
                k[SY] = k[CY] - 30 - Math.abs(Math.sin(p));
                k[JAW] = 2 + 1.5 * Math.sin(2 * p);
                k[A1] = rad(12 + 24 * Math.sin(p + Math.PI));
                k[A2] = k[A1] + rad(30);
                k[B1] = rad(-4 + 24 * Math.sin(p));
                k[B2] = k[B1] + rad(26);
            }
            else if ("slam".equals(mode))
            {
                final double[] start = skeleton("stand", 0);
                final double[] up = start.clone();
                up[PY] = -46;
                up[CX] = -1;
                up[CY] = -75;
                up[SX] = -6;
                up[SY] = -107;
                up[JAW] = 7;
                up[FACE] = 1;
                up[A1] = rad(196);
                up[A2] = rad(216);
                up[B1] = rad(-32);
                up[B2] = rad(-6);
                final double[] down = start.clone();
                down[PX] = -2;
                down[PY] = -28;
                down[CX] = -30;
                down[CY] = -42;
                down[SX] = -52;
                down[SY] = -64;
                down[JAW] = 10;
                down[FACE] = 1;
                down[NX] = -16;
                down[FX] = 18;
                // The hand of the near arm on the ground, 66 in front
                final double[] reach = reach(down[CX] - 4, down[CY] - 12, -66, -3, UPPER, FORE, -1);
                down[A1] = reach[0];
                down[A2] = reach[1];
                down[B1] = rad(-42);
                down[B2] = rad(-18);
                final double[] out = f < 20 ? blend(start, up, smooth(f / 19.0)) : f < 26 ? blend(up, down, Math.pow((f - 19) / 6.0, 2))
                                                                                         : f < 50 ? down.clone() : blend(down, start, smooth((f - 49) / 10.0));
                if (f >= 26 && f < 50)
                {
                    final double shake = 2.5 * Math.exp(-(f - 26) / 6.0) * Math.cos((f - 26) * 1.9);
                    out[SY] += shake;
                    out[CY] += shake * 0.6;
                }
                return out;
            }
            else if ("spit".equals(mode))
            {
                final double open = f < 12 ? smooth(f / 12.0) : f < 20 ? 1 : f < 30 ? 1 - smooth((f - 20) / 10.0) : 0;
                final double back = f < 10 ? smooth(f / 10.0) : f < 18 ? 1 - 2.5 * smooth((f - 10) / 8.0) : f < 30 ? -1.5 * (1 - smooth((f - 18) / 12.0)) : 0;
                k[CX] += 3 * back;
                k[SX] += 6 * back;
                k[SY] -= 4 * open;
                k[JAW] = 1.5 + 12 * open;
                k[FACE] = f >= 4 && f < 30 ? 1 : 0;
                k[A1] = rad(14 + 40 * open);
                k[A2] = k[A1] + rad(28 + 20 * open);
                k[B1] = rad(-10 + 36 * open);
                k[B2] = k[B1] + rad(24);
            }
            else if ("hurt".equals(mode))
            {
                final double e = Math.sin(Math.PI * f / 20);
                k[CX] += 5 * e;
                k[SX] += 12 * e;
                k[SY] -= 3 * e;
                k[JAW] = 2 + 8 * e;
                k[A1] = rad(14 - 50 * e);
                k[A2] = k[A1] + rad(28 + 30 * e);
                k[B1] = rad(-10 - 30 * e);
                k[B2] = k[B1] + rad(24);
            }
            return k;
        }

        /** Angles of two bones of lengths a and b from x0, y0 to x1, y1. bend: -1 the joint behind, 1 in front. */
        static double[] reach(double x0, double y0, double x1, double y1, double a, double b, int bend)
        {
            final double dx = x1 - x0;
            final double dy = y1 - y0;
            final double d = clamp(Math.hypot(dx, dy), Math.abs(a - b) + 0.5, a + b - 0.5);
            final double line = Math.atan2(-dx, dy);
            final double first = line + bend * Math.acos(clamp((a * a + d * d - b * b) / (2 * a * d), -1, 1));
            final double[] w = way(first);
            final double jx = x0 + w[0] * a;
            final double jy = y0 + w[1] * a;
            final double tx = x0 + (x1 - x0) * d / Math.max(0.001, Math.hypot(dx, dy));
            final double ty = y0 + (y1 - y0) * d / Math.max(0.001, Math.hypot(dx, dy));
            return new double[]
            {
                first, Math.atan2(-(tx - jx), ty - jy)
            };
        }

        private static double[][] joints(double[] k)
        {
            return new double[][]
            {
                {k[CX] - 4, k[CY] - 12}, {k[CX] + 11, k[CY] - 14}, {k[PX] - 6, k[PY] + 4}, {k[PX] + 8, k[PY] + 2}
            };
        }

        /** Angles of the eight limbs: arm, hand, far arm, far hand, thigh, shin, far thigh, far shin. */
        private static double[] angles(double[] k)
        {
            final double[][] j = joints(k);
            final double[] near = reach(j[2][0], j[2][1], k[NX] + 5, k[NY] - 7, THIGH, SHIN, 1);
            final double[] far = reach(j[3][0], j[3][1], k[FX] + 5, k[FY] - 7, THIGH, SHIN, 1);
            return new double[]
            {
                k[A1], k[A2], k[B1], k[B2], near[0], near[1], far[0], far[1]
            };
        }

        private int[] put(String name, int picture, double x, double y)
        {
            final Part part = parts.get(name);
            return new int[]
            {
                picture, (int) Math.round(x - part.ax), (int) Math.round(y - part.ay)
            };
        }

        /** Picture of a limb for an angle, and the angle it is drawn at. */
        private double[] turn(String limb, double angle)
        {
            final double[] t = turns.get(limb);
            final int n = (int) clamp(Math.round((angle - t[0]) / t[1]), 0, t[2] - 1);
            return new double[]
            {
                n, t[0] + n * t[1]
            };
        }

        /** Each part of ORDER for a skeleton. The limbs take the nearest picture they have, and the next bone starts where it ends. */
        private int[][] place(double[] k)
        {
            final double[] a = angles(k);
            final double[][] j = joints(k);
            final Map<String, int[]> out = new HashMap<>();
            out.put("skull", put("skull", (int) k[FACE], k[SX], k[SY]));
            out.put("jaw", put("jaw", 0, k[SX] + 12 + k[JAW] * 0.2, k[SY] + 15 + k[JAW]));
            out.put("chest", put("chest", 0, k[CX], k[CY]));
            out.put("pelvis", put("pelvis", 0, k[PX], k[PY]));
            out.put("foot", put("foot", 0, k[NX], k[NY]));
            out.put("foot-far", put("foot-far", 0, k[FX], k[FY]));
            final String[][] chains =
            {
                {"arm", "hand"}, {"arm-far", "hand-far"}, {"thigh", "shin"}, {"thigh-far", "shin-far"}
            };
            for (int c = 0; c < 4; c++)
            {
                final double first = c < 2 ? UPPER : THIGH;
                final double second = c < 2 ? FORE : SHIN;
                final double[] one = turn(chains[c][0], a[2 * c]);
                final double[] w = way(one[1]);
                out.put(chains[c][0], put(chains[c][0], (int) one[0], j[c][0] + w[0] * first / 2, j[c][1] + w[1] * first / 2));
                final double[] two = turn(chains[c][1], a[2 * c + 1]);
                final double[] v = way(two[1]);
                out.put(chains[c][1], put(chains[c][1], (int) two[0], j[c][0] + w[0] * first + v[0] * second / 2, j[c][1] + w[1] * first + v[1] * second / 2));
            }
            final int[][] list = new int[ORDER.length][];
            for (int i = 0; i < ORDER.length; i++)
            {
                list[i] = out.get(ORDER[i]);
            }
            return list;
        }

        /** Middle of a part in a placed picture. */
        private double[] middle(int i, int[] placed)
        {
            final Part part = parts.get(ORDER[i]);
            return new double[]
            {
                placed[1] + part.w / 2.0, placed[2] + part.h / 2.0
            };
        }

        /** The parts fall in a heap: each one drops, bounces and lies. The skull rolls in front. */
        private int[][][] fall()
        {
            final int[][] from = frames.get("stand")[0];
            final int[][][] out = new int[LENGTHS[6]][ORDER.length][];
            for (int i = 0; i < ORDER.length; i++)
            {
                final Part part = parts.get(ORDER[i]);
                final double[] at = middle(i, from[i]);
                double vx = (hash(i, 1, 500) - 0.5) * 2.4 - ("skull".equals(part.name) || "jaw".equals(part.name) ? 0.9 : 0);
                double vy = -1.5 * hash(i, 2, 500);
                final double rest = -(Math.min(part.h, 40) * 0.30) - 2 - 5 * hash(i, 3, 500);
                int picture = from[i][0];
                for (int f = 0; f < out.length; f++)
                {
                    vy += 0.35;
                    at[0] += vx;
                    at[1] += vy;
                    if (at[1] > rest)
                    {
                        at[1] = rest;
                        vy = -vy * 0.35;
                        vx *= 0.6;
                    }
                    else if (part.pictures.size() > 2 && f % 3 == 0)
                    {
                        picture = (picture + 1) % part.pictures.size();
                    }
                    out[f][i] = new int[] {picture, (int) Math.round(at[0] - part.w / 2.0), (int) Math.round(at[1] - part.h / 2.0)};
                }
            }
            return out;
        }

        /** From the heap back to the standing boss, each part along a small arc. */
        private int[][][] assemble()
        {
            final int[][] heap = frames.get("fall")[LENGTHS[6] - 1];
            final int[][] to = frames.get("stand")[0];
            final int[][][] out = new int[LENGTHS[0]][ORDER.length][];
            for (int f = 0; f < out.length; f++)
            {
                final double t = smooth((f + 1) / (double) out.length);
                for (int i = 0; i < ORDER.length; i++)
                {
                    final int count = parts.get(ORDER[i]).pictures.size();
                    final int picture = f + 1 == out.length || count <= 2 ? to[i][0] : (heap[i][0] + f) % count;
                    out[f][i] = new int[] {picture, (int) Math.round(mix(heap[i][1], to[i][1], t)), (int) Math.round(mix(heap[i][2], to[i][2], t) - 12 * Math.sin(Math.PI * t))};
                }
            }
            return out;
        }

        /** Death: the bones whirl wider and wider and rise, the skull and its jaw shake and go back into the sand. */
        private int[][][] die()
        {
            final int[][] from = frames.get("stand")[0];
            final int[][][] out = new int[LENGTHS[7]][ORDER.length][];
            for (int f = 0; f < out.length; f++)
            {
                for (int i = 0; i < ORDER.length; i++)
                {
                    final Part part = parts.get(ORDER[i]);
                    if ("skull".equals(part.name) || "jaw".equals(part.name))
                    {
                        out[f][i] = new int[] {"skull".equals(part.name) ? 1 : 0, from[i][1] + (f % 2 == 0 ? -1 : 1), from[i][2] + (int) (f * 0.95)};
                        continue;
                    }
                    final double wide = 46 * smooth(f / 110.0);
                    final double a = hash(i, 4, 510) * 2 * Math.PI + f * (0.10 + 0.05 * hash(i, 5, 510)) * (i % 2 == 0 ? 1 : -1);
                    final int count = part.pictures.size();
                    out[f][i] = new int[] {count > 2 ? (from[i][0] + f / 3) % count : from[i][0], from[i][1] + (int) Math.round(Math.cos(a) * wide),
                                           from[i][2] + (int) Math.round(Math.sin(a) * wide * 0.7 - f * 0.22)};
                }
            }
            return out;
        }

        /** Parts of a picture as things to draw at x on the ground line. right: looking right. sink: lines to hide under the ground. */
        List<Actor> actors(String mode, int f, int x, int ground, boolean right, boolean onlyHead, int sink)
        {
            final List<Actor> list = new ArrayList<>();
            final int[][] placed = frames.get(mode)[f];
            for (int i = 0; i < ORDER.length; i++)
            {
                final Part part = parts.get(ORDER[i]);
                final boolean head = "skull".equals(part.name) || "jaw".equals(part.name);
                if (onlyHead && !head)
                {
                    continue;
                }
                Plane picture = part.pictures.get(placed[i][0]);
                final int y = ground + placed[i][2] + (head ? sink : 0);
                if (head && y + part.h > ground)
                {
                    // Cut at the ground line
                    final Plane cut = new Plane(part.w, part.h);
                    for (int row = 0; row < Math.min(part.h, ground - y); row++)
                    {
                        System.arraycopy(picture.data, row * part.w, cut.data, row * part.w, part.w);
                    }
                    picture = cut;
                }
                list.add(new Actor(picture, right ? x - placed[i][1] - part.w : x + placed[i][1], y, right));
            }
            return list;
        }
    }

    /** The fight as BOSS.md tells it, to draw the previews: one call of step per frame. */
    static final class Fight
    {
        final Boss boss;
        double x;
        boolean right;
        String mode = "rise";
        int f;
        int delay;
        int hp = Boss.HIT_POINTS;
        int flash;
        int phase;
        boolean spitNext;
        int walked;
        int quake;
        /** Walks that the end of the table cut short. */
        int stopped;
        /** Thrown bones: x, y, speed x, speed y. */
        final List<double[]> thrown = new ArrayList<>();

        Fight(Boss boss, double x)
        {
            this.boss = boss;
            this.x = x;
        }

        void step(double hero, int strength)
        {
            flash = Math.max(0, flash - 1);
            quake = Math.max(0, quake - 1);
            final boolean open = !"rise".equals(mode) && !"assemble".equals(mode) && !"fall".equals(mode) && !"die".equals(mode);
            if (strength > 0 && flash == 0 && open)
            {
                hp -= strength;
                flash = Boss.FLASH;
                if (hp <= 0)
                {
                    start("die");
                }
                else if (hp <= Boss.HIT_POINTS * (2 - phase) / 3)
                {
                    phase++;
                    start("fall");
                }
                else if ("stand".equals(mode) || "walk".equals(mode))
                {
                    start("hurt");
                }
            }
            for (double[] b : thrown)
            {
                b[0] += b[2];
                b[1] += b[3];
                b[3] += 0.25;
            }
            thrown.removeIf(b -> b[1] > 0);
            switch (mode)
            {
                case "rise" ->
                {
                    if (++f == Boss.RISE)
                    {
                        start("assemble");
                    }
                }
                case "assemble" ->
                {
                    if (++f == 30)
                    {
                        start("stand");
                        delay = Boss.DELAYS[phase];
                    }
                }
                case "stand" ->
                {
                    f = (f + 1) % 20;
                    if (--delay < 0 && f == 0)
                    {
                        right = hero > x;
                        walked = 0;
                        if (edge())
                        {
                            stopped++;
                            start("slam");
                            spitNext = true;
                        }
                        else
                        {
                            start("walk");
                        }
                    }
                }
                case "walk" ->
                {
                    x += (right ? 1 : -1) * Boss.SPEEDS[phase];
                    f = (f + 1) % 30;
                    walked++;
                    if (f % 15 == 0 && spitNext && phase > 0 && walked >= 30)
                    {
                        start("spit");
                        spitNext = false;
                    }
                    else if (f % 15 == 0 && (Math.abs(hero - x) <= 72 || walked >= 150 || edge()))
                    {
                        stopped += Math.abs(hero - x) > 72 && walked < 150 ? 1 : 0;
                        start("slam");
                        spitNext = true;
                    }
                }
                case "slam" ->
                {
                    if (++f == 26)
                    {
                        quake = 16;
                    }
                    if (f == 60)
                    {
                        start("stand");
                        delay = Boss.DELAYS[phase];
                    }
                }
                case "spit" ->
                {
                    f++;
                    if (f == 14 || f == 24 && phase == 2)
                    {
                        final double far = clamp(Math.abs(hero - x) / 32, 1, 4);
                        thrown.add(new double[] {x + (right ? 40 : -40), -72, (right ? far : -far), -1.75});
                    }
                    if (f == 40)
                    {
                        start("stand");
                        delay = Boss.DELAYS[phase];
                    }
                }
                case "hurt" ->
                {
                    if (++f == 20)
                    {
                        start("stand");
                    }
                }
                case "fall" ->
                {
                    if (++f == 150)
                    {
                        start("assemble");
                    }
                }
                default ->
                {
                    f = Math.min(f + 1, 2 * 150 - 1);
                }
            }
        }

        private void start(String next)
        {
            mode = next;
            f = 0;
        }

        /** Too near the end of the table it walks to: the hand must find the rock. */
        private boolean edge()
        {
            final Land table = ARENA.lands().get(0);
            return right ? x > table.x1 - Boss.MARGIN : x < table.x0 + Boss.MARGIN;
        }

        List<Actor> actors(int ground, int step)
        {
            final List<Actor> list = new ArrayList<>();
            final int bx = (int) Math.round(x);
            // A hit boss is shown one frame in two
            if (flash == 0 || flash % 2 == 0)
            {
                switch (mode)
                {
                    case "rise" -> list.addAll(boss.actors("stand", 0, bx, ground, right, true, Boss.RISE - f));
                    case "fall" -> list.addAll(boss.actors("fall", Math.min(f, 49), bx, ground, right, false, 0));
                    case "die" -> list.addAll(boss.actors("die", f / 2, bx, ground, right, false, 0));
                    default -> list.addAll(boss.actors(mode, f, bx, ground, right, false, 0));
                }
            }
            for (double[] b : thrown)
            {
                list.add(new Actor(boss.bone.get(step / 3 % 8), (int) b[0] - 16, ground + (int) b[1] - 16, false));
            }
            return list;
        }
    }

    record Actor(Plane picture, int x, int y, boolean flip)
    {
    }

    private Desert()
    {
    }
}
