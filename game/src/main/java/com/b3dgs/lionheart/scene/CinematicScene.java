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

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.cinematic.CinematicDrawing;
import com.b3dgs.lionheart.cinematic.CinematicFile;
import com.b3dgs.lionheart.cinematic.CinematicPlayer;
import com.b3dgs.lionheart.cinematic.PictureTable;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A cinematic shown as a scene: its player stepped at each update, its music started on its step and stopped at the
 * end, the scene after it shown when it ends or when a press skips it (requirement S3, specs/cinematics.md 12).
 * 
 * <p>
 * The button of the original is tested as held, as it was: a button held when a scene that tests it starts ends it
 * at once. The jump and the attack are the button; a press of the pause, of the back or of the pointer skips too.
 * </p>
 */
public final class CinematicScene implements Scene
{
    /** The folder of the intro. */
    private static final String INTRO = "cinematics/intro/";

    /** The services, those of the menu at the time. */
    private final Supplier<PlayServices> services;
    /** The frame. */
    private final CommandBuffer frame;
    /** The logical size of the frame. */
    private final ViewSize size;
    /** The input of the first player. */
    private final InputState input;
    /** Switches to a scene. */
    private final Consumer<Scene> switcher;
    /** Creates the scene after the cinematic. */
    private final Supplier<Scene> next;
    /** The timeline. */
    private final ResourceKey timeline;
    /** The folder of the pictures. */
    private final String folder;
    /** The music. */
    private final Track track;
    /** The player, created at the entry. */
    private CinematicPlayer player;
    /** The drawing, created at the entry. */
    private CinematicDrawing drawing;
    /** The music playing, {@code null} for none. */
    private Sounds sounds;
    /** {@code true} once the next scene is asked. */
    private boolean left;

    /**
     * Create the scene.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @param next Creates the scene after the cinematic.
     */
    public CinematicScene(Supplier<PlayServices> services,
                          CommandBuffer frame,
                          ViewSize size,
                          InputState input,
                          Consumer<Scene> switcher,
                          Supplier<Scene> next)
    {
        super();

        this.services = services;
        this.frame = frame;
        this.size = size;
        this.input = input;
        this.switcher = switcher;
        this.next = next;
        timeline = CinematicFile.INTRO;
        folder = INTRO;
        track = Tracks.introSong();
    }

    /**
     * Create the factory of the intro for {@link MenuScenes#setIntro(Function)}.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @return The factory, given the scene after the intro.
     */
    public static Function<Supplier<Scene>, Scene> intro(Supplier<PlayServices> services,
                                                         CommandBuffer frame,
                                                         ViewSize size,
                                                         InputState input,
                                                         Consumer<Scene> switcher)
    {
        return next -> new CinematicScene(services, frame, size, input, switcher, next);
    }

    /**
     * Tell if the button of the original or a skip is pressed.
     * 
     * @return {@code true} if pressed.
     */
    private boolean isPressed()
    {
        final boolean button = input.isDown(Actions.JUMP) || input.isDown(Actions.ATTACK);
        final boolean other = input.wasPressed(Actions.PAUSE) || input.wasPressed(Actions.BACK);
        return button || other || input.getPressedCode() == PointerButton.LEFT;
    }

    /**
     * Get the player.
     * 
     * @return The player, {@code null} before the entry.
     */
    public CinematicPlayer getPlayer()
    {
        return player;
    }

    @Override
    public void enter()
    {
        final PlayServices current = services.get();
        final PictureTable pictures = PictureTable.load(current.resources(), folder);
        player = new CinematicPlayer(CinematicFile.load(current.resources(), timeline), pictures, System.nanoTime());
        drawing = new CinematicDrawing(current.resources(), current.textures(), pictures, size.height());
    }

    @Override
    public void update(double stepSeconds)
    {
        input.advance();
        player.step(isPressed());
        if (player.getStep() == player.getMusicStep() && services.get().audio() != null)
        {
            sounds = services.get().audio().createSounds();
            if (sounds != null)
            {
                sounds.play(track);
            }
        }
        if (player.isFinished() && !left)
        {
            left = true;
            switcher.accept(next.get());
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        drawing.render(frame, player.getShot(), services.get().strings(), size.width());
    }

    @Override
    public void exit()
    {
        if (sounds != null)
        {
            sounds.close();
            sounds = null;
        }
    }

    @Override
    public void dispose()
    {
        if (drawing != null)
        {
            drawing.close();
            drawing = null;
        }
    }
}
