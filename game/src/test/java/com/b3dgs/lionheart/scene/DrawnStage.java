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
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A stage played alone and drawn as the play scene does ({@link PlayStage}), with the renderer of the desktop, without
 * a window: no key is pressed, and a frame is captured.
 */
final class DrawnStage implements AutoCloseable
{
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 8192;

    /** The platform. */
    private final HeadlessPlatform platform;
    /** The zoom of the picture, at its own size until {@link #zoom(Action)}. */
    private final PlayZoom zoom;
    /** The renderer. */
    private final AwtRenderBackend backend;
    /** The services of the play. */
    private final PlayServices services;
    /** The stage. */
    private final PlayStage stage;
    /** The actions of each player, none pressed. */
    private final List<ActionFrame> inputs = new ArrayList<>();

    /**
     * Load a stage in its normal levels.
     * 
     * @param id The id of the stage, {@code 1-1} for example.
     * @param size The size of the view and of the frame.
     * @param change The change of the services of the play, which have no saves.
     */
    DrawnStage(String id, ViewSize size, UnaryOperator<PlayServices> change)
    {
        this(new ResourceKey("worlds/world-" + id.charAt(0) + "/levels/" + id + "/stage.json"), size, change);
    }

    /**
     * Load a stage in its normal levels.
     * 
     * @param key The key of its stage file.
     * @param size The size of the view and of the frame.
     * @param change The change of the services of the play, which have no saves.
     */
    DrawnStage(ResourceKey key, ViewSize size, UnaryOperator<PlayServices> change)
    {
        this(key, size, change, 1, 1);
    }

    /**
     * Load a stage in its normal levels for several players.
     * 
     * @param key The key of its stage file.
     * @param size The size of the frame.
     * @param change The change of the services of the play, which have no saves.
     * @param players The players.
     * @param count The views, one that they share or one for each.
     */
    DrawnStage(ResourceKey key, ViewSize size, UnaryOperator<PlayServices> change, int players, int count)
    {
        super();

        for (int player = 0; player < players; player++)
        {
            inputs.add(new ActionFrame(Actions.LIST));
        }
        final List<PlayerView> views = PlayTouch.split(size, count);
        zoom = new PlayZoom(views, size, players == 1);
        final ViewSize largest = count == 1 ? views.get(0).getLargest() : size;
        platform = new HeadlessPlatform(largest.width() * DenseTextures.DENSEST,
                                        largest.height() * DenseTextures.DENSEST,
                                        Game.display(), new Log().getSink());
        platform.setLogicalSize(new LogicalSize(size.width(), size.height()));
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        services = change.apply(new PlayServices(Game.createResources(),
                                                       backend.getTextureStore(),
                                                       Strings.load(Game.createResources(), Strings.REFERENCE),
                                                       AudioSetup.createSilent(Game.createResources()),
                                                       null,
                                                       null,
                                                       false));
        stage = new PlayStage(services,
                              new StageStart(key, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                              Actions.createPlayers(players),
                              views,
                              size);
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    StagePlay getPlay()
    {
        return stage.getPlay();
    }

    /**
     * Get the drawing.
     * 
     * @return The drawing.
     */
    PlayDrawing getDrawing()
    {
        return stage.getDrawing();
    }

    /**
     * Get the actions of the player in the next steps.
     * 
     * @return The actions.
     */
    ActionFrame getInput()
    {
        return inputs.get(0);
    }

    /**
     * Get the actions of a player in the next steps.
     * 
     * @param player The index of the player.
     * @return The actions.
     */
    ActionFrame getInput(int player)
    {
        return inputs.get(player);
    }

    /**
     * Run steps.
     * 
     * @param count The number of steps.
     */
    void step(int count)
    {
        for (int i = 0; i < count; i++)
        {
            if (stage.getPlay().step(inputs))
            {
                stage.step();
            }
        }
    }

    /**
     * Turn the wheel by a notch, or press it, and run the steps of the change of the size, none of the play.
     * 
     * @param action The action: {@link Actions#ZOOM_IN} for one.
     */
    void zoom(Action action)
    {
        final ActionFrame input = new ActionFrame(Actions.LIST);
        input.setDigital(action, true, true, false);
        zoom.step(getPlay(), input);
        input.clear();
        ViewSize last = null;
        while (!zoom.getSize().equals(last))
        {
            last = zoom.getSize();
            zoom.step(getPlay(), input);
        }
        zoom.fit(getPlay());
        resize();
    }

    /**
     * Give the platform and the colours of the lines the size of the frame.
     */
    private void resize()
    {
        platform.setLogicalSize(new LogicalSize(getFrame().width(), getFrame().height()));
        services.setDensity(zoom.getDensity());
    }

    /**
     * Stretch the frame over a window, with as many pixels for one of the picture as it has room for.
     * 
     * @param width The width of the window, pixels.
     * @param height The height of the window, pixels.
     */
    void present(int width, int height)
    {
        zoom.present(ScalingPolicy.STRETCH, width, height, DenseTextures.DENSEST);
        resize();
    }

    /**
     * Get the size of the frame, the view by the pixels for one of the picture.
     * 
     * @return The size, pixels.
     */
    ViewSize getFrame()
    {
        return zoom.getFrame();
    }

    /**
     * Get the size of the view.
     * 
     * @return The size, pixels.
     */
    ViewSize getSize()
    {
        return zoom.getSize();
    }

    /**
     * Draw a frame.
     * 
     * @param alpha The part of a step elapsed since the last step.
     * @return The pixels of the frame, ARGB.
     */
    int[] draw(double alpha)
    {
        final CommandBuffer commands = new CommandBuffer(getFrame().width(), getFrame().height(), CAPACITY);
        stage.render(commands, alpha);
        return capture(commands);
    }

    /**
     * Draw a frame without reading it back: what the game does.
     * 
     * @param commands The buffer of the frame, of its size.
     * @param alpha The part of a step elapsed since the last step.
     */
    void present(CommandBuffer commands, double alpha)
    {
        commands.clear();
        stage.render(commands, alpha);
        backend.present(commands);
    }

    /**
     * Draw the stage without its hints.
     * 
     * @param alpha The part of a step elapsed.
     * @return The pixels.
     */
    int[] drawWithoutHints(double alpha)
    {
        final CommandBuffer commands = new CommandBuffer(getFrame().width(), getFrame().height(), CAPACITY);
        stage.getDrawing().render(commands, alpha);
        return capture(commands);
    }

    /**
     * Draw commands and capture the frame.
     * 
     * @param commands The commands.
     * @return The pixels.
     */
    private int[] capture(CommandBuffer commands)
    {
        backend.present(commands);
        final int[] pixels = new int[getFrame().width() * getFrame().height()];
        backend.capture(FrameSource.LOGICAL, pixels);
        return pixels;
    }

    /**
     * Write a frame as a PNG file if the property {@value StageFramesTest#FRAMES} names a folder.
     * 
     * @param pixels The pixels.
     * @param name The name of the file.
     * @throws IOException If it cannot be written.
     */
    void write(int[] pixels, String name) throws IOException
    {
        final String folder = System.getProperty(StageFramesTest.FRAMES);
        if (folder != null)
        {
            final PixelBuffer buffer = new PixelBuffer(getFrame().width(), getFrame().height());
            buffer.setPixels(pixels);
            Files.createDirectories(Path.of(folder));
            try (OutputStream output = Files.newOutputStream(Path.of(folder, name)))
            {
                new PngEncoder().encode(buffer, output);
            }
        }
    }

    @Override
    public void close()
    {
        stage.close();
    }
}
