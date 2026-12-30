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

import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.scroller.Flight;
import com.b3dgs.lionheart.actor.scroller.FlightRider;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.HeroSteed;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The ride of world 5 and the flight of world 6, for each rider: one mount and one dragon for each, and one forced
 * scrolling for all, in one view or in views of their own ({@link PlayViews#isTogether()}), on while one of them asks
 * for it.
 */
final class PlayMounts
{
    /** Most height between two dragons of a view, meters: both stay in the picture (docs/remake/coop.md, "Height"). */
    static final double SPAN = Scale.toMeters(80.0);

    /** The play. */
    private final StagePlay play;
    /** {@code true} on the ride. */
    private final boolean ride;

    /**
     * Create the rules.
     * 
     * @param play The play.
     * @param ride {@code true} if the stage is a ride.
     */
    PlayMounts(StagePlay play, boolean ride)
    {
        super();

        this.play = play;
        this.ride = ride;
    }

    /**
     * Give a camera its forced scrolling before its step: on the ride, on while a hero on the ground sits on his mount
     * (hero.md, "19. Picture", case 2) and kept when all are in the air; on the flight, {@link #stepFlight}.
     * 
     * @param view The index of the view.
     * @param camera Its camera.
     */
    void step(int view, StageCamera camera)
    {
        if (ride)
        {
            boolean grounded = false;
            boolean riding = false;
            for (int player = 0; player < play.getPlayerCount(); player++)
            {
                final Hero hero = getHero(player);
                if (play.getViews().isFollowed(view, player) && !hero.isInAir())
                {
                    grounded = true;
                    riding |= hero.isRiding();
                }
            }
            if (grounded)
            {
                camera.setForced(riding);
            }
        }
        if (play.isFlight())
        {
            stepFlight(view, camera);
        }
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The hero.
     */
    private Hero getHero(int player)
    {
        return play.getHeroes().get(play.getHero(player));
    }

    /**
     * Give the ground of the ride and the flight the left of the screen and, in the base and the wide views, the edges
     * of the window of the logic (docs/remake/views.md, "Decisions"): the fire balls of the dragon live to its right
     * edge (owner, 2026-12-24); the view of the original mode keeps the screen of the original only. The flight has the
     * top of the screen as well, that of the view of each rider. The cameras of views side by side have the same column
     * here: the one of the first view is that of all, and its window does not depend on the size of the views.
     */
    void tellScreen()
    {
        if (!ride && !play.isFlight())
        {
            return;
        }
        final Actors actors = play.getActors();
        final StageCamera camera = play.getCamera(0);
        final int margin = play.getStage().getMargin();
        actors.getGround().setScreenX(Scale.toMeters(camera.getScreenX()));
        if (!play.getView(0).isOriginal() || play.getViews().isApart())
        {
            final int left = camera.getWindowLeft(margin);
            final int right = left + StageCamera.WINDOW.width();
            actors.getGround().setWindow(Scale.toMeters(left), Scale.toMeters(right), Scale.toMeters(margin));
        }
        if (play.isFlight())
        {
            final int height = play.getStage().getHeightPixels();
            for (int player = 0; player < play.getPlayerCount(); player++)
            {
                final int screenY = play.getCamera(player).getScreenY();
                Flight.get(actors).getRider(player).setScreenTop(Scale.toMetersY(screenY, height));
            }
        }
    }

    /**
     * Give the flight the facts of each rider after the actors moved, once by step before the cameras (hero.md,
     * "Flight, world 6", "8. Flight", "19. Picture", case 1): the orders of the joystick of the hero, which his dragon
     * obeys at its next step; in a boss part his saddle tells if he flies.
     * 
     * <p>
     * The metal dragon is told whether the hero stands on the ground of the map and whether he hangs on a rope
     * ({@link DragonFight#setGrounded(int)}, {@link DragonFight#setOnRope(int)}).
     */
    void stepRiders()
    {
        if (!play.isFlight())
        {
            return;
        }
        final DragonFight fight = DragonFight.get(play.getActors());
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            if (play.isIn(player))
            {
                final Hero hero = getHero(player);
                stepRider(player, hero);
                tell(fight, player, hero);
            }
        }
    }

    /**
     * Tell the metal dragon where a hero is.
     * 
     * @param fight What the metal dragon knows.
     * @param player The index of the player.
     * @param hero His hero.
     */
    private static void tell(DragonFight fight, int player, Hero hero)
    {
        final boolean standing = !hero.isInAir() && hero.getGround() >= 0 && !hero.isFlying();
        if (hero.isHanging())
        {
            fight.setOnRope(player);
        }
        else if (standing && !hero.isOnRope())
        {
            fight.setGrounded(player);
        }
        else
        {
            fight.setLoose(player);
        }
    }

    /**
     * Move the camera of a view of the flight: the {@code dracheOffset} of its flying hero, read from the saddle after
     * the actors moved ({@link FlightRider#readSaddle(Actors)}), drops the camera of the same step, so a carried hero
     * does not shake it; then its forced scrolling. Once the lantern of the metal dragon was hit, it gives the forced
     * scrolling and the ground of the heroes (objects-castle-flight.md, "101 Laterne", 3 and 6).
     * 
     * @param view The index of the view.
     * @param camera Its camera.
     */
    private void stepFlight(int view, StageCamera camera)
    {
        final Actors actors = play.getActors();
        final DragonFight fight = DragonFight.get(actors);
        int flying = 0;
        int drops = 0;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            if (play.getViews().isWatched(view, player) && getHero(player).isFlying())
            {
                flying++;
                drops += Flight.get(actors).getRider(player).getDrop();
            }
        }
        camera.setDrop(flying == 0 ? 0 : drops / flying);
        force(view, camera);
        if (fight.isControlled())
        {
            ShotField.get(actors).setForceX(fight.getForceX());
            camera.setForced(camera.isForced(), fight.getForceX());
            play.getHeroes().setNoGround(fight.isNoGround());
        }
    }

    /**
     * Restart the flight: what the lantern of the metal dragon asked is forgotten, the heroes have their ground and the
     * shots follow the scrolling of the stage or of its boss part again, as the cameras
     * ({@link PlayCameras#startRide(int)}).
     */
    void restart()
    {
        if (play.isFlight())
        {
            final Actors actors = play.getActors();
            DragonFight.get(actors).restart();
            play.getHeroes().setNoGround(false);
            ShotField.get(actors).setForceX(play.getBossSwitch().getForce(StageCamera.FLIGHT_SPEED));
        }
    }

    /**
     * Give a rider his orders, but one that would take his dragon too far from the others of the view, and read his
     * saddle.
     * 
     * @param player The index of the player.
     * @param hero His hero.
     */
    private void stepRider(int player, Hero hero)
    {
        final Actors actors = play.getActors();
        final FlightRider facts = Flight.get(actors).getRider(player);
        final HeroSteed steed = hero.getSteed();
        final double y = play.getPlace(player).getY();
        boolean up = steed.isFlyingUp();
        boolean down = steed.isFlyingDown();
        for (int other = 0; other < play.getPlayerCount() && play.getViews().isViewShared(); other++)
        {
            if (other != player && play.isIn(other) && getHero(other).isFlying())
            {
                final double above = y - play.getPlace(other).getY();
                up &= above < SPAN;
                down &= above > -SPAN;
            }
        }
        facts.setOrders(up, down);
        steed.setHalted(facts.isHalting());
        facts.readSaddle(actors);
        if (play.getBossSwitch().isSwitched())
        {
            steed.setFlying(facts.isCarried());
        }
    }

    /**
     * Force the scrolling of a view of the flight: on the dragon while its speed is not 0 ({@code dir_flag} =
     * {@code currForceX} not 0), off it while {@code forceX} is below 0, the retreat of the metal dragon (hero.md, "19.
     * Picture", case 1.2). One hero on the ground is enough; with all in the air it is kept.
     * 
     * @param view The index of the view.
     * @param camera Its camera.
     */
    private void force(int view, StageCamera camera)
    {
        boolean grounded = false;
        boolean forced = false;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final Hero hero = getHero(player);
            if (play.getViews().isFollowed(view, player) && !hero.isInAir())
            {
                grounded = true;
                forced |= hero.isFlying() ? camera.getForce() != 0
                                          : ShotField.get(play.getActors()).getForceX() < 0;
            }
        }
        if (grounded)
        {
            camera.setForced(forced);
        }
    }
}
