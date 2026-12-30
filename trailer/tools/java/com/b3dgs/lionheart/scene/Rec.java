package com.b3dgs.lionheart.scene;

import java.awt.Canvas;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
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
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.hqx.HqxTable;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Trailer recorder: plays a stage from a playtest (or without input) and writes raw RGB frames.
 */
public final class Rec
{
    private static final int CAPACITY = 16384;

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

    /** Overlay provider from a folder: files read before the packaged ones. */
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

    /**
     * List the actors of a step: type, middle x, bottom y (pixels, y up), hit points, h if it can be hit, d if dead.
     *
     * @param play The play.
     * @return The actors, separated by a space.
     */
    private static String actors(StagePlay play)
    {
        final com.b3dgs.lionheart.actor.Actors actors = play.getActors();
        final StringBuilder builder = new StringBuilder();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id))
            {
                final com.b3dgs.lionheart.actor.Actor actor = actors.get(id);
                builder.append(builder.length() > 0 ? " " : "")
                       .append(actor.getType())
                       .append(':')
                       .append(Math.round(actors.getCenterX(id) * 16))
                       .append(':')
                       .append(Math.round(actors.getBottom(id) * 16))
                       .append(':')
                       .append(actor.getHitPoints())
                       .append(actor.isHittable() ? "h" : "")
                       .append(actor.isDead() ? "d" : "");
            }
        }
        return builder.toString();
    }

    /**
     * List the effects asked in the last step.
     *
     * @param play The play.
     * @return Their numbers, separated by a space.
     */
    private static String effects(StagePlay play)
    {
        final StringBuilder builder = new StringBuilder();
        for (int i = 0; i < StagePlay.EFFECTS; i++)
        {
            if (play.getLog().isHeard(i))
            {
                builder.append(builder.length() > 0 ? " " : "").append(i);
            }
        }
        return builder.toString();
    }

    public static void main(String[] args) throws Exception
    {
        final Map<String, String> a = parse(args);
        final boolean probe = a.containsKey("probe");
        // The routes of the forced scrollings are recorded in the view of 320 x 240 (docs/remake/views.md, "Decisions", 2):
        // hold=320 holds the hero by the edges of that view in the wider one drawn (StageCamera patched by build.sh).
        if (a.containsKey("hold"))
        {
            System.setProperty("trailer.hold", a.get("hold"));
        }
        final String[] wh = a.getOrDefault("size", "426x240").split("x");
        final ViewSize size = new ViewSize(Integer.parseInt(wh[0]), Integer.parseInt(wh[1]));
        final int fps = Integer.parseInt(a.getOrDefault("fps", "60"));
        final int refresh = Integer.parseInt(a.getOrDefault("refresh", "60"));
        final int players = Integer.parseInt(a.getOrDefault("players", "1"));
        final int count = Integer.parseInt(a.getOrDefault("views", "1"));
        final String options = a.getOrDefault("options", "\"dynamicEffects\": true, \"swordLevel\": true");
        final String levels = a.getOrDefault("levels", StageStart.NORMAL);
        final double strength = Double.parseDouble(a.getOrDefault("strength", "1.0"));
        final Resources resources = Game.createResources(overlay(a.get("data")));

        // Playtest input
        JsonArray events = null;
        ResourceKey key = a.containsKey("stage") ? new ResourceKey(a.get("stage")) : null;
        int steps = Integer.parseInt(a.getOrDefault("steps", "1000"));
        if (a.containsKey("playtest"))
        {
            final byte[] bytes = a.get("playtest").startsWith("/") ? Files.readAllBytes(Path.of(a.get("playtest")))
                                 : resources.readBytes(new ResourceKey("playtests/" + a.get("playtest")), 1 << 22);
            final JsonObject script = new JsonReader().read(bytes, "playtest").asObject();
            events = script.get("input").asArray();
            if (key == null)
            {
                key = new ResourceKey(script.get("level").asString());
            }
            if (!a.containsKey("steps"))
            {
                steps = script.get("steps").asInt();
            }
        }
        final int from = Integer.parseInt(a.getOrDefault("from", "0"));
        final int to = Integer.parseInt(a.getOrDefault("to", String.valueOf(steps)));
        final int every = Integer.parseInt(a.getOrDefault("every", "1"));

        // Options and services
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write(("{\"format\": \"lionheart.options\", \"version\": 4, " + options + "}")
                                                                                               .getBytes(StandardCharsets.UTF_8));
        }
        final Saves saves = new Saves(storage, new Log());
        saves.loadOptions();

        final List<ActionFrame> inputs = new ArrayList<>();
        for (int player = 0; player < players; player++)
        {
            inputs.add(new ActionFrame(Actions.LIST));
        }
        final List<PlayerView> views = PlayTouch.split(size, count);
        final ViewSize largest = count == 1 ? views.get(0).getLargest() : size;
        // surface=WxH: the size of the window drawn to, captured with its filter (filter=hq2x or crt) in place of the
        // logical frame
        final ViewSize surface;
        if (a.containsKey("surface"))
        {
            final String[] sw = a.get("surface").split("x");
            surface = new ViewSize(Integer.parseInt(sw[0]), Integer.parseInt(sw[1]));
        }
        else
        {
            surface = null;
        }
        final HeadlessPlatform platform = new HeadlessPlatform(surface != null ? surface.width()
                                                                               : largest.width() * DenseTextures.DENSEST,
                                                               surface != null ? surface.height()
                                                                               : largest.height()
                                                                                 * DenseTextures.DENSEST,
                                                               Game.display(),
                                                               new Log().getSink());
        platform.setLogicalSize(new LogicalSize(size.width(), size.height()));
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        if (a.containsKey("filter"))
        {
            backend.registerHqx(new HqxTable());
            final OutputFilter filter = "crt".equals(a.get("filter")) ? OutputFilter.CRT : OutputFilter.HQ2X;
            System.err.println("filter " + filter.id() + " supported " + backend.isSupported(filter) + " prepared "
                               + backend.prepare(filter));
            final Still still = new Still();
            platform.start(still, still);
            platform.apply(platform.getDisplayRequest().withFilters(List.of(filter)));
            System.err.println("resize " + platform.resize(surface.width(), surface.height()));
            try
            {
                platform.iterate();
            }
            catch (final RuntimeException exception)
            {
                System.err.println("iterate " + exception);
            }
            still.deliverAll();
            System.err.println("effective " + platform.getEffectiveResult() + " request "
                               + platform.getDisplayRequest().filters());
        }
        final PlayServices base = new PlayServices(resources,
                                                   backend.getTextureStore(),
                                                   Strings.load(resources, a.getOrDefault("lang", Strings.REFERENCE)),
                                                   AudioSetup.createSilent(resources),
                                                   null,
                                                   null,
                                                   false,
                                                   saves);
        final PlayServices services = new MenuScenes(base, scene ->
        {
            // Not switched
        }, new CommandBuffer(size.width(), size.height(), 1024), size, Actions.createPlayers(players), false,
                                                     filter -> true, refresh).getServices();
        final StageStart start;
        if (a.containsKey("level"))
        {
            start = StageStart.ofLevel(resources, new ResourceKey(a.get("level")));
        }
        else
        {
            start = new StageStart(key, levels, strength, LevelProgress.NO_ORDER, false);
        }
        final PlayStage stage = new PlayStage(services, start, Actions.createPlayers(players), views, size);

        final boolean[] down = new boolean[Actions.LIST.size()];
        int next = 0;
        final int width = size.width();
        final int height = size.height();
        final int[] pixels = surface != null ? new int[surface.width() * surface.height()] : new int[width * height];
        final byte[] rgb = new byte[width * height * 3];
        final CommandBuffer commands = new CommandBuffer(width, height, CAPACITY);
        long frames = 0;
        final java.io.PrintWriter log = a.containsKey("log") ? new java.io.PrintWriter(a.get("log")) : null;
        final java.io.PrintWriter actorsLog = a.containsKey("actors") ? new java.io.PrintWriter(a.get("actors")) : null;
        if (log != null)
        {
            log.println("step,x,y,hp,lives,actors,boss,ended,restarts,pose,effects");
        }
        try (Take take = probe ? null : new Take(a.get("take"), surface != null ? surface.width() + "x" + surface.height() : width + "x" + height, fps))
        {
            String pose = "";
            int done = 0;
            // Frame n is at time n / fps: steps done = floor(time * 50) + 1, alpha the part of the next step.
            final long firstFrame = (long) Math.ceil(from * fps / 50.0);
            final long lastFrame = (long) Math.floor(to * fps / 50.0);
            for (long frame = firstFrame; frame < lastFrame; frame += every)
            {
                final double time = frame * 50.0 / fps;
                final int target = (int) Math.floor(time) + 1;
                final double alpha = fps == 50 ? 1.0 : time - Math.floor(time);
                while (done < target)
                {
                    final boolean[] held = down.clone();
                    if (events != null)
                    {
                        while (next < events.size() && events.get(next).asObject().get("step").asInt() == done)
                        {
                            final JsonObject event = events.get(next).asObject();
                            down[action(event.get("action").asString()).id()] = event.get("down").asBoolean();
                            next++;
                        }
                    }
                    final ActionFrame input = inputs.get(0);
                    input.clear();
                    for (final Action action : Actions.LIST)
                    {
                        final int i = action.id();
                        input.setDigital(action, down[i], down[i] && !held[i], !down[i] && held[i]);
                    }
                    if (stage.getPlay().step(inputs))
                    {
                        stage.step();
                    }
                    done++;
                    if (actorsLog != null)
                    {
                        actorsLog.println(done + ";" + actors(stage.getPlay()));
                    }
                    if (take != null)
                    {
                        // marks of the take: what is heard, and each change of the pose of the hero
                        final StagePlay marked = stage.getPlay();
                        for (final String effect : effects(marked).split(" "))
                        {
                            if (!effect.isEmpty())
                            {
                                take.mark(done, "effect", effect);
                            }
                        }
                        final String now = String.valueOf(marked.getHeroes().getPose(marked.getHeroes().get(marked.getHero(0))));
                        if (!now.equals(pose))
                        {
                            take.mark(done, "pose", now);
                            pose = now;
                        }
                    }
                    if (log != null)
                    {
                        final StagePlay play = stage.getPlay();
                        log.println(done + "," + Math.round(play.getPlace(0).getX() * 16) + ","
                                    + Math.round(play.getPlace(0).getY() * 16) + "," + play.getStock(0).getHitPoints()
                                    + "," + play.getStock(0).getLives() + "," + play.getActors().getCount() + ","
                                    + (play.getBossSwitch() != null && play.getBossSwitch().isSwitched() ? 1 : 0) + ","
                                    + (play.isEnded() ? 1 : 0) + "," + play.getRestarts(0) + ","
                                    + play.getHeroes().getPose(play.getHeroes().get(play.getHero(0))) + ","
                                    + effects(play));
                    }
                }
                if (probe)
                {
                    continue;
                }
                commands.clear();
                stage.render(commands, alpha);
                backend.present(commands);
                backend.capture(surface != null ? FrameSource.SURFACE : FrameSource.LOGICAL, pixels);
                take.frame(pixels);
                frames++;
            }
            System.err.println("frames " + frames + " steps " + done + " ended " + stage.getPlay().isEnded() + " hp "
                               + stage.getPlay().getStock(0).getHitPoints());
        }
        if (log != null)
        {
            log.close();
        }
        if (actorsLog != null)
        {
            actorsLog.close();
        }
        stage.close();
        System.exit(0);
    }
}
