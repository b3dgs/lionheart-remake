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

import com.b3dgs.lionengine.editor.PlaytestProbe;
import com.b3dgs.lionengine.editor.PlaytestRun;
import com.b3dgs.lionengine.editor.PlaytestValues;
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
    public void read(PlaytestValues values)
    {
        final StagePlay play = scene.getPlay();
        final long steps = play.getSimulation().getStepCount();
        final Transformable place = play.getPlace(0);
        values.number(PlayScenePlaytest.STEPS, (double) steps);
        values.number(PlayScenePlaytest.TIME, Scale.toSeconds(steps));
        values.number(PlayScenePlaytest.X, Scale.toPixels(place.getX()));
        values.number(PlayScenePlaytest.FEET, Scale.toPixels(place.getY() - place.getHeight() / 2.0));
        values.number(PlayScenePlaytest.HIT_POINTS, play.getSimulation().getStock(0).getHitPoints());
        values.number(PlayScenePlaytest.RESTARTS, play.getRestarts(0));
        values.number(PlayScenePlaytest.PICKUPS, play.getLog().getPickups());
        values.flag(PlayScenePlaytest.CARRIED, play.isCarried(0));
        values.text(PlayScenePlaytest.POSE, play.getHeroes().getPose(play.getHeroes().get(play.getHero(0))));
        for (final PlaytestProbe probe : PlayScenePlaytest.PROBES)
        {
            // An event not written did not happen, from the first state on.
            if (probe.event() && hasHappened(play, probe.name()))
            {
                values.flag(probe.name(), true);
            }
        }
    }

    /**
     * Tell if the event of a probe happened in the last step: an effect asked, or a change to a pose.
     * 
     * @param play The play.
     * @param probe The name of the probe.
     * @return {@code true} if it happened.
     */
    private boolean hasHappened(StagePlay play, String probe)
    {
        if (probe.startsWith(PlayScenePlaytest.SFX))
        {
            return play.getLog().isHeard(Integer.parseInt(probe.substring(PlayScenePlaytest.SFX.length())));
        }
        return poseChanged && probe.equals(PlayScenePlaytest.poseProbe(pose));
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
    }
}
