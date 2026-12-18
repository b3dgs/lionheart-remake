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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.debug.DebugView;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchControls;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The scene of the play of one stage, the one the launchers start on: the {@link StagePlay} of the test level,
 * stepped with the actions of the devices of each player and the touch controls of the first one, drawn by
 * {@link PlayDrawing}, with its sounds and, in a development build, the debug view. Each player has his view, side by
 * side.
 */
public final class PlayScene implements Scene
{
    /** The frame, cleared by the loop before each rendering. */
    private final CommandBuffer frame;
    /** The size of the frame. */
    private final ViewSize size;
    /** The players. */
    private final List<Player> players;
    /** The services of the launcher. */
    private final PlayServices services;
    /** The stage played. */
    private final PlaySetup setup;
    /** The actions of each player in a step. */
    private final List<ActionFrame> inputs = new ArrayList<>();
    /** The views of the players. */
    private final List<PlayerView> views;
    /** The images of the scene, {@code null} until entered. */
    private ImageCache cache;
    /** The play, {@code null} until entered. */
    private StagePlay play;
    /** The drawing, {@code null} until entered. */
    private PlayDrawing drawing;
    /** The sounds, {@code null} for none. */
    private Sounds sounds;
    /** The touch controls of the first player, {@code null} for none. */
    private PlayTouch touch;
    /** The debug view, {@code null} for none. */
    private DebugView debug;

    /**
     * Create the scene; the stage is read when it is entered.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @param services The services of the launcher.
     * @param setup The stage played.
     * @throws IllegalArgumentException If there is no player.
     */
    public PlayScene(CommandBuffer frame, ViewSize size, List<Player> players, PlayServices services, PlaySetup setup)
    {
        super();

        if (players.isEmpty())
        {
            throw new IllegalArgumentException("A play needs a player");
        }
        this.frame = frame;
        this.size = size;
        this.players = List.copyOf(players);
        this.services = services;
        this.setup = setup;
        views = PlayTouch.split(size, players.size());
        for (int player = 0; player < players.size(); player++)
        {
            inputs.add(new ActionFrame(Actions.LIST));
        }
    }

    /**
     * Get the play.
     * 
     * @return The play, {@code null} until the scene is entered.
     */
    public StagePlay getPlay()
    {
        return play;
    }

    /**
     * Get the touch controls of the first player.
     * 
     * @return The controls, {@code null} for none.
     */
    public TouchControls getTouch()
    {
        return touch == null ? null : touch.getControls();
    }

    /**
     * Run one step with recorded actions: a playtest, a replay.
     * 
     * @param actions The actions of the step of each player, by index.
     */
    public void step(List<ActionFrame> actions)
    {
        if (play.step(actions))
        {
            drawing.step();
        }
        if (play.isQuitWanted() && services.quit() != null)
        {
            services.quit().run();
        }
    }

    @Override
    public void enter()
    {
        cache = new ImageCache(services.resources(), services.textures());
        final SheetGroup group = new SheetGroup(cache);
        play = new StagePlay(services.resources(), group, setup, players, views, services.strings());
        drawing = new PlayDrawing(play, services.resources(), cache, group, services.textures(), size.height());
        sounds = services.audio() == null ? null : services.audio().createSounds();
        play.setSounds(sounds);
        if (services.touch() != null)
        {
            touch = new PlayTouch(services.touch(), size, services.textures());
        }
        if (services.development())
        {
            debug = new DebugView(services.resources(), group);
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        for (int player = 0; player < players.size(); player++)
        {
            final InputState state = players.get(player).getState();
            final ActionFrame input = inputs.get(player);
            state.advance();
            input.clear();
            state.capture(input);
            if (player == 0 && touch != null)
            {
                touch.apply(state, input);
            }
        }
        step(inputs);
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        drawing.render(frame, alpha);
        if (touch != null)
        {
            touch.render(frame);
        }
        if (debug != null)
        {
            debug.render(frame, play.getSimulation(), play.getHeroes(), play.getFights(), play.getActors(), views);
        }
    }

    @Override
    public void exit()
    {
        if (sounds != null)
        {
            sounds.stop();
        }
    }

    @Override
    public void dispose()
    {
        if (sounds != null)
        {
            sounds.close();
            sounds = null;
        }
        if (touch != null)
        {
            touch.close();
            touch = null;
        }
        if (drawing != null)
        {
            drawing.close();
            drawing = null;
        }
        if (play != null)
        {
            play.close();
        }
    }
}
