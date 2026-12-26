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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.editor.PlaytestContext;
import com.b3dgs.lionengine.editor.PlaytestGame;
import com.b3dgs.lionengine.editor.PlaytestProbe;
import com.b3dgs.lionengine.editor.PlaytestRun;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.PoseNames;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.PlayScene;
import com.b3dgs.lionheart.scene.PlayServices;
import com.b3dgs.lionheart.scene.PlaySetup;
import com.b3dgs.lionheart.scene.StageStart;
import com.b3dgs.lionheart.sound.AudioSetup;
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

    /** Probe of the pickups taken, crystals and the rest. */
    static final String PICKUPS = "pickups";
    /** Probe of the hero standing on a walkable actor. */
    static final String CARRIED = "carried";
    /** Start of the probes of the effects: {@code sfx} then the number of the effect in the audio table. */
    static final String SFX = "sfx";
    /** Start of the probes of the poses: {@code became} then the name in camel case, an event on each change to it. */
    static final String POSE_OF = "became";
    /** The last effect number of the audio table of the game. */
    static final int LAST_EFFECT = 72;

    /** Unit of the places. */
    private static final String PIXELS = "px";
    /** Unit of the counts. */
    private static final String COUNT = "";
    /** The probes. */
    static final List<PlaytestProbe> PROBES = createProbes();

    /**
     * Get the name of the event probe of a pose.
     * 
     * @param pose The name of the pose, such as {@code stroke-forward}.
     * @return The name of the probe, such as {@code becameStrokeForward}.
     */
    static String poseProbe(String pose)
    {
        final StringBuilder name = new StringBuilder(POSE_OF);
        for (final String word : pose.split("-"))
        {
            if (!word.isEmpty())
            {
                name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return name.toString();
    }

    /**
     * Create the probes: the values of the hero, then an event per effect and per pose of the hero.
     * 
     * @return The probes.
     */
    private static List<PlaytestProbe> createProbes()
    {
        final List<PlaytestProbe> probes = new ArrayList<>();
        probes.add(PlaytestProbe.number(STEPS, COUNT, "Update steps run."));
        probes.add(PlaytestProbe.number(TIME, "s", "Simulated time."));
        probes.add(PlaytestProbe.number(X, PIXELS, "Middle of the body of the hero."));
        probes.add(PlaytestProbe.number(FEET, PIXELS, "Feet of the hero, y upwards."));
        probes.add(PlaytestProbe.number(HIT_POINTS, COUNT, "Hit points of the hero."));
        probes.add(PlaytestProbe.number(RESTARTS, COUNT, "Restarts after a death."));
        probes.add(PlaytestProbe.text(POSE, "Pose of the hero."));
        probes.add(PlaytestProbe.number(PICKUPS, COUNT, "Crystals and pickups taken."));
        probes.add(PlaytestProbe.bool(CARRIED, "The hero stands on a walkable actor."));
        for (int effect = 0; effect <= LAST_EFFECT; effect++)
        {
            probes.add(PlaytestProbe.event(SFX + effect, "Sound effect " + effect + " asked in the step."));
        }
        final JsonObject animations = DataFiles.read(Game.createResources(), PoseNames.SHEET)
                                               .asObject()
                                               .get("animations")
                                               .asObject();
        for (int i = 0; i < animations.size(); i++)
        {
            probes.add(PlaytestProbe.event(poseProbe(animations.getKey(i)),
                                           "The hero changes to the pose " + animations.getKey(i) + "."));
        }
        return List.copyOf(probes);
    }

    /**
     * Create the hook.
     */
    PlayScenePlaytest()
    {
        super();
    }

    /**
     * Enter a scene, left at once when its entry fails: what it holds is released, no run being there to close it.
     * 
     * @param scene The scene.
     */
    static void enter(Scene scene)
    {
        boolean entered = false;
        try
        {
            scene.enter();
            entered = true;
        }
        finally
        {
            if (!entered)
            {
                scene.exit();
            }
        }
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
            StageFile.load(context.resources(), StageStart.ofLevel(context.resources(), context.level()).stage());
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
                                                       AudioSetup.createSilent(context.resources()),
                                                       null,
                                                       null,
                                                       false);
        final List<Player> players = Actions.createPlayers(Game.PLAYERS);
        final PlaySetup setup = new PlaySetup(context.level(), null, null);
        final PlayScene scene = new PlayScene(frame, size, players, services, setup);
        enter(scene);
        return new PlaySceneRun(scene, frame, context.backend());
    }
}
