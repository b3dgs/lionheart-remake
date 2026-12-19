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

import com.b3dgs.lionengine.editor.PlaytestRun;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.PlayScene;
import com.b3dgs.lionheart.scene.StagePlay;

/**
 * A run of {@link PlayScenePlaytest}: the play scene stepped with the input of the script.
 */
final class PlaySceneRun implements PlaytestRun
{
    /** The scene. */
    private final PlayScene scene;
    /** The frame of the scene. */
    private final CommandBuffer frame;
    /** The renderer of the playtest. */
    private final RenderBackend backend;
    /** The input of a step, one player. */
    private final ActionFrame[] input = new ActionFrame[1];
    /** The loads of the scene at the start: one more once the stage ends by an exit. */
    private final int loads;
    /** The pose of the hero in the last step. */
    private String pose = "";
    /** {@code true} if the pose changed in the last step. */
    private boolean poseChanged;

    /**
     * Create the run.
     * 
     * @param scene The scene, entered.
     * @param frame The frame of the scene.
     * @param backend The renderer of the playtest.
     */
    PlaySceneRun(PlayScene scene, CommandBuffer frame, RenderBackend backend)
    {
        super();

        this.scene = scene;
        this.frame = frame;
        this.backend = backend;
        loads = scene.getLoads();
    }

    @Override
    public void step(ActionFrame frame)
    {
        input[0] = frame;
        scene.step(List.of(input));
        final StagePlay play = scene.getPlay();
        final String now = play.getHeroes().getPose(play.getHeroes().get(play.getHero(0)));
        poseChanged = !now.equals(pose);
        pose = now;
    }

    @Override
    public Object getValue(String probe)
    {
        final StagePlay play = scene.getPlay();
        final Object value;
        if (probe.startsWith(PlayScenePlaytest.SFX))
        {
            value = Boolean.valueOf(play.isHeard(Integer.parseInt(probe.substring(PlayScenePlaytest.SFX.length()))));
        }
        else if (probe.startsWith(PlayScenePlaytest.POSE_OF))
        {
            value = Boolean.valueOf(poseChanged && probe.equals(PlayScenePlaytest.poseProbe(pose)));
        }
        else
        {
            value = getHeroValue(play, probe);
        }
        return value;
    }

    /**
     * Get the value of a probe of the hero or of the play.
     * 
     * @param play The play.
     * @param probe The name of the probe.
     * @return The value.
     */
    private static Object getHeroValue(StagePlay play, String probe)
    {
        final Transformable place = play.getPlace(0);
        return switch (probe)
        {
            case PlayScenePlaytest.STEPS -> Long.valueOf(play.getSimulation().getStepCount());
            case PlayScenePlaytest.TIME -> Double.valueOf(Scale.toSeconds(play.getSimulation().getStepCount()));
            case PlayScenePlaytest.X -> Double.valueOf(Scale.toPixels(place.getX()));
            case PlayScenePlaytest.FEET -> Double.valueOf(Scale.toPixels(place.getY() - place.getHeight() / 2.0));
            case PlayScenePlaytest.HIT_POINTS -> Integer.valueOf(play.getSimulation().getStock(0).getHitPoints());
            case PlayScenePlaytest.RESTARTS -> Integer.valueOf(play.getRestarts(0));
            case PlayScenePlaytest.PICKUPS -> Integer.valueOf(play.getPickups());
            case PlayScenePlaytest.CARRIED -> Boolean.valueOf(play.isCarried(0));
            default -> play.getHeroes().getPose(play.getHeroes().get(play.getHero(0)));
        };
    }

    @Override
    public boolean isEnded()
    {
        // A stage alone loads again at its end: the exit was taken in the last step.
        return scene.getLoads() > loads || scene.getPlay().isQuitWanted();
    }

    @Override
    public void draw()
    {
        frame.clear();
        // The state at the end of the step: the whole of the last step drawn.
        scene.render(1.0, Scale.STEP_SECONDS);
        backend.present(frame);
    }

    @Override
    public void close()
    {
        scene.exit();
        scene.dispose();
    }
}
