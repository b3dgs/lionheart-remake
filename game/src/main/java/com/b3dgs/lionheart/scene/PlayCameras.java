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

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.scroller.Flight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.HeroSteed;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The cameras of the original of the players of a play ({@link StageCamera}), one per player: their start at the hero,
 * the forced scrolling of the ride and of the flight, and their step after the stage rules, at
 * {@link StagePlay#CAMERA_SLOT}, which places the view of each player. It reads the play it belongs to.
 */
final class PlayCameras implements GameSystem
{
    /** Pixels of a 16.16 position. */
    private static final int FRACTION = 16;

    /** The camera of each player. */
    private final List<StageCamera> cameras = new ArrayList<>();
    /** The play. */
    private final StagePlay play;
    /** {@code true} if the hero rides in the stage (hero.md, "Ride, world 5"). */
    private final boolean ride;

    /**
     * Create the cameras of a play, none until {@link #add(int)}.
     * 
     * @param play The play.
     * @param ride {@code true} if the hero rides in the stage.
     */
    PlayCameras(StagePlay play, boolean ride)
    {
        super();

        this.play = play;
        this.ride = ride;
    }

    /**
     * Get the cameras, filled by {@link #add(int)}: the switch to the boss part reads them.
     * 
     * @return The camera of each player.
     */
    List<StageCamera> getList()
    {
        return cameras;
    }

    /**
     * Create the camera of the next player: centred for the ride, with the flight of the stage and its forced
     * scrolling.
     * 
     * @param player The index of the player, the count of cameras so far.
     */
    void add(int player)
    {
        final StageLevel stage = play.getStage();
        final StageCamera camera = new StageCamera(stage.getWidthPixels(), stage.getHeightPixels());
        cameras.add(camera);
        if (ride)
        {
            camera.setHeroCenter(StageCamera.RIDE_CENTER);
        }
        camera.setFlight(play.isFlight());
        startRide(player);
    }

    /**
     * Get the camera of a player.
     * 
     * @param player The index of the player.
     * @return The camera.
     */
    StageCamera get(int player)
    {
        return cameras.get(player);
    }

    /**
     * Force the scrolling of the camera of a player at the speed of the ride at each start and restart of the ride
     * before its boss part, and always in a stage of the flight (game-loop.md, "Start and restart", points 2 and 3),
     * else stop it; the speed of the boss part is kept for the hero who sits on the mount again.
     * 
     * @param player The index of the player.
     */
    void startRide(int player)
    {
        final StageCamera camera = cameras.get(player);
        final BossSwitch boss = play.getBossSwitch();
        if (play.isFlight())
        {
            camera.setForced(true, boss.getForce(StageCamera.FLIGHT_SPEED));
            return;
        }
        camera.setForced(ride && !boss.isSwitched(), boss.getForce(StageCamera.RIDE_SPEED));
    }

    /**
     * Go on in the map of the next stage, which meets the one left: the views show the same place
     * (docs/remake/passage.md, "Change").
     * 
     * @param player The index of the player.
     * @param columns The columns from the left of the map left to the left of the one played now.
     * @param lines The lines from the top of the map left to the top of the one played now, downwards.
     * @param x The meters every place moves by, to the right.
     * @param y The meters every place moves by, upwards.
     */
    void move(int player, int columns, int lines, double x, double y)
    {
        final StageLevel stage = play.getStage();
        final StageCamera camera = cameras.get(player);
        camera.move(stage.getWidthPixels(), stage.getHeightPixels(), columns, lines);
        play.getView(player).move(x, y);
        setWindow(player);
    }

    /**
     * Give the spawn the window of the original of a player.
     * 
     * @param player The index of the player.
     */
    private void setWindow(int player)
    {
        final StageCamera camera = cameras.get(player);
        play.getActors()
            .getSpawn()
            .setWindow(player,
                       Scale.toMeters(camera.getScreenX()),
                       Scale.toMetersY(camera.getScreenY(), play.getStage().getHeightPixels()));
    }

    /**
     * Start the camera of a player at his hero and snap his view.
     * 
     * @param player The index of the player.
     */
    void start(int player)
    {
        final Transformable place = play.getPlace(player);
        final StageCamera camera = cameras.get(player);
        camera.startAtHero(HeroPlace.getX(place) >> FRACTION, getHeroY(place));
        camera.snap(play.getView(player), play.getStage().getMargin());
    }

    /**
     * Move the cameras after the stage rules and place the view of each player: with the {@code climbOffset} of his
     * hero ({@link StageCamera#getClimbOffset(Hero)}) and the vertical window set by the trembling platforms under him
     * ({@link Actors#isWindow(int)}). On the ride the hero on the ground forces the scrolling while he sits on the
     * mount, and keeps it in the air (hero.md, "19. Picture", case 2); the forced scrolling carries him
     * (camera-display.md, "Camera, horizontal", A.4 and A.5); the actors read the left of the screen of the first
     * player ({@link com.b3dgs.lionheart.actor.ActorGround#setScreenX(double)}). In the step of the switch to the map
     * of a boss part the views jump to their cameras. The spawn reads the window of the original of each player
     * ({@link com.b3dgs.lionheart.actor.ActorSpawn#setWindow(int, double, double)}).
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    @Override
    public void update(double stepSeconds)
    {
        final boolean snap = play.getBossSwitch().takeSnap();
        final StageLevel stage = play.getStage();
        final Actors actors = play.getActors();
        final boolean flight = play.isFlight();
        for (int player = 0; player < cameras.size(); player++)
        {
            final Transformable place = play.getPlace(player);
            final Hero hero = play.getHeroes().get(play.getHero(player));
            final StageCamera camera = cameras.get(player);
            if (ride && !hero.isInAir())
            {
                camera.setForced(hero.isRiding());
            }
            if (flight)
            {
                stepFlight(hero, camera);
            }
            final int heroX = HeroPlace.getX(place);
            final int carried = camera.step(heroX,
                                            getHeroY(place),
                                            Math.abs(hero.getSpeedX()) <= 0.0,
                                            StageCamera.getClimbOffset(hero),
                                            actors.isWindow(player));
            if (carried != heroX)
            {
                place.setPosition(place.getX() + Scale.toMeters((carried - heroX) / (double) (1 << FRACTION)),
                                  place.getY());
            }
            if (snap)
            {
                camera.snap(play.getView(player), stage.getMargin());
            }
            else
            {
                camera.place(play.getView(player), stage.getMargin());
            }
            setWindow(player);
        }
        if (ride || flight)
        {
            actors.getGround().setScreenX(Scale.toMeters(cameras.get(0).getScreenX()));
            actors.getGround().setViewRight(getViewRight(stage));
        }
        if (flight)
        {
            Flight.get(actors).setScreenTop(Scale.toMetersY(cameras.get(0).getScreenY(), stage.getHeightPixels()));
        }
    }

    /**
     * Get the right of the view of the first player where it is wider than the picture of the original: the fire
     * balls of the dragon live until they leave it (owner, 2026-12-24: they vanished before the edge of the wide view,
     * at the distance of the original).
     * 
     * @param stage The stage played.
     * @return The column after the right of the view, m, 0 in the view of the original.
     */
    private double getViewRight(StageLevel stage)
    {
        final PlayerView view = play.getView(0);
        final double right;
        if (view.getWidth() > PlayerView.ORIGINAL_WIDTH)
        {
            right = Scale.toMeters(cameras.get(0).getViewRight(view, stage.getMargin()));
        }
        else
        {
            right = 0.0;
        }
        return right;
    }

    /**
     * Give the flight its facts after the actors moved (hero.md, "Flight, world 6", "8. Flight", "19. Picture", case
     * 1): the orders of the joystick of the hero, which the dragon obeys at its next step; in a boss part the
     * saddle tells if he flies; the {@code dracheOffset} of a flying hero, read from the saddle after the actors moved
     * ({@link Flight#readSaddle(Actors)}), drops the camera of the same step, so a carried hero does not shake it; on
     * the dragon the scrolling is forced while its speed is not 0 ({@code dir_flag} = {@code currForceX} not 0), off it
     * while {@code forceX} is below 0, the retreat of the metal dragon (hero.md, "19. Picture", case 1.2). The metal
     * dragon is told whether the hero stands on the ground of the map and whether he hangs on a rope
     * ({@link DragonFight#setHero(boolean, boolean)}); once its lantern was hit, it gives the forced scrolling and the
     * ground of the heroes (objects-castle-flight.md, "101 Laterne", 3 and 6).
     * 
     * @param hero The hero.
     * @param camera His camera.
     */
    private void stepFlight(Hero hero, StageCamera camera)
    {
        final Actors actors = play.getActors();
        final Flight facts = Flight.get(actors);
        final HeroSteed steed = hero.getSteed();
        facts.setOrders(steed.isFlyingUp(), steed.isFlyingDown());
        facts.readSaddle(actors);
        if (play.getBossSwitch().isSwitched())
        {
            steed.setFlying(facts.isCarried());
        }
        camera.setDrop(hero.isFlying() ? facts.getDrop() : 0);
        if (!hero.isInAir())
        {
            final boolean forced;
            if (hero.isFlying())
            {
                forced = camera.getForce() != 0;
            }
            else
            {
                forced = ShotField.get(actors).getForceX() < 0;
            }
            camera.setForced(forced);
        }
        final DragonFight fight = DragonFight.get(actors);
        final boolean standing = !hero.isInAir() && hero.getGround() >= 0 && !hero.isFlying();
        fight.setHero(standing && !hero.isHanging() && !hero.isOnRope(), hero.isHanging());
        if (fight.isControlled())
        {
            ShotField.get(actors).setForceX(fight.getForceX());
            camera.setForced(camera.isForced(), fight.getForceX());
            play.getHeroes().setNoGround(fight.isNoGround());
        }
    }

    /**
     * Get {@code heroY} of the original, the middle of the hero, y downwards from the top of the map.
     * 
     * @param place The position of the hero.
     * @return The y, pixels.
     */
    private int getHeroY(Transformable place)
    {
        final StageLevel stage = play.getStage();
        return stage.getHeightPixels() - HeroPlace.getLine(place.getY(), place.getHeight());
    }
}
