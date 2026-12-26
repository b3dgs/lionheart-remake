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

import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.scroller.Flight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.HeroSteed;
import com.b3dgs.lionheart.view.ClimbOffset;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The cameras of the original of a play ({@link StageCamera}), one per view: the view of an index is the one of the
 * player of this index, or the only one, which all the players share. A camera follows the hero of its view, or the
 * middle of the heroes who share it, who never go farther from each other than {@link #SPAN}: their start at the hero,
 * the forced scrolling of the ride and of the flight, and their step after the stage rules, at
 * {@link StagePlay#CAMERA_SLOT}, which places the view of each player and, in the base and the wide views, his window
 * of the logic ({@link StageCamera#placeWindow(Camera, int)}, given to the simulation): the actors are created and
 * removed around it, the same in both (docs/remake/views.md, "Decisions", 1). In the view of the original mode the
 * window is the view itself, as before the larger views: nothing changes its play. It reads the play it belongs to.
 */
final class PlayCameras implements GameSystem
{
    /** Pixels of a 16.16 position (camera-display.md, "State"). */
    private static final int FRACTION = 16;
    /**
     * Most distance between two heroes who share a view, meters (docs/remake/versus.md, "View"): 200 pixels, so that
     * both are in the narrowest view, the one of the original (280 pixels), wherever its camera holds their middle. It
     * is the same in every view: the play does not depend on the one chosen.
     */
    static final double SPAN = Scale.toMeters(200.0);

    /** The camera of each view. */
    private final List<StageCamera> cameras = new ArrayList<>();
    /** The camera of the window of the logic of each player, of the size {@link StageCamera#WINDOW}. */
    private final List<Camera> windows = new ArrayList<>();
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
     * Create the camera of the next player and his window of the logic, given to the simulation: centred for the ride,
     * with the flight of the stage and its forced scrolling. Call it after the camera of his view is added to the
     * simulation.
     * 
     * @param player The index of the player, the count of cameras so far.
     */
    void add(int player)
    {
        final StageLevel stage = play.getStage();
        final StageCamera camera = new StageCamera(stage.getWidthPixels(), stage.getHeightPixels());
        cameras.add(camera);
        final Camera window = new Camera(StageCamera.WINDOW.width(),
                                         StageCamera.WINDOW.height(),
                                         Scale.toMeters(StageCamera.WINDOW.width()));
        windows.add(window);
        if (ride)
        {
            camera.setHeroCenter(StageCamera.RIDE_CENTER);
            camera.setRide(true);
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
        placeWindow(player);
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
        final StageCamera camera = cameras.get(player);
        camera.startAtHero(getFocusX(player) >> FRACTION, getFocusY(player));
        camera.snap(play.getView(player), play.getStage().getMargin());
        placeWindow(player);
    }

    /**
     * Change the size of the view of a player (docs/remake/views.md, "Zoom"), at its place of the last step. Neither
     * the camera of the logic nor its window change.
     * 
     * @param player The index of the player.
     * @param size The size of the view, pixels.
     */
    void resize(int player, ViewSize size)
    {
        final PlayerView view = play.getView(player);
        view.resize(size);
        cameras.get(player).snap(view, play.getStage().getMargin());
    }

    /**
     * Give the simulation the window of the logic of a player: in the base and the wide views the window of the widest
     * view placed by his camera, in the view of the original mode the view itself.
     * 
     * @param player The index of the player.
     */
    private void placeWindow(int player)
    {
        final PlayerView view = play.getView(player);
        if (view.isOriginal())
        {
            play.getSimulation().setWindow(player, view.getCamera());
        }
        else
        {
            final Camera window = windows.get(player);
            cameras.get(player).placeWindow(window, play.getStage().getMargin());
            play.getSimulation().setWindow(player, window);
        }
    }

    /**
     * Move the cameras after the stage rules and place the view of each player: with the {@code climbOffset} of his
     * hero ({@link ClimbOffset#get(Hero)}) and the vertical window set by the trembling platforms under him
     * ({@link Actors#isWindow(int)}). On the ride the hero on the ground forces the scrolling while he sits on the
     * mount, and keeps it in the air (hero.md, "19. Picture", case 2); the forced scrolling carries him
     * (camera-display.md, "Camera, horizontal", A.4 and A.5); the actors read the left of the screen of the first
     * player ({@link com.b3dgs.lionheart.actor.ActorGround#setScreenX(double)}) and the edges of his window of the
     * logic in the base and the wide views ({@link com.b3dgs.lionheart.actor.ActorGround#setWindow(double, double,
     * double)}: the fire balls of the dragon live to its right edge, owner 2026-12-24; {@link #setGround(StageLevel)}).
     * In the step of the switch to the map of a boss part the views jump to their cameras. The spawn reads the window
     * of the original of each player ({@link com.b3dgs.lionheart.actor.ActorSpawn#setWindow(int, double, double)}).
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
            final int heroX = getFocusX(player);
            final int carried = camera.step(heroX,
                                            getFocusY(player),
                                            isAtRest(player),
                                            getClimbOffset(player),
                                            isWindow(player));
            carry(player, carried - heroX);
            if (snap)
            {
                camera.snap(play.getView(player), stage.getMargin());
            }
            else
            {
                camera.place(play.getView(player), stage.getMargin());
            }
            placeWindow(player);
            setWindow(player);
        }
        if (ride || flight)
        {
            setGround(stage);
        }
        if (flight)
        {
            Flight.get(actors).setScreenTop(Scale.toMetersY(cameras.get(0).getScreenY(), stage.getHeightPixels()));
        }
    }

    /**
     * Give the ground of the ride and the flight the left of the screen of the first player and, in the base and the
     * wide views, the edges of his window of the logic (docs/remake/views.md, "Decisions"); the view of the original
     * mode keeps the screen of the original only.
     * 
     * @param stage The stage played.
     */
    private void setGround(StageLevel stage)
    {
        final Actors actors = play.getActors();
        actors.getGround().setScreenX(Scale.toMeters(cameras.get(0).getScreenX()));
        if (!play.getView(0).isOriginal())
        {
            final int left = cameras.get(0).getWindowLeft(stage.getMargin());
            final int right = left + StageCamera.WINDOW.width();
            actors.getGround()
                  .setWindow(Scale.toMeters(left),
                             Scale.toMeters(right),
                             Scale.toMeters(stage.getMargin()));
        }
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
     * Carry a hero with the forced scrolling.
     * 
     * @param player The index of the player.
     * @param motion The columns to the right, 16.16 pixels.
     */
    private void carry(int player, int motion)
    {
        if (motion != 0)
        {
            final Transformable place = play.getPlace(player);
            place.setPosition(place.getX() + Scale.toMeters(motion / (double) (1 << FRACTION)), place.getY());
        }
    }

    /**
     * Get the offset of the camera of a view for its hero who climbs, none for heroes who share it.
     * 
     * @param view The index of the view.
     * @return The offset ({@link ClimbOffset#get(Hero)}).
     */
    private int getClimbOffset(int view)
    {
        return play.isViewShared() ? 0 : ClimbOffset.get(play.getHeroes().get(play.getHero(view)));
    }

    /**
     * Get the place the camera of a view follows: {@code heroX} of its hero, or the middle of the first and the last
     * of the heroes who share it.
     * 
     * @param view The index of the view.
     * @return The place, 16.16 pixels.
     */
    private int getFocusX(int view)
    {
        if (!play.isViewShared())
        {
            return HeroPlace.getX(play.getPlace(view));
        }
        long left = Long.MAX_VALUE;
        long right = Long.MIN_VALUE;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final int x = HeroPlace.getX(play.getPlace(player));
            left = Math.min(left, x);
            right = Math.max(right, x);
        }
        return (int) (left + right >> 1);
    }

    /**
     * Get the line the camera of a view follows: {@code heroY} of its hero, or the middle of the heroes who share it.
     * 
     * @param view The index of the view.
     * @return The line, pixels, y downwards from the top of the map.
     */
    private int getFocusY(int view)
    {
        if (!play.isViewShared())
        {
            return getHeroY(play.getPlace(view));
        }
        int top = Integer.MAX_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final int y = getHeroY(play.getPlace(player));
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        return top + bottom >> 1;
    }

    /**
     * Tell if a trembling platform under a hero of a view set the vertical window of its camera.
     * 
     * @param view The index of the view.
     * @return {@code true} if one did.
     */
    private boolean isWindow(int view)
    {
        boolean window = false;
        final int last = play.isViewShared() ? play.getPlayerCount() - 1 : view;
        for (int player = view; player <= last; player++)
        {
            window |= play.getActors().isWindow(player);
        }
        return window;
    }

    /**
     * Tell if the heroes of a view have no horizontal speed.
     * 
     * @param view The index of the view.
     * @return {@code true} if none has one.
     */
    private boolean isAtRest(int view)
    {
        boolean rest = true;
        final int last = play.isViewShared() ? play.getPlayerCount() - 1 : view;
        for (int player = view; player <= last; player++)
        {
            rest &= Math.abs(play.getHeroes().get(play.getHero(player)).getSpeedX()) <= 0.0;
        }
        return rest;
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
