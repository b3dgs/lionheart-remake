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

import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.GuestSession;
import com.b3dgs.lionheart.network.HostSession;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;

/**
 * Creates the scenes of a network game, the one of the host and the one of the guest, and what follows them: the
 * launcher menu, after the ending or the game over of the story.
 */
final class NetworkScenes
{
    /** The scenes of the menu. */
    private final MenuScenes menus;
    /** The frame. */
    private final CommandBuffer frame;
    /** The player of this machine. */
    private final Player player;
    /** Told why the game of a guest ended, for the launcher menu. */
    private final Consumer<SessionEnd> ended;

    /**
     * Create the scenes.
     * 
     * @param menus The scenes of the menu.
     * @param frame The frame.
     * @param player The player of this machine.
     * @param ended Told why the game of a guest ended, when the launcher menu has to say it.
     */
    NetworkScenes(MenuScenes menus, CommandBuffer frame, Player player, Consumer<SessionEnd> ended)
    {
        super();

        this.menus = menus;
        this.frame = frame;
        this.player = player;
        this.ended = ended;
    }

    /**
     * Create the scene of the host.
     * 
     * @param session The session, the guest in it.
     * @param game What is played.
     * @param fresh {@code true} to start the story over, {@code false} to resume its save.
     * @return The scene.
     */
    PlayScene host(HostSession session, NetworkGame game, boolean fresh)
    {
        final PlayServices services = menus.prepare();
        final boolean duel = game.kind() == GameKind.VERSUS;
        final StageStart start = duel ? getDuel(services, game) : null;
        final PlaySetup setup = duel ? new PlaySetup(start.stage(), null, null)
                                     : new PlaySetup(null, game.story(), game.difficulty());
        final PlayScene play = new PlayScene(frame,
                                             menus.getSize(),
                                             List.of(player, player),
                                             services,
                                             setup,
                                             false,
                                             duel ? ScreenPlan.SHARED : ScreenPlan.HOST);
        if (duel)
        {
            play.against(Versus.of(services, game)).alone(start, menus::toLauncher);
        }
        else if (fresh)
        {
            StorySaves.reset(services, setup, NetworkGame.PLAYERS);
        }
        return play.host(new HostLink(session, services, game));
    }

    /**
     * Get the start of a duel.
     * 
     * @param services The services of the launcher.
     * @param game What is played.
     * @return The start.
     */
    private static StageStart getDuel(PlayServices services, NetworkGame game)
    {
        final DifficultyFile difficulty = DifficultyFile.load(services.resources(), game.difficulty());
        return new StageStart(StoryFile.load(services.resources(), game.story()).stages().get(0).stage(),
                              difficulty.levels(),
                              difficulty.strength(),
                              LevelProgress.NO_ORDER,
                              false,
                              game.story());
    }

    /**
     * Create the scene of the guest.
     * 
     * @param session The session, joined.
     * @return The scene.
     */
    GuestScene join(GuestSession session)
    {
        return new GuestScene(frame, menus.getSize(), player, menus.prepare(), session, this::end);
    }

    /**
     * Follow the game of a guest.
     * 
     * @param end Why it ended, {@code null} for a quit of this player.
     * @param game What was played, {@code null} if nothing was.
     */
    private void end(SessionEnd end, NetworkGame game)
    {
        final boolean story = game != null && game.kind() == GameKind.COOP;
        if (end != null && !end.isTold())
        {
            ended.accept(end);
        }
        if (story && end == SessionEnd.GAME_OVER)
        {
            menus.returnToLauncher();
            menus.gameOver();
        }
        else if (story && isEnding(end, game))
        {
            menus.returnToLauncher();
            menus.end(end == SessionEnd.FINISHED_AMULET);
        }
        else
        {
            menus.toLauncher();
        }
    }

    /**
     * Tell if the story was finished and has an ending.
     * 
     * @param end Why the game ended, {@code null} for a quit.
     * @param game What was played.
     * @return {@code true} if so.
     */
    private boolean isEnding(SessionEnd end, NetworkGame game)
    {
        final boolean finished = end == SessionEnd.FINISHED || end == SessionEnd.FINISHED_AMULET;
        return finished && StoryFile.load(menus.getServices().resources(), game.story()).ending();
    }
}
