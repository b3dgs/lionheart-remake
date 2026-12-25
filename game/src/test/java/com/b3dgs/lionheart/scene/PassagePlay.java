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
package com.b3dgs.lionheart.scene;

import java.awt.Canvas;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.WorkerTask;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A play of the custom story from the start of the stage {@code meet-1}, headless, with the route of its playtest, for
 * the tests of the passage to {@code meet-2}: the scene of the game on the renderer of the desktop without a window,
 * its workers run by the test, the files read by the steps and what each step gives to the renderer counted.
 */
final class PassagePlay implements AutoCloseable
{
    /** The story. */
    static final ResourceKey STORY = new ResourceKey("stories/custom/story.json");
    /** The route to the seam. */
    static final ResourceKey ROUTE = getRoute("meet-1");
    /** The size of the widest view, 426 pixels. */
    static final ViewSize WIDE = new ViewSize(426, 240);
    /** The name of the difficulty in the saves. */
    static final String NORMAL = "normal";
    /** The name of the story in the saves. */
    static final String CUSTOM = "custom";
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;

    /** The files read. */
    private final Files files;
    /** The textures given. */
    private final Textures textures;
    /** The workers. */
    private final Workers workers = new Workers();
    /** What the log was told. */
    private final List<String> logged = new ArrayList<>();
    /** The renderer. */
    private final AwtRenderBackend backend;
    /** The saves. */
    private final Saves saves;
    /** The name of the difficulty. */
    private final String difficulty;
    /** The size of the frame. */
    private final ViewSize size;
    /** The frame. */
    private final CommandBuffer commands;
    /** The scene. */
    private final PlayScene scene;
    /** The input of the player. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
    /** The events of the route. */
    private final JsonArray events;
    /** The actions held. */
    private final boolean[] down = new boolean[Actions.LIST.size()];
    /** The actions held in the step before. */
    private boolean[] before = down.clone();
    /** The next event of the route. */
    private int next;
    /** The steps run. */
    private int step;

    /**
     * Enter the stage {@code meet-1} at its start.
     * 
     * @param size The size of the view.
     */
    PassagePlay(ViewSize size)
    {
        this(size, Game.createResources());
    }

    /**
     * Enter the stage {@code meet-1} at its start, with other resources.
     * 
     * @param size The size of the view.
     * @param resources The resources of the game.
     */
    PassagePlay(ViewSize size, Resources resources)
    {
        this(size, resources, NORMAL);
    }

    /**
     * Enter the stage {@code meet-1} at its start, with other resources, in a difficulty.
     * 
     * @param size The size of the view.
     * @param resources The resources of the game.
     * @param difficulty The name of the difficulty.
     */
    PassagePlay(ViewSize size, Resources resources, String difficulty)
    {
        this(size, resources, null, difficulty, "meet-1");
    }

    /**
     * Enter the stage {@code meet-1} at its start, with other resources and workers.
     * 
     * @param size The size of the view.
     * @param resources The resources of the game.
     * @param pool The workers, {@code null} for those run by the test.
     */
    PassagePlay(ViewSize size, Resources resources, WorkerPool pool)
    {
        this(size, resources, pool, NORMAL, "meet-1");
    }

    /**
     * Enter a stage of the custom story at its start and run its steps without the game and its black ones, so that the
     * steps after them are those of its playtest.
     * 
     * @param size The size of the view.
     * @param stage The id of the stage.
     * @return The play.
     */
    static PassagePlay enter(ViewSize size, String stage)
    {
        final PassagePlay play = new PassagePlay(size, Game.createResources(), null, NORMAL, stage);
        while (play.getPlay().isBlack())
        {
            play.scene.step(play.inputs);
        }
        return play;
    }

    /**
     * Get the key of the playtest of a stage.
     * 
     * @param stage The id of the stage.
     * @return The key.
     */
    private static ResourceKey getRoute(String stage)
    {
        return new ResourceKey("playtests/stage-" + stage + ".json");
    }

    /**
     * Enter a stage at its start, with other resources and workers, in a difficulty.
     * 
     * @param size The size of the view.
     * @param resources The resources of the game.
     * @param pool The workers, {@code null} for those run by the test.
     * @param difficulty The name of the difficulty.
     * @param stage The id of the stage.
     */
    private PassagePlay(ViewSize size, Resources resources, WorkerPool pool, String difficulty, String stage)
    {
        super();

        this.size = size;
        files = new Files(resources);
        final Log log = new Log((level, message, error) -> logged.add(message.toString()));
        final HeadlessPlatform platform = new HeadlessPlatform(size.width(), size.height(), Game.display(), log.getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        textures = new Textures(backend.getTextureStore());
        saves = new Saves(new MemoryProvider(), log);
        this.difficulty = difficulty;
        saves.setProgress(CUSTOM, difficulty, new Progress(stage, -1, 4, 4, 3, 2, 0, Stock.SWORD_NEW_GAME, 0L, false));
        saves.write();
        final Resources counted = new Resources(files);
        events = DataFiles.read(resources, getRoute(stage)).asObject().get("input").asArray();
        final PlayServices services = new PlayServices(counted,
                                                       textures,
                                                       Strings.load(resources, Strings.REFERENCE),
                                                       AudioSetup.createSilent(resources),
                                                       null,
                                                       null,
                                                       false,
                                                       saves).withWorkers(new PassageWorkers(pool == null ? workers : pool, log));
        commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
        scene = new PlayScene(commands,
                              size,
                              Actions.createPlayers(1),
                              services,
                              new PlaySetup(null, STORY, new ResourceKey("difficulties/" + difficulty + ".json")));
        scene.enter();
    }

    /**
     * Get the scene.
     * 
     * @return The scene.
     */
    PlayScene getScene()
    {
        return scene;
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    StagePlay getPlay()
    {
        return scene.getPlay();
    }

    /**
     * Get the textures.
     * 
     * @return The textures.
     */
    Textures getTextures()
    {
        return textures;
    }

    /**
     * Get the files read.
     * 
     * @return The files.
     */
    Files getFiles()
    {
        return files;
    }

    /**
     * Get what the log was told.
     * 
     * @return The messages.
     */
    List<String> getLogged()
    {
        return logged;
    }

    /**
     * Get the progress saved.
     * 
     * @return The progress.
     */
    Progress getProgress()
    {
        return saves.loadProgress(CUSTOM, difficulty).orElseThrow();
    }

    /**
     * Get the steps run.
     * 
     * @return The count.
     */
    int getStep()
    {
        return step;
    }

    /**
     * Hold or release an action from the next step on, instead of the route.
     * 
     * @param action The action.
     * @param held {@code true} to hold it.
     */
    void hold(Action action, boolean held)
    {
        next = events.size();
        down[action.id()] = held;
    }

    /**
     * Tell if the second stage is played.
     * 
     * @return {@code true} once the seam is crossed.
     */
    boolean isCrossed()
    {
        return "meet-2".equals(scene.getRun().getStage().id());
    }

    /**
     * Run a step with the actions of the route, the workers done before it.
     */
    void step()
    {
        workers.run();
        stepAlone();
    }

    /**
     * Run a step with the actions of the route, the workers not run.
     */
    void stepAlone()
    {
        while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
        {
            final JsonObject event = events.get(next).asObject();
            final String name = event.get("action").asString();
            final Action action = Actions.LIST.stream().filter(a -> a.name().equals(name)).findFirst().orElseThrow();
            down[action.id()] = event.get("down").asBoolean();
            next++;
        }
        final ActionFrame input = inputs.get(0);
        input.clear();
        for (final Action action : Actions.LIST)
        {
            final int i = action.id();
            input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
        }
        before = down.clone();
        textures.start();
        scene.step(inputs);
        step++;
    }

    /**
     * Run steps until the seam is crossed.
     * 
     * @param most The most steps.
     */
    void cross(int most)
    {
        for (int i = 0; i < most && !isCrossed(); i++)
        {
            step();
        }
    }

    /**
     * Give a frame to the renderer.
     * 
     * @param alpha The part of a step elapsed since the last step.
     */
    void present(double alpha)
    {
        commands.clear();
        scene.getStage().render(commands, alpha);
        backend.present(commands);
    }

    /**
     * Draw a frame.
     * 
     * @param alpha The part of a step elapsed since the last step.
     * @return The picture.
     */
    PixelBuffer draw(double alpha)
    {
        present(alpha);
        return capture();
    }

    /**
     * Draw a frame of the whole scene, the black between two stages included.
     * 
     * @return The picture.
     */
    PixelBuffer drawScene()
    {
        commands.clear();
        scene.render(1.0, 0.0);
        backend.present(commands);
        return capture();
    }

    /**
     * Read the frame presented.
     * 
     * @return The picture.
     */
    private PixelBuffer capture()
    {
        final int[] pixels = new int[size.width() * size.height()];
        backend.capture(FrameSource.LOGICAL, pixels);
        final PixelBuffer picture = new PixelBuffer(size.width(), size.height());
        for (int i = 0; i < pixels.length; i++)
        {
            picture.setPixel(i % size.width(), i / size.width(), pixels[i]);
        }
        return picture;
    }

    @Override
    public void close()
    {
        scene.exit();
    }

    /**
     * Workers run by the test: a task waits until {@link #run()}.
     */
    static final class Workers implements WorkerPool
    {
        /** The tasks that wait. */
        private final Deque<WorkerTask> tasks = new ArrayDeque<>();
        /** {@code true} while a task runs. */
        private boolean running;

        /**
         * Create the workers.
         */
        Workers()
        {
            super();
        }

        /**
         * Run the tasks that wait.
         */
        void run()
        {
            running = true;
            for (WorkerTask task = tasks.poll(); task != null; task = tasks.poll())
            {
                task.execute();
            }
            running = false;
        }

        @Override
        public void submit(WorkerTask task)
        {
            tasks.add(task);
        }

        @Override
        public int getWorkerCount()
        {
            return 1;
        }
    }

    /**
     * The files of the game, those read by a step told apart from those read by a worker.
     */
    final class Files implements ResourceProvider
    {
        /** The files of the game. */
        private final Resources resources;
        /** The files read by the steps since the last {@link #start()}. */
        private final List<String> read = new ArrayList<>();

        /**
         * Create the files.
         * 
         * @param resources The files of the game.
         */
        Files(Resources resources)
        {
            super();

            this.resources = resources;
        }

        /**
         * Forget the files read.
         */
        void start()
        {
            read.clear();
        }

        /**
         * Get the files read by the steps.
         * 
         * @return The paths.
         */
        List<String> getRead()
        {
            return read;
        }

        @Override
        public boolean has(ResourceKey key)
        {
            return resources.exists(key);
        }

        @Override
        public InputStream open(ResourceKey key)
        {
            if (!workers.running)
            {
                read.add(key.path());
            }
            return resources.open(key);
        }

        @Override
        public List<ResourceKey> list(String folder)
        {
            return resources.list(folder);
        }
    }

    /**
     * The textures of the renderer, what each step gives and takes back counted.
     */
    static final class Textures implements TextureStore
    {
        /** The textures of the renderer. */
        private final TextureStore store;
        /** The textures, the index maps and the line palettes given in the step. */
        private int given;
        /** Those released in the step. */
        private int released;
        /** Those not released. */
        private int alive;

        /**
         * Create the textures.
         * 
         * @param store The textures of the renderer.
         */
        Textures(TextureStore store)
        {
            super();

            this.store = store;
        }

        /**
         * Start a step.
         */
        void start()
        {
            given = 0;
            released = 0;
        }

        /**
         * Get what the step gave.
         * 
         * @return The count.
         */
        int getGiven()
        {
            return given;
        }

        /**
         * Get what the step released.
         * 
         * @return The count.
         */
        int getReleased()
        {
            return released;
        }

        /**
         * Get what the renderer holds.
         * 
         * @return The count.
         */
        int getAlive()
        {
            return alive;
        }

        /**
         * Count a texture given.
         * 
         * @param handle Its handle.
         * @return The handle.
         */
        private int give(int handle)
        {
            given++;
            alive++;
            return handle;
        }

        @Override
        public int create(int width, int height, int[] argb)
        {
            return give(store.create(width, height, argb));
        }

        @Override
        public int createIndexMap(int x, int y, int width, int height, int colors, byte[] slots)
        {
            return give(store.createIndexMap(x, y, width, height, colors, slots));
        }

        @Override
        public int createLinePalette(int colors, int lines, int[] rgb)
        {
            return give(store.createLinePalette(colors, lines, rgb));
        }

        @Override
        public void update(int linePalette)
        {
            store.update(linePalette);
        }

        @Override
        public void prepare(int texture)
        {
            store.prepare(texture);
        }

        @Override
        public void release(int texture)
        {
            released++;
            alive--;
            store.release(texture);
        }
    }
}
