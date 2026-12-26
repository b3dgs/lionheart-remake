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
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.GuestSession;
import com.b3dgs.lionheart.network.HostSession;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.network.StageOrder;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.SoundService;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A stage played by the host and its mirror played by the guest, over a network in memory, both drawn headless: the
 * host draws the view of the guest too, so that the two pictures can be compared.
 */
final class MirroredStage implements AutoCloseable
{
    /** The size of the views. */
    static final ViewSize SIZE = new ViewSize(426, 240);
    /** The address of the host in the network in memory. */
    private static final NetAddress HOST = NetAddress.parse("100::", UdpTransport.DEFAULT_PORT);
    /** The commands of a frame. */
    private static final int CAPACITY = 16_384;
    /** The steps to join. */
    private static final int JOIN = 500;

    /** The network. */
    private final TestNetwork network;
    /** The renderer. */
    private final AwtRenderBackend backend;
    /** The services. */
    private final PlayServices services;
    /** The host. */
    private final HostSession host;
    /** The guest. */
    private final GuestSession guest;
    /** The stage of the host. */
    private final PlayStage played;
    /** The stage of the guest. */
    private final PlayStage shown;
    /** What the host sends. */
    private final ShownWorld sent;
    /** The writer of the host. */
    private final PlayWriter writer;
    /** The mirror of the guest. */
    private final PlayMirror mirror;
    /** The time of the host. */
    private final SpeedrunClock hostClock = SpeedrunClock.create();
    /** The time of the guest. */
    private final SpeedrunClock guestClock = SpeedrunClock.create();
    /** The buttons of the host and of the guest as the host has them. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST), new ActionFrame(Actions.LIST));
    /** The buttons of the guest. */
    private final ActionFrame buttons = new ActionFrame(Actions.LIST);
    /** What hears the sounds of the guest, {@code null} for nobody. */
    private SoundService ears;

    /**
     * Start a stage on both sides.
     * 
     * @param network The network.
     * @param start The start of the stage.
     * @param kind The kind of game.
     */
    MirroredStage(TestNetwork network, StageStart start, GameKind kind)
    {
        super();

        this.network = network;
        final HeadlessPlatform platform = new HeadlessPlatform(SIZE.width(),
                                                               SIZE.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        platform.setLogicalSize(new LogicalSize(SIZE.width(), SIZE.height()));
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        services = new PlayServices(Game.createResources(),
                                    backend.getTextureStore(),
                                    Strings.load(Game.createResources(), Strings.REFERENCE),
                                    AudioSetup.createSilent(Game.createResources()),
                                    null,
                                    null,
                                    false);
        host = new HostSession(network.access(), kind, 1);
        guest = new GuestSession(network.access(), HOST, 1);
        for (int i = 0; i < JOIN && !host.isGuestHere(); i++)
        {
            tick(null);
        }
        final StageOrder order = new StageOrder(host.getNextEpoch(), kind, 0, 0, 0, -1, false, 0, false);
        sent = host.open(order);
        final ScreenPlan plan = kind == GameKind.COOP ? ScreenPlan.GUEST : ScreenPlan.SHARED;
        played = create(start, plan);
        shown = create(start, plan);
        final List<Track> tracks = MusicTable.load(services.resources()).getTracks();
        writer = new PlayWriter(played.getPlay(), sent, tracks, hostClock);
        for (int i = 0; i < JOIN && !guest.hasOrder(); i++)
        {
            tick(null);
        }
        mirror = new PlayMirror(shown, guest.open(guest.takeOrder()), tracks, guestClock);
        for (int i = 0; i < JOIN && !(guest.isShown() && host.isGuestReady()); i++)
        {
            tick(null);
        }
    }

    /**
     * Load the stage.
     * 
     * @param start The start.
     * @param plan How the views share the screens.
     * @return The stage.
     */
    private PlayStage create(StageStart start, ScreenPlan plan)
    {
        return new PlayStage(services,
                             start,
                             Actions.createPlayers(2),
                             plan.createViews(SIZE, 2, false),
                             SIZE,
                             plan.getOwn());
    }

    /**
     * Run a step of the network.
     * 
     * @param step The step of the host, {@code null} for none.
     */
    private void tick(Runnable step)
    {
        network.step();
        host.update(step);
        guest.update(buttons);
        if (mirror != null && guest.isShown() && mirror.step(ears, false))
        {
            shown.step();
        }
    }

    /**
     * Set what hears the sounds of the guest.
     * 
     * @param sounds The sounds.
     */
    void setEars(SoundService sounds)
    {
        ears = sounds;
    }

    /**
     * Get the pictures of the views of the guest.
     * 
     * @return The pictures.
     */
    List<StagePicture> getPictures()
    {
        return shown.getDrawing().getPictures();
    }

    /**
     * Press the buttons of a player.
     * 
     * @param player The player.
     * @param held The buttons held.
     */
    void press(int player, List<Action> held)
    {
        final ActionFrame input = player == 0 ? inputs.get(0) : buttons;
        for (final Action action : Actions.LIST)
        {
            final boolean before = input.isDown(action);
            final boolean now = held.contains(action);
            input.setDigital(action, now, now && !before, before && !now);
        }
    }

    /**
     * Run steps of the play.
     * 
     * @param steps The steps.
     * @param before What is done to the play of the host before each step.
     */
    void step(int steps, Consumer<StagePlay> before)
    {
        for (int i = 0; i < steps; i++)
        {
            tick(() ->
            {
                host.readGuest(inputs.get(1));
                before.accept(played.getPlay());
                if (played.getPlay().step(inputs))
                {
                    hostClock.step(played.getPlay());
                    played.step();
                }
                writer.write(ShownPlay.RUNS);
            });
        }
    }

    /**
     * Let the guest reach the state of the host, whose play waits.
     * 
     * @param steps The steps.
     */
    void settle(int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            tick(() -> writer.write(ShownPlay.WAITS));
        }
    }

    /**
     * Send false values in place of those of the host, whose play waits, until the guest shows them.
     * 
     * @param steps The steps.
     * @param falsify Writes them over the right ones.
     */
    void falsify(int steps, Consumer<ShownWorld> falsify)
    {
        for (int i = 0; i < steps; i++)
        {
            tick(() ->
            {
                writer.write(ShownPlay.WAITS);
                falsify.accept(sent);
            });
        }
    }

    /**
     * Get the time that the guest shows.
     * 
     * @return The time.
     */
    SpeedrunClock getShownClock()
    {
        return guestClock;
    }

    /**
     * Get the play of the host.
     * 
     * @return The play.
     */
    StagePlay getPlayed()
    {
        return played.getPlay();
    }

    /**
     * Get the play of the guest.
     * 
     * @return The play.
     */
    StagePlay getShown()
    {
        return shown.getPlay();
    }

    /**
     * Get the session of the host.
     * 
     * @return The session.
     */
    HostSession getHost()
    {
        return host;
    }

    /**
     * Get the session of the guest.
     * 
     * @return The session.
     */
    GuestSession getGuest()
    {
        return guest;
    }

    /**
     * Draw the end of the last step.
     * 
     * @param guestSide {@code true} for the guest, {@code false} for the view of the guest drawn by the host.
     * @return The pixels.
     */
    int[] draw(boolean guestSide)
    {
        final CommandBuffer commands = new CommandBuffer(SIZE.width(), SIZE.height(), CAPACITY);
        (guestSide ? shown : played).render(commands, 1.0);
        backend.present(commands);
        final int[] pixels = new int[SIZE.width() * SIZE.height()];
        backend.capture(FrameSource.LOGICAL, pixels);
        return pixels;
    }

    /**
     * Count the pixels that differ between the two pictures, and write both when they do and a folder is given
     * ({@link StageFramesTest#FRAMES}).
     * 
     * @param name The name of the pictures.
     * @return The number of pixels.
     * @throws IOException If a picture cannot be written.
     */
    int compare(String name) throws IOException
    {
        final int[] first = draw(false);
        final int[] second = draw(true);
        int count = 0;
        for (int i = 0; i < first.length; i++)
        {
            count += first[i] == second[i] ? 0 : 1;
        }
        final String folder = System.getProperty(StageFramesTest.FRAMES);
        if (folder != null)
        {
            write(first, Path.of(folder, name + "-host.png"));
            write(second, Path.of(folder, name + "-guest.png"));
        }
        return count;
    }

    /**
     * Write a picture.
     * 
     * @param pixels The pixels.
     * @param file The file.
     * @throws IOException If it cannot be written.
     */
    private static void write(int[] pixels, Path file) throws IOException
    {
        final PixelBuffer buffer = new PixelBuffer(SIZE.width(), SIZE.height());
        buffer.setPixels(Arrays.copyOf(pixels, pixels.length));
        Files.createDirectories(file.getParent());
        try (OutputStream output = Files.newOutputStream(file))
        {
            new PngEncoder().encode(buffer, output);
        }
    }

    @Override
    public void close()
    {
        guest.close();
        host.close();
        played.close();
        shown.close();
    }
}
