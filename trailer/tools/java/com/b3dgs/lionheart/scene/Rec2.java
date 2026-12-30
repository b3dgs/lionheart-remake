package com.b3dgs.lionheart.scene;

import java.awt.Canvas;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Trailer recorder over the real scenes of the game: the launcher menu, then the mode it starts.
 * <p>
 * Arguments {@code key=value}: size, fps, refresh, options (members of the options file), lang, players, data (folder
 * read before the packaged files), out, outsize (frames scaled to it), window (the window the play is presented in,
 * for the zoom), playtest, p2delay, script (events of any player), extra (step:action presses of the first player),
 * from, to (steps of the play), log, menu (steps of the launcher menu recorded before the start).
 * </p>
 */
public final class Rec2
{
    private static final int CAPACITY = 16384;

    private final Map<String, String> a;
    private final HeadlessPlatform platform;
    private final AwtRenderBackend backend;
    private final CommandBuffer frame;
    private final List<Scene> switched = new ArrayList<>();
    private final Take out;
    private final int fps;
    private final int outWidth;
    private final int outHeight;
    private final boolean smooth;
    private ViewSize current;
    private int[] pixels = new int[0];
    private byte[] rgb = new byte[0];
    private BufferedImage scaled;
    private long frames;

    private Rec2(Map<String, String> a) throws IOException
    {
        this.a = a;
        fps = Integer.parseInt(a.getOrDefault("fps", "60"));
        final ViewSize size = size(a.getOrDefault("size", "426x240"));
        current = size;
        if (a.containsKey("outsize"))
        {
            final ViewSize o = size(a.get("outsize"));
            outWidth = o.width();
            outHeight = o.height();
        }
        else
        {
            outWidth = 0;
            outHeight = 0;
        }
        smooth = "1".equals(a.get("smooth"));
        platform = new HeadlessPlatform(1920, 1080, Game.display(), new Log().getSink());
        platform.setLogicalSize(new LogicalSize(size.width(), size.height()));
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        frame = new CommandBuffer(size.width(), size.height(), CAPACITY);
        out = new Take(a.get("take"), a.get("takesize"), Integer.parseInt(a.getOrDefault("fps", "60")));
    }

    private static ViewSize size(String text)
    {
        final String[] wh = text.split("x");
        return new ViewSize(Integer.parseInt(wh[0]), Integer.parseInt(wh[1]));
    }

    private static Map<String, String> parse(String[] args)
    {
        final Map<String, String> map = new HashMap<>();
        for (final String arg : args)
        {
            final int i = arg.indexOf('=');
            map.put(arg.substring(0, i), arg.substring(i + 1));
        }
        return map;
    }

    private static MemoryProvider overlay(String folder) throws IOException
    {
        final MemoryProvider provider = new MemoryProvider();
        if (folder != null)
        {
            final Path root = Path.of(folder);
            try (var stream = Files.walk(root))
            {
                for (final Path path : (Iterable<Path>) stream.filter(Files::isRegularFile)::iterator)
                {
                    final String key = root.relativize(path).toString().replace(File.separatorChar, '/');
                    try (OutputStream output = provider.openWrite(new ResourceKey(key)))
                    {
                        output.write(Files.readAllBytes(path));
                    }
                }
            }
        }
        return provider;
    }

    private static Action action(String name)
    {
        for (final Action action : Actions.LIST)
        {
            if (action.name().equals(name))
            {
                return action;
            }
        }
        throw new IllegalArgumentException(name);
    }

    /** Draw the scene and write the frame. */
    private void write(Scene scene, double alpha) throws IOException
    {
        frame.clear();
        scene.render(alpha, 1.0 / fps);
        backend.present(frame);
        final int width = frame.getLogicalWidth();
        final int height = frame.getLogicalHeight();
        if (pixels.length != width * height)
        {
            pixels = new int[width * height];
        }
        backend.capture(FrameSource.LOGICAL, pixels);
        final int[] source;
        final int count;
        if (outWidth > 0 && (width != outWidth || height != outHeight))
        {
            if (scaled == null)
            {
                scaled = new BufferedImage(outWidth, outHeight, BufferedImage.TYPE_INT_RGB);
            }
            if ("1".equals(a.get("sharp")) && width <= outWidth && height <= outHeight)
            {
                sharp(pixels, width, height, ((DataBufferInt) scaled.getRaster().getDataBuffer()).getData());
                writeRgb(((DataBufferInt) scaled.getRaster().getDataBuffer()).getData(), outWidth * outHeight);
                return;
            }
            final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            image.setRGB(0, 0, width, height, pixels, 0, width);
            final Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                               smooth ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                                      : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(image, 0, 0, outWidth, outHeight, null);
            g.dispose();
            source = ((DataBufferInt) scaled.getRaster().getDataBuffer()).getData();
            count = outWidth * outHeight;
        }
        else
        {
            source = pixels;
            count = width * height;
        }
        writeRgb(source, count);
    }

    /** Box filter: each pixel of the result is the mean of the part of the source it covers. */
    private void sharp(int[] src, int sw, int sh, int[] dst)
    {
        final int ow = outWidth;
        final int oh = outHeight;
        final int[] x0 = new int[ow];
        final int[] x1 = new int[ow];
        final int[] wx = new int[ow];
        for (int x = 0; x < ow; x++)
        {
            final double a0 = x * (double) sw / ow;
            final double a1 = (x + 1) * (double) sw / ow;
            final int i0 = (int) Math.floor(a0);
            final int i1 = Math.min(sw - 1, (int) Math.floor(a1 - 1e-9));
            x0[x] = i0;
            x1[x] = i1;
            wx[x] = i1 == i0 ? 256 : (int) Math.round(256 * (i0 + 1 - a0) / (a1 - a0));
        }
        for (int y = 0; y < oh; y++)
        {
            final double b0 = y * (double) sh / oh;
            final double b1 = (y + 1) * (double) sh / oh;
            final int j0 = (int) Math.floor(b0);
            final int j1 = Math.min(sh - 1, (int) Math.floor(b1 - 1e-9));
            final int wy = j1 == j0 ? 256 : (int) Math.round(256 * (j0 + 1 - b0) / (b1 - b0));
            final int r0 = j0 * sw;
            final int r1 = j1 * sw;
            int o = y * ow;
            for (int x = 0; x < ow; x++)
            {
                final int w = wx[x];
                final int p00 = src[r0 + x0[x]];
                final int p01 = src[r0 + x1[x]];
                final int p10 = src[r1 + x0[x]];
                final int p11 = src[r1 + x1[x]];
                int out = 0;
                for (int s = 16; s >= 0; s -= 8)
                {
                    final int top = (p00 >> s & 255) * w + (p01 >> s & 255) * (256 - w);
                    final int bottom = (p10 >> s & 255) * w + (p11 >> s & 255) * (256 - w);
                    out |= (top * wy + bottom * (256 - wy) + 32768 >> 16) << s;
                }
                dst[o++] = out;
            }
        }
    }

    private void writeRgb(int[] source, int count) throws IOException
    {
        out.frame(count == source.length ? source : java.util.Arrays.copyOf(source, count));
        frames++;
    }

    private void run() throws Exception
    {
        final ViewSize size = size(a.getOrDefault("size", "426x240"));
        final int refresh = Integer.parseInt(a.getOrDefault("refresh", "60"));
        final int count = Integer.parseInt(a.getOrDefault("players", "1"));
        final String options = a.getOrDefault("options", "\"dynamicEffects\": true, \"swordLevel\": true");
        final Resources resources = Game.createResources(overlay(a.get("data")));

        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write(("{\"format\": \"lionheart.options\", \"version\": 4, " + options + "}")
                                                                                               .getBytes(StandardCharsets.UTF_8));
        }
        final Saves saves = new Saves(storage, new Log());
        saves.loadOptions();
        System.err.println("options mode=" + saves.getOptions().mode()
                           + " story="
                           + saves.getOptions().story()
                           + " stage="
                           + saves.getOptions().stage()
                           + " difficulty="
                           + saves.getOptions().difficulty());

        final List<Player> players = Actions.createPlayers(count);
        final List<ActionFrame> inputs = new ArrayList<>();
        players.forEach(player -> inputs.add(new ActionFrame(Actions.LIST)));
        final PlayServices services = new PlayServices(resources,
                                                       backend.getTextureStore(),
                                                       Strings.load(resources,
                                                                    a.getOrDefault("lang", Strings.REFERENCE)),
                                                       AudioSetup.createSilent(resources),
                                                       null,
                                                       null,
                                                       "1".equals(a.get("debug")) ? DeveloperMode.DEBUG
                                                                                   : DeveloperMode.OFF,
                                                       saves,
                                                       null,
                                                       null,
                                                       null,
                                                       null);
        final MenuScenes menus = new MenuScenes(services, switched::add, new MenuScenes.Frame(frame, size, wanted ->
        {
            if (!wanted.equals(current))
            {
                frame.resize(wanted.width(), wanted.height());
                platform.setLogicalSize(new LogicalSize(wanted.width(), wanted.height()));
                current = wanted;
            }
            return wanted;
        }), players, false, filter -> true, refresh);
        if (a.containsKey("intro"))
        {
            final boolean dynamic = "1".equals(a.get("intro"));
            // as scene.Startup does: without it the renderer has no effect of the cinematics and none is drawn
            com.b3dgs.lionheart.cinematic.effect.EffectFilter.register(backend);
            final CinematicEffects effects = new CinematicEffects(backend, () -> dynamic);
            if (a.containsKey("extro"))
            {
                // the ending played in place of the intro: extro=amulet or extro=none
                final CinematicScene.Program ending = "none".equals(a.get("extro")) ? CinematicScene.extroWithoutAmulet()
                                                                                    : CinematicScene.extroWithAmulet();
                menus.setIntro(next -> new CinematicScene(menus::getServices,
                                                          frame,
                                                          MenuScenes.getSceneSize(size),
                                                          players.get(0).getState(),
                                                          switched::add,
                                                          next,
                                                          ending,
                                                          effects));
            }
            else
            {
            menus.setIntro(CinematicScene.intro(menus::getServices,
                                                frame,
                                                MenuScenes.getSceneSize(size),
                                                players.get(0).getState(),
                                                switched::add,
                                                effects));
            }
        }
        final LauncherFlow flow = new LauncherFlow(menus, switched::add, frame, players, false);
        flow.setFiles(new PackagedFiles(null));
        menus.setLauncher(flow::create);

        // The launcher menu
        final LauncherScene menu = flow.create();
        menu.enter();
        final int menuSteps = Integer.parseInt(a.getOrDefault("menu", "0"));
        final int menuTotal = Math.max(menuSteps, com.b3dgs.lionheart.menu.MenuFade.STEPS);
        int stepped = 0;
        if (menuSteps > 0)
        {
            final Map<Integer, String> changes = new HashMap<>();
            if (a.containsKey("menuscript"))
            {
                for (final String item : a.get("menuscript").split(","))
                {
                    final String[] parts = item.split(":", 2);
                    changes.put(Integer.valueOf(parts[0]), parts[1]);
                }
            }
            final long last = (long) Math.floor(menuSteps * fps / 50.0);
            for (long f = 0; f < last; f++)
            {
                final double time = f * 50.0 / fps;
                final int target = (int) Math.floor(time) + 1;
                while (stepped < target)
                {
                    final String change = changes.get(Integer.valueOf(stepped));
                    if (change != null)
                    {
                        for (final String one : change.split("/"))
                        {
                            MenuScript.apply(flow.getModel(), one);
                        }
                    }
                    menu.update(0.02);
                    stepped++;
                }
                write(menu, time - Math.floor(time));
            }
        }
        while (stepped < menuTotal)
        {
            menu.update(0.02);
            stepped++;
        }
        if ("1".equals(a.get("menuonly")))
        {
            menu.exit();
            return;
        }
        final Scene scene;
        if (a.containsKey("direct"))
        {
            // A stage alone, without a mode: no clock, no loading picture.
            menu.exit();
            ResourceKey key = a.containsKey("stage") ? new ResourceKey(a.get("stage")) : null;
            if (key == null)
            {
                final byte[] bytes = resources.readBytes(new ResourceKey("playtests/" + a.get("playtest")), 1 << 22);
                key = new ResourceKey(new JsonReader().read(bytes, "playtest").asObject().get("level").asString());
            }
            final StageStart start = a.containsKey("level") ? StageStart.ofLevel(resources,
                                                                                 new ResourceKey(a.get("level")))
                                                            : new StageStart(key,
                                                                             a.getOrDefault("levels",
                                                                                            StageStart.NORMAL),
                                                                             Double.parseDouble(a.getOrDefault("strength",
                                                                                                               "1.0")),
                                                                             com.b3dgs.lionengine.composition.level.LevelProgress.NO_ORDER,
                                                                             false);
            final PlayScene play = new PlayScene(frame,
                                                 menus.getSize(),
                                                 players,
                                                 menus.prepare(),
                                                 new PlaySetup(start.stage(), null, null),
                                                 false,
                                                 "1".equals(a.get("split")) ? ScreenPlan.SPLIT : ScreenPlan.SHARED);
            scene = play.alone(start, () ->
            {
                // Nothing after the stage
            });
        }
        else
        {
            flow.getModel().start();
            for (int i = 0; i < com.b3dgs.lionheart.menu.MenuFade.STEPS && switched.isEmpty(); i++)
            {
                menu.update(0.02);
            }
            menu.exit();
            scene = switched.remove(0);
        }
        scene.enter();
        if (scene instanceof final PlayScene play)
        {
            play(play, inputs);
        }
        else
        {
            other(scene);
        }
        scene.exit();
    }

    /** A scene that is not a play: the cinematics. Stepped without input. */
    private void other(Scene scene) throws IOException
    {
        final int from = Integer.parseInt(a.getOrDefault("from", "0"));
        final int to = Integer.parseInt(a.getOrDefault("to", "1000"));
        int done = 0;
        final long first = (long) Math.ceil(from * fps / 50.0);
        final long last = (long) Math.floor(to * fps / 50.0);
        for (long f = first; f < last; f++)
        {
            final double time = f * 50.0 / fps;
            final int target = (int) Math.floor(time) + 1;
            while (done < target)
            {
                scene.update(0.02);
                done++;
            }
            write(scene, time - Math.floor(time));
        }
        System.err.println("frames " + frames + " steps " + done + " scene " + scene.getClass().getSimpleName());
    }

    private void play(PlayScene play, List<ActionFrame> inputs) throws IOException
    {
        final int count = inputs.size();
        // Events by player
        final List<List<Object[]>> events = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            events.add(new ArrayList<>());
        }
        int steps = Integer.parseInt(a.getOrDefault("steps", "1000"));
        if (a.containsKey("playtest"))
        {
            final byte[] bytes = a.get("playtest").startsWith("/") ? Files.readAllBytes(Path.of(a.get("playtest")))
                                                                   : SpeedrunWalk.RESOURCES.readBytes(new ResourceKey("playtests/"
                                                                                                                      + a.get("playtest")),
                                                                                                      1 << 22);
            final JsonObject script = new JsonReader().read(bytes, "playtest").asObject();
            final JsonArray input = script.get("input").asArray();
            final int delay = Integer.parseInt(a.getOrDefault("p2delay", "-1"));
            for (int i = 0; i < input.size(); i++)
            {
                final JsonObject event = input.get(i).asObject();
                final Object[] e =
                {
                    Integer.valueOf(event.get("step").asInt()), action(event.get("action").asString()),
                    Boolean.valueOf(event.get("down").asBoolean())
                };
                events.get(0).add(e);
                if (count > 1 && delay >= 0)
                {
                    events.get(1).add(new Object[]
                    {
                        Integer.valueOf(event.get("step").asInt() + delay), e[1], e[2]
                    });
                }
            }
            if (!a.containsKey("steps"))
            {
                steps = script.get("steps").asInt();
            }
        }
        if (a.containsKey("script"))
        {
            final JsonArray input = new JsonReader().read(Files.readAllBytes(Path.of(a.get("script"))), "script")
                                                    .asArray();
            for (int i = 0; i < input.size(); i++)
            {
                final JsonObject event = input.get(i).asObject();
                events.get(event.get("player").asInt()).add(new Object[]
                {
                    Integer.valueOf(event.get("step").asInt()), action(event.get("action").asString()),
                    Boolean.valueOf(event.get("down").asBoolean())
                });
            }
        }
        // Presses of one step of the first player: step:action
        final Map<Integer, List<Action>> presses = new HashMap<>();
        if (a.containsKey("extra"))
        {
            for (final String item : a.get("extra").split(","))
            {
                final String[] parts = item.split(":");
                presses.computeIfAbsent(Integer.valueOf(parts[0]), k -> new ArrayList<>()).add(action(parts[1]));
            }
        }
        final int from = Integer.parseInt(a.getOrDefault("from", "0"));
        final int to = Integer.parseInt(a.getOrDefault("to", String.valueOf(steps)));
        final ViewSize window = a.containsKey("window") ? size(a.get("window")) : null;
        final PrintWriter log = a.containsKey("log") ? new PrintWriter(a.get("log")) : null;
        if (log != null)
        {
            log.println("step,x,y,hp,lives,actors,boss,ended,restarts,x2,y2,hp2");
        }

        // The loading picture, if any, waits for the button.
        int waited = 0;
        while ((play.isLoading() || play.getPlay() == null || play.getPlay().isBlack()) && waited < 2000)
        {
            inputs.forEach(ActionFrame::clear);
            inputs.get(0).setDigital(Actions.ATTACK, waited % 2 == 0, waited % 2 == 0, waited % 2 == 1);
            play.step(inputs);
            waited++;
        }
        inputs.forEach(ActionFrame::clear);
        System.err.println("waited " + waited + " loading steps");

        final Duel duel = "versus".equals(a.get("ai")) ? new Duel(Long.parseLong(a.getOrDefault("seed", "1"))) : null;
        final boolean[][] down = new boolean[count][Actions.LIST.size()];
        final int[] next = new int[count];
        int done = 0;
        final long first = (long) Math.ceil(from * fps / 50.0);
        final long last = (long) Math.floor(to * fps / 50.0);
        for (long f = first; f < last; f++)
        {
            final double time = f * 50.0 / fps;
            final int target = (int) Math.floor(time) + 1;
            final double alpha = fps == 50 ? 1.0 : time - Math.floor(time);
            while (done < target)
            {
                for (int p = 0; p < count; p++)
                {
                    final boolean[] held = down[p].clone();
                    final List<Object[]> list = events.get(p);
                    while (next[p] < list.size() && ((Integer) list.get(next[p])[0]).intValue() <= done)
                    {
                        final Object[] e = list.get(next[p]);
                        down[p][((Action) e[1]).id()] = ((Boolean) e[2]).booleanValue();
                        next[p]++;
                    }
                    final ActionFrame input = inputs.get(p);
                    input.clear();
                    for (final Action action : Actions.LIST)
                    {
                        final int i = action.id();
                        input.setDigital(action, down[p][i], down[p][i] && !held[i], !down[p][i] && held[i]);
                    }
                }
                if (duel != null && play.getPlay() != null)
                {
                    duel.step(play.getPlay(), inputs);
                }
                final List<Action> pressed = presses.get(Integer.valueOf(done));
                if (pressed != null)
                {
                    for (final Action action : pressed)
                    {
                        inputs.get(0).setDigital(action, true, true, false);
                    }
                }
                play.step(inputs);
                done++;
                if (log != null && play.getPlay() != null)
                {
                    final StagePlay p = play.getPlay();
                    log.println(done + "," + Math.round(p.getPlace(0).getX() * 16) + ","
                                + Math.round(p.getPlace(0).getY() * 16) + "," + p.getStock(0).getHitPoints() + ","
                                + p.getStock(0).getLives() + "," + p.getActors().getCount() + ","
                                + (p.getBossSwitch() != null && p.getBossSwitch().isSwitched() ? 1 : 0) + ","
                                + (p.isEnded() ? 1 : 0) + "," + p.getRestarts(0)
                                + (count > 1 ? "," + Math.round(p.getPlace(1).getX() * 16) + ","
                                               + Math.round(p.getPlace(1).getY() * 16) + ","
                                               + p.getStock(1).getHitPoints()
                                             : ",,,"));
                }
            }
            if (window != null)
            {
                play.present(ScalingPolicy.STRETCH, window.width(), window.height(), DenseTextures.DENSEST);
            }
            write(play, alpha);
        }
        if (log != null)
        {
            log.close();
        }
        final StagePlay p = play.getPlay();
        System.err.println("frames " + frames + " steps " + done + " ended " + (p != null && p.isEnded()) + " hp "
                           + (p != null ? p.getStock(0).getHitPoints() : -1) + " result " + play.getResult()
                           + " frame " + current.width() + "x" + current.height());
    }

    public static void main(String[] args) throws Exception
    {
        final Rec2 rec = new Rec2(parse(args));
        try
        {
            rec.run();
        }
        finally
        {
            rec.out.close();
        }
        System.exit(0);
    }
}
