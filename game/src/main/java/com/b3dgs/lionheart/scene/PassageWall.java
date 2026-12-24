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

import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The wall at the seam of two stages that meet (docs/remake/passage.md, "Wall"): once the hero is past the seam by the
 * width of the window of the logic ({@link StageCamera#WINDOW}, the widest view, the same play in the base and the
 * wide views; the width of the view in the original mode) he cannot go back over it, nor see behind it. A restart
 * opens it again.
 */
final class PassageWall
{
    /** From the middle of the hero to the left of his body, pixels (collisions.md, "Contacts with the objects"). */
    static final int HALF = 4;

    /** The play. */
    private final StagePlay play;
    /** The seam, pixels from the left of the map. */
    private final int seam;
    /** {@code true} once the hero cannot go back. */
    private boolean closed;

    /**
     * Create the wall of a play that passed to its stage, open.
     * 
     * @param play The play.
     * @param entry The entry of the stage, on the seam, meters from the left of the map.
     * @return The wall.
     */
    static PassageWall create(StagePlay play, double entry)
    {
        return new PassageWall(play, (int) Math.round(Scale.toPixels(entry)));
    }

    /**
     * Create the wall, open.
     * 
     * @param play The play.
     * @param seam The seam, pixels from the left of the map.
     */
    PassageWall(StagePlay play, int seam)
    {
        super();

        this.play = play;
        this.seam = seam;
    }

    /**
     * Open the wall: the hero starts again at the seam.
     */
    void open()
    {
        closed = false;
        play.getCamera(0).setLeftLimit(0);
    }

    /**
     * Tell if the wall is closed.
     * 
     * @return {@code true} once the hero cannot go back.
     */
    boolean isClosed()
    {
        return closed;
    }

    /**
     * Get the seam.
     * 
     * @return The pixels from the left of the map.
     */
    int getSeam()
    {
        return seam;
    }

    /**
     * Get the width past the seam that closes the wall: the window of the logic, or the view of the original mode.
     * 
     * @return The width, pixels.
     */
    private int getWidth()
    {
        final PlayerView view = play.getView(0);
        return view.isOriginal() ? view.getWidth() : StageCamera.WINDOW.width();
    }

    /**
     * Run a step, before the cameras: close the wall behind the hero, then keep him in front of it, without horizontal
     * speed when he runs into it.
     */
    void step()
    {
        final Transformable place = play.getPlace(0);
        if (!closed && place.getX() > Scale.toMeters((double) seam + getWidth()))
        {
            closed = true;
            play.getCamera(0).setLeftLimit(Math.max(0, seam - play.getStage().getMargin()));
        }
        final double limit = Scale.toMeters((double) seam + HALF);
        if (closed && place.getX() < limit)
        {
            place.setPosition(limit, place.getY());
            final Movable movable = play.getSimulation().getMovables().get(play.getHero(0));
            movable.setVelocity(0.0, movable.getVelocityY());
            final Hero hero = play.getHeroes().get(play.getHero(0));
            hero.setSpeed(0.0, hero.getSpeedY());
        }
    }
}
