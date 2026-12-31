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

import com.b3dgs.lionengine.composition.level.LevelOffset;
import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StageProgress;

/**
 * The rules of the stage played in a {@link StagePlay}, at {@link com.b3dgs.lionheart.core.Slots#STAGE}: its
 * checkpoints and its exits ({@link StageProgress}), then the wall at the seam the hero passed, if any. They pass the
 * play to a stage that meets the one played ({@link #change(PassageStage, LevelMaps)}, docs/remake/passage.md).
 */
final class PassageRules implements GameSystem
{
    /** The play. */
    private final StagePlay play;
    /** The cameras of the play. */
    private final PlayCameras cameras;
    /** The checkpoints and the exits of the stage played. */
    private StageProgress progress;
    /** The wall at the seam, {@code null} for a play that passed to no other stage. */
    private PassageWall wall;

    /**
     * Create the rules of the stage loaded, once the play has its heroes, its actors and its fight.
     * 
     * @param play The play.
     * @param cameras The cameras of the play.
     * @param amulet {@code true} if the heroes start with the amulet.
     */
    PassageRules(StagePlay play, PlayCameras cameras, boolean amulet)
    {
        super();

        this.play = play;
        this.cameras = cameras;
        progress = createProgress(play, amulet);
    }

    /**
     * Create the checkpoints and the exits of the stage played.
     * 
     * @param play The play.
     * @param amulet {@code true} if the heroes own the amulet.
     * @return The checkpoints and the exits.
     */
    private static StageProgress createProgress(StagePlay play, boolean amulet)
    {
        return new StageProgress(play.getSimulation(),
                                 play.getHeroes(),
                                 play.getFights().getHeroBody(),
                                 play.getStage().getLevel(),
                                 amulet).withKinds(play.getActors().getSet()).withArrivals(play.getArrivals());
    }

    /**
     * Get the checkpoints and the exits of the stage played.
     * 
     * @return The checkpoints and the exits.
     */
    StageProgress getProgress()
    {
        return progress;
    }

    /**
     * Get the wall at the seam.
     * 
     * @return The wall, {@code null} for a play that passed to no other stage.
     */
    PassageWall getWall()
    {
        return wall;
    }

    /**
     * Tell if the stage can be left by a passage: no ride, no flight, no hint, no other theme in a part of it, none of
     * the rules of a boss part.
     * 
     * @return {@code true} if it can.
     */
    boolean isPlain()
    {
        final StageFile file = play.getStage().getFile();
        final boolean mounted = file.rules().ride() || play.isFlight();
        return !mounted && !play.getBossSwitch().isActive() && file.hints().isEmpty() && file.change() == null;
    }

    /**
     * Go on in the next stage, in the same play, between two steps (docs/remake/passage.md, "Change"): the entry named
     * by the exit taken falls on that exit, and the hero, his speed, his pose, his stock, his fight, the camera, the
     * randomness and the count of the steps are kept. The actors, the water, the rules, the checkpoints and the music
     * are those of the next stage.
     * 
     * @param next The next stage.
     * @param maps The maps of its level, owned by the play from now on.
     * @return The maps of the stage left, owned by the caller.
     */
    List<LevelMaps> change(PassageStage next, LevelMaps maps)
    {
        final StageLevel stage = play.getStage();
        final LevelOffset seam = next.getSeam(progress.getExit());
        final double entry = progress.getExit().area().x() - seam.x();
        final int height = stage.getHeightPixels();
        final List<LevelMaps> left = stage.change(next, maps);
        StageActors.change(play.getActors(), next.getSet(), stage);
        play.getFights().showHeroes();
        play.getHeroes().setWaterLine(stage.getWaterLine());
        play.getHeroes().setMapWidth(Scale.toMeters(stage.getWidthPixels()));
        progress = createProgress(play, play.getStock(0).hasAmulet());
        move(-seam.x(), -seam.y(), height);
        wall = PassageWall.create(play, entry);
        play.getSimulation().getWorld().flush();
        play.getMusic().change(PlaySetup.getMusic(stage.getFile()));
        return left;
    }

    /**
     * Move the hero and the camera to the same place in the next map, with their places at the start of the step.
     * 
     * @param x The meters to the right.
     * @param y The meters upwards.
     * @param oldHeight The height of the map left, pixels.
     */
    private void move(double x, double y, int oldHeight)
    {
        final Transformable place = play.getPlace(0);
        final double previousX = place.getPreviousX() + x;
        final double previousY = place.getPreviousY() + y;
        place.setPosition(place.getX() + x, place.getY() + y);
        place.setPreviousPosition(previousX, previousY);
        final int columns = (int) Math.round(Scale.toPixels(-x));
        final int lines = oldHeight - play.getStage().getHeightPixels() + (int) Math.round(Scale.toPixels(y));
        cameras.move(0, columns, lines, x, y);
    }

    /**
     * Restart the hero: the wall is open again.
     */
    void restart()
    {
        if (wall != null)
        {
            wall.open();
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        progress.update(stepSeconds);
        if (wall != null)
        {
            wall.step();
        }
    }
}
