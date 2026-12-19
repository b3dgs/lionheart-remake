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

import java.util.List;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.editor.PlaytestContext;
import com.b3dgs.lionengine.editor.PlaytestGame;
import com.b3dgs.lionengine.editor.PlaytestProbe;
import com.b3dgs.lionengine.editor.PlaytestRun;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.PlayScene;
import com.b3dgs.lionheart.scene.PlayServices;
import com.b3dgs.lionheart.scene.PlaySetup;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The playtest hook of the game: a script of {@code playtests/} plays the stage file it names (the test level of the
 * hero {@link PlaySetup#TEST}, a stage of a world or a stage made in the editor) alone, in the play scene of the
 * launchers, one step of the game at {@link Scale#RATE} per step of the script, without sound, touch controls or debug
 * view. The run ends when the stage ends by an exit (batch G14), or when the play wants to quit.
 */
final class PlayScenePlaytest implements PlaytestGame
{
    /** The stage file of the test level. */
    static final String LEVEL = PlaySetup.TEST.stage().path();
    /** Start of the refusal of a level that is not a stage file of the game. */
    static final String NOT_A_STAGE = "The game plays only a stage file: ";
    /** Probe of the steps run. */
    static final String STEPS = "steps";
    /** Probe of the simulated time. */
    static final String TIME = "time";
    /** Probe of the place of the hero. */
    static final String X = "x";
    /** Probe of the feet of the hero. */
    static final String FEET = "feet";
    /** Probe of the hit points. */
    static final String HIT_POINTS = "hitPoints";
    /** Probe of the restarts. */
    static final String RESTARTS = "restarts";
    /** Probe of the pose. */
    static final String POSE = "pose";

    /** Unit of the places. */
    private static final String PIXELS = "px";
    /** Unit of the counts. */
    private static final String COUNT = "";
    /** The probes. */
    private static final List<PlaytestProbe> PROBES = List.of(PlaytestProbe.number(STEPS, COUNT, "Update steps run."),
                                                              PlaytestProbe.number(TIME, "s", "Simulated time."),
                                                              PlaytestProbe.number(X,
                                                                                   PIXELS,
                                                                                   "Middle of the body of the hero."),
                                                              PlaytestProbe.number(FEET,
                                                                                   PIXELS,
                                                                                   "Feet of the hero, y upwards."),
                                                              PlaytestProbe.number(HIT_POINTS,
                                                                                   COUNT,
                                                                                   "Hit points of the hero."),
                                                              PlaytestProbe.number(RESTARTS,
                                                                                   COUNT,
                                                                                   "Restarts after a death."),
                                                              PlaytestProbe.text(POSE, "Pose of the hero."));

    /**
     * Create the hook.
     */
    PlayScenePlaytest()
    {
        super();
    }

    @Override
    public int getUpdateRate()
    {
        return Scale.RATE;
    }

    @Override
    public List<PlaytestProbe> getProbes()
    {
        return PROBES;
    }

    @Override
    public PlaytestRun start(PlaytestContext context)
    {
        try
        {
            StageFile.load(context.resources(), context.level());
        }
        catch (final ResourceException | DefinitionException exception)
        {
            throw new IllegalArgumentException(NOT_A_STAGE + context.level(), exception);
        }
        final ViewSize size = new ViewSize(context.platform().getLogicalWidth(),
                                           context.platform().getLogicalHeight());
        final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
        final PlayServices services = new PlayServices(context.resources(),
                                                       context.backend().getTextureStore(),
                                                       Strings.load(context.resources(), Strings.REFERENCE),
                                                       null,
                                                       null,
                                                       null,
                                                       false);
        final List<Player> players = Actions.createPlayers(Game.PLAYERS);
        final PlaySetup setup = new PlaySetup(context.level(), null, null);
        final PlayScene scene = new PlayScene(frame, size, players, services, setup);
        scene.enter();
        return new PlaySceneRun(scene, frame, context.backend());
    }
}
