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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ambience.AmbienceView;

/**
 * The camera of a player, by the rules of the original (docs/reference/specs/camera-display.md,
 * "Camera, horizontal" and "Camera, vertical"), in pixels of the map from its top left corner, Y down, as the specs
 * count. Positions of 16.16 are in 1/65536 pixel.
 * 
 * <p>
 * At each step, after the hero moved, {@link #step(int, int, boolean, int, boolean)} moves the camera the logic reads
 * ({@link #getScreenX()}, {@link #getScreenY()}), then {@link #place(PlayerView, int)} gives the camera of
 * the view its place, with the earthquake: the earthquake moves the picture, never the logic. The view shows the map
 * from the column {@code screenX + margin} and the line {@code screenY + 16} of the original
 * (docs/reference/formats/copper.md, "Screen"), moved in a larger view so that the hero keeps his proportion of the
 * view (requirement V3), and kept inside what the original can show: from the column {@code leftLimit + margin} and
 * the line {@value #TOP}, to the last column the original shows ({@code mapWidth - RIGHT + margin + 280}) and the last
 * line of the map; a map too small for a view keeps it inside the map only. The {@code climbOffset} of a hero who hangs
 * or climbs is given by {@link ClimbOffset}; {@code yWindow} by the trembling platforms.
 * </p>
 * 
 * <p>
 * The window of the logic ({@link #placeWindow(Camera, int)}): the same rules applied to a view of {@link #WINDOW},
 * the widest view, whatever the view drawn; the actors are created and removed around it (docs/remake/views.md,
 * "Decisions", 1). Every view drawn lies inside it. The forced scrolling holds the hero by the edges of the view drawn
 * ({@link #place(PlayerView, int)} gives them, decision 2).
 * </p>
 * 
 * <p>
 * The camera of the flight of world 6 ({@link #setFlight(boolean)}): without forced scrolling the camera goes by
 * {@value #FLIGHT_MOVE} pixel by step towards the place of the hero that goes from 40 pixels at the start of the map
 * to the right as it advances (B), the vertical camera is {@code (heroY - heroCenter + drop) x 85 / 100} with the
 * {@code dracheOffset} of a flying hero ({@link #setDrop(int)}); the full {@code climbOffset} of 44 there is not
 * done (no rope in world 6). In world 6 the original runs the step of the hero twice by picture
 * (camera-display.md, "Order"): the camera moves by half of the original by step, {@link #FLIGHT_SPEED} forced.
 * </p>
 * 
 * <p>
 * Not done here: the stage of the first boss (three cameras).
 * </p>
 */
public final class StageCamera
{
    /**
     * Size of the window of the logic: the widest view (docs/remake/views.md, "Decisions", 1), whatever the view drawn.
     */
    public static final ViewSize WINDOW = new ViewSize(ViewMode.WIDE.getMaxWidth(), ViewMode.WIDE.getHeight());
    /**
     * Size of the farthest zoom of the widest view (docs/remake/views.md, "Zoom"): no view shows more columns left of
     * the picture of the original.
     */
    public static final ViewSize FARTHEST = new ViewSize(480, 270);
    /**
     * Pixels between the left of the camera and the right limit, from the right of the map (camera-display.md,
     * "Constants and tables").
     */
    public static final int RIGHT = 304;
    /**
     * Lines between the top of the camera and the lower limit, from the bottom of the map (camera-display.md,
     * "Constants and tables").
     */
    public static final int BOTTOM = 224;
    /** Lines of the map above the first line of the picture of the original: the panel (copper.md, "Screen"). */
    public static final int TOP = 16;
    /** Columns of the map left of the picture with one playfield (copper.md, "Screen"). */
    public static final int MARGIN_ONE = 20;
    /** Columns of the map left of the picture with two playfields (copper.md, "Screen"). */
    public static final int MARGIN_TWO = 24;
    /** Wanted {@code heroY - screenY} when a stage is loaded (camera-display.md, "State"). */
    public static final int HERO_CENTER = 152;
    /**
     * Place of the hero from the camera at a start: {@code x} (game-loop.md, "Start and restart", point 9;
     * objects-common.md, "Checkpoint").
     */
    public static final int START_X = 144;
    /** Place of the hero from the camera at a start: {@code y} (game-loop.md, "Start and restart", point 9). */
    public static final int START_Y = 152;
    /** Left edge of the horizontal dead zone, {@code heroX - screenX} (camera-display.md, "Constants and tables"). */
    public static final int DEAD_LEFT = 134;
    /** Right edge of the horizontal dead zone (camera-display.md, "Constants and tables"). */
    public static final int DEAD_RIGHT = 166;
    /**
     * Half height of the vertical dead zone while {@code yWindow} is set (camera-display.md, "Constants and tables").
     */
    public static final int DEAD_Y = 4;
    /**
     * Nearest place of the hero from the left of the camera while the scrolling is forced (camera-display.md,
     * "Constants and tables").
     */
    public static final int FORCED_LEFT = 20;
    /**
     * Farthest place of the hero from the left of the camera while the scrolling is forced (camera-display.md,
     * "Constants and tables").
     */
    public static final int FORCED_RIGHT = 230;
    /** Wanted {@code heroY - screenY} on the ride (game-loop.md, "Load of a stage", point 5: 144). */
    public static final int RIDE_CENTER = 144;
    /** Forced speed of the ride, 16.16 pixels by step: 3 in 5_1 (camera-display.md, "Constants and tables"). */
    public static final int RIDE_SPEED = 3 << 16;
    /**
     * Change of the forced speed by step, in 1/65536 pixel: {@code $1000} (camera-display.md, "Constants and tables").
     */
    public static final int FORCE_STEP = 0x1000;
    /**
     * Change of the forced speed by step of the flight, in 1/65536 pixel: {@code $1000} by picture of two steps, for a
     * speed by step half the one by picture (objects-castle-flight.md, "101 Laterne", 3: n x n / 32 pixels after n
     * pictures).
     */
    public static final int FLIGHT_FORCE_STEP = 0x400;
    /**
     * Forced speed of the flight, 16.16 pixels by step: 1 pixel by picture of two steps (camera-display.md, "Constants
     * and tables").
     */
    public static final int FLIGHT_SPEED = 1 << 15;
    /** Numbers that place a view ({@link #copyTo(int[])}). */
    public static final int STATE = 10;
    /** Index of the horizontal camera in these numbers. */
    private static final int SCREEN_X = 0;
    /** Index of the vertical camera. */
    private static final int SCREEN_Y = 1;
    /** Index of the column of the hero. */
    private static final int HERO_COLUMN = 2;
    /** Index of the line of the hero. */
    private static final int HERO_LINE = 3;
    /** Index of the wanted distance of the hero. */
    private static final int CENTER = 4;
    /** Index of the horizontal move of the earthquake. */
    private static final int QUAKE_X = 5;
    /** Index of the vertical move of the earthquake. */
    private static final int QUAKE_Y = 6;
    /** Index of the left limit. */
    public static final int LEFT_LIMIT = 7;
    /** Index of the left limit of a wider view. */
    public static final int VIEW_LIMIT = 8;
    /** Index of the most columns shown left of the picture of the original. */
    private static final int MOST_SHIFT = 9;
    /**
     * Step of the camera of the flight without forced scrolling: 2 by picture (camera-display.md, "Camera, horizontal",
     * B).
     */
    public static final int FLIGHT_MOVE = 1;
    /** Dead zone of the camera of the flight, pixels: {@code e > 2} (camera-display.md, "Camera, horizontal", B). */
    private static final int FLIGHT_DEAD = 2;
    /** Place of the hero at the start of the map in the flight, pixels (camera-display.md, "Camera, horizontal", B). */
    private static final int FLIGHT_PLACE = 40;
    /**
     * Divisor of the camera in the place of the flight: {@code x 100 / 250} (camera-display.md, "Camera, horizontal",
     * B).
     */
    private static final int FLIGHT_PART = 250;
    /**
     * Most shift of a view from the view of the original in the flight, columns: none, the columns a larger view adds
     * go to the right, ahead of the flight.
     */
    private static final int FLIGHT_SHIFT = 0;
    /** Part of the vertical camera of the flight ({@code x 85 / 100}; camera-display.md, "Camera, vertical"). */
    private static final int FLIGHT_VERTICAL = 85;
    /** Hundred. */
    private static final int HUNDRED = 100;
    /** Bits of the fraction of a position of 16.16. */
    private static final int FRACTION = 16;
    /** Mask of the fraction of a position of 16.16. */
    private static final int FRACTION_MASK = 0xFFFF;
    /** Middle of the hero from the left of his picture, pixels. */
    private static final int HERO_MIDDLE = 16;
    /** Columns kept beside the middle of the hero in a view smaller than the one of the logic (the zoom), pixels. */
    private static final int SIGHT_SIDE = 40;
    /** Lines kept over the feet of the hero in such a view: his height and the panel, pixels. */
    private static final int SIGHT_TOP = 72;
    /** Lines kept under the feet of the hero in such a view, pixels. */
    private static final int SIGHT_BOTTOM = 24;

    /** The limits of the camera and of the views in the map. */
    private final CameraLimits limits;
    /** The earthquake. */
    private final Earthquake earthquake = new Earthquake();
    /** Horizontal camera of the logic. */
    private int screenX;
    /** Vertical camera of the logic. */
    private int screenY;
    /** Camera while the scrolling is forced, 16.16. */
    private int realScreenX;
    /** Wanted forced speed, 16.16 pixels by step. */
    private int forceX;
    /** Present forced speed, 16.16 pixels by step. */
    private int currForceX;
    /** The scrolling is forced ({@code dir_flag}). */
    private boolean forced;
    /** Soft return to the normal camera after a forced scrolling ({@code smart_center}). */
    private boolean smartCenter;
    /** Wanted {@code heroY - screenY}. */
    private int heroCenter = HERO_CENTER;
    /** {@code true} for the camera of the flight of world 6. */
    private boolean flight;
    /** {@code true} if the view drawn is one of several side by side, a part of the picture. */
    private boolean apart;
    /** Drop of the vertical camera of the flight: the {@code dracheOffset} of a flying hero, else 0. */
    private int drop;
    /** Width of the view drawn at its last place, pixels: the forced scrolling holds the hero by its edges. */
    private int heldWidth = PlayerView.ORIGINAL_WIDTH;
    /** Columns of the map left of the picture of the original at the last place of the view drawn. */
    private int heldMargin = MARGIN_ONE;
    /** Column of the middle of the hero at the last step, pixels of the map. */
    private int heroColumn;
    /** Line of the feet of the hero at the last step, pixels of the map, downwards. */
    private int heroLine;
    /** {@code true} if the last step kept the heroes in the picture. */
    private boolean holding;
    /** Columns the last step carried the heroes, 16.16. */
    private int carried;

    /**
     * Create the camera of a map.
     * 
     * @param mapWidth The width of the map, in pixels.
     * @param mapHeight The height of the map, in pixels.
     */
    public StageCamera(int mapWidth, int mapHeight)
    {
        super();

        limits = new CameraLimits(mapWidth, mapHeight);
    }

    /**
     * Set the map of the camera: the map of a boss part played in place of the map of the stage (game-loop.md, "Boss
     * sets"). Call {@link #start(int, int)} after it.
     * 
     * @param width The width of the map, in pixels.
     * @param height The height of the map, in pixels.
     */
    public void setMap(int width, int height)
    {
        limits.setMap(width, height);
    }

    /**
     * Go on in another map, whose picture is the same around the camera: only the numbers change, the picture and the
     * scrolling do not. The left limit is the left of the map.
     * 
     * @param width The width of the map, pixels.
     * @param height The height of the map, pixels.
     * @param columns The columns from the left of the map left to the left of this one.
     * @param lines The lines from the top of the map left to the top of this one, downwards.
     */
    public void move(int width, int height, int columns, int lines)
    {
        setMap(width, height);
        screenX -= columns;
        realScreenX -= columns << FRACTION;
        screenY -= lines;
        heroColumn -= columns;
        heroLine -= lines;
        limits.reset();
    }

    /**
     * Start at a place: the camera of a start or a restart, kept in the limits, the forced speed at its wanted value
     * (camera-display.md, "State"; game-loop.md, "Start and restart").
     * 
     * @param x The horizontal camera, {@code startScreenX}.
     * @param y The vertical camera, {@code startScreenY}.
     */
    public void start(int x, int y)
    {
        screenX = limits.limitX(x);
        screenY = limits.limitY(y);
        realScreenX = screenX << FRACTION;
        currForceX = forceX;
        smartCenter = false;
        limits.start(screenX);
    }

    /**
     * Go on in the map of a boss part played in place of the one of the stage ({@link #setMap(int, int)}), as
     * {@link #start(int, int)}, but the views keep the place of the picture of the original in them. The map of the
     * airship starts at the left of the screen of the original, without a tile there: a larger view shows the layers
     * of the ride left of it, also after a restart in it.
     * 
     * @param x The horizontal camera, pixels of the map of the boss part.
     * @param y The vertical camera.
     */
    public void enter(int x, int y)
    {
        final int shift = limits.open();
        start(x, y);
        limits.keepShift(shift);
    }

    /**
     * Start where the hero stands: the hero is {@value #START_X} and {@value #START_Y} pixels from the camera.
     * 
     * @param heroX The horizontal place of the hero, in pixels.
     * @param heroY The vertical place of the hero, in pixels from the top of the map.
     */
    public void startAtHero(int heroX, int heroY)
    {
        start(heroX - START_X, heroY - START_Y);
        heroColumn = heroX + HERO_MIDDLE;
        heroLine = heroY;
    }

    /**
     * Force the scrolling, or stop forcing it ({@code dir_flag}).
     * 
     * @param forced {@code true} to force the scrolling.
     * @param speed The wanted speed, 16.16 pixels by step ({@code forceX}).
     */
    public void setForced(boolean forced, int speed)
    {
        this.forced = forced;
        forceX = speed;
    }

    /**
     * Force the scrolling, or stop forcing it ({@code dir_flag}), the wanted speed kept: the hero on the ride sets it
     * while he sits on the mount (camera-display.md, "State").
     * 
     * @param forced {@code true} to force the scrolling.
     */
    public void setForced(boolean forced)
    {
        this.forced = forced;
    }

    /**
     * Tell whether the scrolling is forced ({@code dir_flag}).
     * 
     * @return {@code true} if forced.
     */
    public boolean isForced()
    {
        return forced;
    }

    /**
     * Use the camera of the flight of world 6, or not (camera-display.md, B and "Camera, vertical").
     * 
     * @param flight {@code true} for the camera of the flight.
     */
    public void setFlight(boolean flight)
    {
        this.flight = flight;
    }

    /**
     * Use the views of the ride of world 5, or not (docs/remake/views.md, "Decisions", 7). The ride scrolls by itself
     * from the left of its map, so a view starts there with no more columns left of the picture of the original than
     * the map has, and moves from the first step; the ride then gives it the columns it lacks, one now and then, all
     * of them before the airship. Call it before a start.
     * 
     * @param ride {@code true} for the ride.
     */
    public void setRide(boolean ride)
    {
        limits.setRide(ride);
    }

    /**
     * Draw a view of its own for each of several heroes, side by side, or not (docs/remake/coop.md, "Split screen").
     * Such a view may be narrower than the picture of the original: it shows the part of it where its hero is. The
     * forced scrolling holds him by the edges of the picture of the original, whatever the size of the view drawn: no
     * step depends on it. On the ride and the flight he is never right of its middle: what comes is seen. No view
     * starts left of the picture.
     * 
     * @param apart {@code true} for a view of several side by side.
     */
    public void setApart(boolean apart)
    {
        this.apart = apart;
    }

    /**
     * Set the column a view narrower than the picture shows, when it is not the place followed: the hero of the view
     * among several who scroll together. Call it between {@link #step(int, int, boolean, int, boolean)} and
     * {@link #place(PlayerView, int)}.
     * 
     * @param heroX The horizontal place of the hero, pixels.
     */
    public void lookAt(int heroX)
    {
        heroColumn = heroX + HERO_MIDDLE;
    }

    /**
     * Tell whether the camera is the one of the flight.
     * 
     * @return {@code true} for the camera of the flight.
     */
    public boolean isFlight()
    {
        return flight;
    }

    /**
     * Set the drop of the vertical camera of the flight for the next step.
     * 
     * @param drop The {@code dracheOffset} of the saddle when the hero flies, else 0, pixels.
     */
    public void setDrop(int drop)
    {
        this.drop = drop;
    }

    /**
     * Set the wanted {@code heroY - screenY}.
     * 
     * @param heroCenter The wanted distance, in pixels ({@value #HERO_CENTER}, 144 on the ride).
     */
    public void setHeroCenter(int heroCenter)
    {
        this.heroCenter = heroCenter;
    }

    /**
     * Start an earthquake, or start it again.
     */
    public void startEarthquake()
    {
        earthquake.start();
    }

    /**
     * Move the camera by one step, after the hero moved (camera-display.md, "Camera, horizontal" C and A, and "Camera,
     * vertical").
     * 
     * @param heroX The horizontal place of the hero, 16.16.
     * @param heroY The vertical place of the hero, in pixels from the top of the map.
     * @param heroAtRest {@code true} if the fraction of the horizontal speed of the hero is 0.
     * @param climbOffset The vertical shift of a hero who hangs or climbs ({@code climbOffset}), in pixels.
     * @param yWindow {@code true} if the vertical dead zone is on in this step.
     * @return The horizontal place of the hero after the forced scrolling, 16.16.
     */
    public int step(int heroX, int heroY, boolean heroAtRest, int climbOffset, boolean yWindow)
    {
        earthquake.step();
        final int old = screenX;
        int hero = heroX;
        int camera;
        holding = forced || smartCenter;
        carried = 0;
        if (forced)
        {
            smartCenter = true;
            realScreenX = old << FRACTION | realScreenX & FRACTION_MASK;
            if (heroAtRest && !flight)
            {
                realScreenX = realScreenX & ~FRACTION_MASK | heroX & FRACTION_MASK;
            }
            currForceX = approach(currForceX, forceX, flight ? FLIGHT_FORCE_STEP : FORCE_STEP);
            realScreenX += currForceX;
            carried = currForceX;
            hero = holdHero(hero + currForceX);
            camera = realScreenX >> FRACTION;
        }
        else
        {
            if (smartCenter && (heroX >> FRACTION) - old < DEAD_LEFT)
            {
                hero = holdHero(hero);
            }
            camera = flight ? flightFree(heroX, old) : free(heroX, old);
        }
        if (camera > getRightLimit())
        {
            camera = getRightLimit();
            forceX = 0;
            currForceX = 0;
        }
        screenX = Math.max(limits.getLeftLimit(), camera);
        screenY = limits.limitY(vertical(heroY, yWindow)) + climbOffset;
        limits.follow(screenX);
        heroColumn = (hero >> FRACTION) + HERO_MIDDLE;
        heroLine = heroY;
        return hero;
    }

    /**
     * Carry one of several heroes of the picture as the last step carried the place it followed, and keep him in the
     * picture (camera-display.md, "Camera, horizontal", A.4 and A.5).
     * 
     * @param heroX His horizontal place, 16.16.
     * @return His horizontal place after the forced scrolling, 16.16.
     */
    public int hold(int heroX)
    {
        return holding ? holdHero(heroX + carried) : heroX;
    }

    /**
     * Bring a speed towards a wanted one by a step at most.
     * 
     * @param speed The speed.
     * @param wanted The wanted speed.
     * @param change The step.
     * @return The new speed.
     */
    private static int approach(int speed, int wanted, int change)
    {
        if (speed < wanted)
        {
            return Math.min(wanted, speed + change);
        }
        return Math.max(wanted, speed - change);
    }

    /**
     * Get the camera without forced scrolling, by its dead zone (C).
     * 
     * @param heroX The horizontal place of the hero, 16.16.
     * @param old The camera of the previous step.
     * @return The camera before the limits.
     */
    private int free(int heroX, int old)
    {
        final int d = (heroX >> FRACTION) - old;
        final int camera;
        if (d > DEAD_RIGHT)
        {
            camera = smartCenter ? old + 1 : (heroX >> FRACTION) - DEAD_RIGHT;
        }
        else if (d < DEAD_LEFT)
        {
            camera = smartCenter ? realScreenX >> FRACTION : (heroX >> FRACTION) - DEAD_LEFT;
        }
        else
        {
            camera = old;
            smartCenter = false;
        }
        return camera;
    }

    /**
     * Get the camera of the flight without forced scrolling (B): towards the place {@code old x 100 / 250 + 40} of the
     * hero, by {@value #FLIGHT_MOVE} by step out of a dead zone of {@value #FLIGHT_DEAD} pixels.
     * 
     * @param heroX The horizontal place of the hero, 16.16.
     * @param old The camera of the previous step.
     * @return The camera before the limits.
     */
    private int flightFree(int heroX, int old)
    {
        smartCenter = false;
        final int e = old * HUNDRED / FLIGHT_PART + FLIGHT_PLACE - ((heroX >> FRACTION) - old);
        final int camera;
        if (e > FLIGHT_DEAD)
        {
            camera = old - FLIGHT_MOVE;
        }
        else if (e < -FLIGHT_DEAD)
        {
            camera = old + FLIGHT_MOVE;
        }
        else
        {
            camera = old;
        }
        return camera;
    }

    /**
     * Keep the hero between the edges of the forced scrolling, his fraction kept (A.5): {@value #FORCED_LEFT} right of
     * the left edge of the view drawn, and as far left of its right edge as {@value #FORCED_RIGHT} is of the right edge
     * of the picture of the original (docs/remake/views.md, "Decisions", 2). The view of the original keeps the edges
     * of the original; a larger view shows its columns beyond the picture of the original, as many as its shift on each
     * side at most, fewer where it stops at a side of the map.
     * 
     * @param heroX The horizontal place of the hero, 16.16.
     * @return The place kept.
     */
    private int holdHero(int heroX)
    {
        final int screen = realScreenX >> FRACTION;
        final int shift = Math.max(0, getViewShiftX(heldWidth));
        final int extra = Math.max(0, heldWidth - PlayerView.ORIGINAL_WIDTH - shift);
        final int viewLeft = Math.clamp((long) screen + heldMargin - shift,
                                        limits.getLow(heldWidth, heldMargin),
                                        limits.getHigh(heldWidth, heldMargin));
        final int behind = Math.clamp((long) screen + heldMargin - viewLeft, 0, shift);
        final int ahead = Math.clamp((long) viewLeft + heldWidth - screen - heldMargin - PlayerView.ORIGINAL_WIDTH,
                                     0,
                                     extra);
        final int left = screen + FORCED_LEFT - behind;
        final int right = screen + FORCED_RIGHT + ahead;
        final int whole = Math.clamp(heroX >> FRACTION, left, right);
        return whole << FRACTION | heroX & FRACTION_MASK;
    }

    /**
     * Get the base value of the vertical camera (camera-display.md, "Camera, vertical", 1).
     * 
     * @param heroY The vertical place of the hero.
     * @param yWindow {@code true} if the vertical dead zone is on.
     * @return The camera before the limits.
     */
    private int vertical(int heroY, boolean yWindow)
    {
        final int old = screenY;
        final int value;
        if (flight)
        {
            value = Math.max(0, (heroY - heroCenter + drop) * FLIGHT_VERTICAL / HUNDRED);
        }
        else if (!yWindow)
        {
            value = heroY - heroCenter;
        }
        else if (heroY - old > heroCenter + DEAD_Y)
        {
            value = heroY - heroCenter - DEAD_Y;
        }
        else if (heroY - old < heroCenter - DEAD_Y)
        {
            value = heroY - heroCenter + DEAD_Y;
        }
        else
        {
            value = old;
        }
        return value;
    }

    /**
     * Give the camera of a view its place for this step: the camera of the logic shifted for the size of the view,
     * kept inside the map, then moved by the earthquake and kept inside the map again, as the original adds the
     * offsets of the earthquake to a camera already at its limits (camera-display.md, "Camera, horizontal" and "Camera,
     * vertical", 2): a taller view stopped at the bottom of the map still shakes upwards (the switch of the cheat mode
     * of {@code cheats.mp4}, game-loop.md, "Cheat mode"). Before the earthquake the view is kept inside what the
     * original can show (the class comment): it starts at the earliest where the picture of the original starts at
     * the left limit ({@link #setLeftLimit(int)}, 0 or the arena of a boss part, once the camera went away from it, or
     * the start of the airship, {@link #enter(int, int)}), at the line {@value #TOP} at the
     * earliest, and ends at the last column the original shows: a wider view never shows what the original hides at
     * the edges of the map. The earthquake then keeps it inside the map, as the original. Call it between the capture
     * of the camera and its update. The forced scrolling holds the hero by the edges of the view of its last place, of
     * its size without zoom ({@link PlayerView#getBase()}). A view made smaller by the zoom also follows the hero where
     * he would leave it ({@value #SIGHT_SIDE} columns at each side, {@value #SIGHT_TOP} lines over his feet and
     * {@value #SIGHT_BOTTOM} under them; docs/remake/views.md, "Zoom"), and so does a view of several side by side
     * ({@link #setApart(boolean)}).
     * 
     * @param view The view of the player.
     * @param margin The columns of the map left of the picture of the original: {@value #MARGIN_TWO} with two
     *            playfields, {@value #MARGIN_ONE} with one.
     */
    public void place(PlayerView view, int margin)
    {
        final int width = view.getWidth();
        final int height = view.getHeight();
        heldWidth = apart ? PlayerView.ORIGINAL_WIDTH : view.getBase().width();
        heldMargin = margin;
        int left = getStillLeft(width, margin);
        int top = getStillTop(height);
        if (width < heldWidth)
        {
            final int ahead = apart && (flight || limits.isRide()) ? width / 2 : SIGHT_SIDE;
            final int high = limits.getHigh(width, margin);
            final int low = limits.getLow(width, margin);
            left = Math.clamp(see(left, heroColumn - SIGHT_SIDE, heroColumn + ahead - width),
                              apart ? Math.clamp((long) screenX + margin, low, high) : low,
                              high);
            top = Math.clamp(see(top, heroLine - SIGHT_TOP, heroLine + SIGHT_BOTTOM - height),
                             limits.getTopLow(height),
                             limits.getTopHigh(height));
        }
        place(view.getCamera(), width, height, margin, left, top);
    }

    /**
     * Change the size of a view between two steps, for the picture only: it takes the place it would have had with this
     * size at the end of the last step, and moves in the part of the step left as it did, inside the map.
     * 
     * @param view The view of the player.
     * @param size The size, pixels.
     * @param margin The columns of the map left of the picture of the original.
     */
    public void resize(PlayerView view, ViewSize size, int margin)
    {
        final int mapHeight = limits.getMapHeight();
        final int moveX = view.getPixelLeft(0.0) - view.getPixelLeft(1.0);
        final int moveY = view.getPixelTop(1.0) - view.getPixelTop(0.0);
        view.resize(size);
        place(view, margin);
        final Camera camera = view.getCamera();
        final double x = camera.getX();
        final double y = camera.getY();
        camera.capture();
        if (moveX != 0 || moveY != 0)
        {
            final int left = view.getPixelLeft(1.0);
            final int top = mapHeight - view.getPixelTop(1.0);
            place(camera, size, margin, left + moveX, top + moveY);
            camera.capture();
            camera.setPosition(x, y);
        }
    }

    /**
     * Keep a side of a view between the farthest places that show the hero.
     * 
     * @param side The side, pixels of the map.
     * @param most The highest place.
     * @param least The lowest place.
     * @return The side.
     */
    private static int see(int side, int most, int least)
    {
        return Math.clamp(side, least, Math.max(least, most));
    }

    /**
     * Tell if a view larger than the one of the logic has its room: the map is at least as large, and the view keeps
     * inside what the original can show where the view of the logic does (the arena of a boss part).
     * 
     * @param view The view of the player.
     * @param size The size asked for.
     * @return {@code true} if it shows nothing that the view of the logic hides.
     */
    public boolean hasRoom(PlayerView view, ViewSize size)
    {
        return size.width() <= limits.getMapWidth()
               && size.height() <= limits.getMapHeight()
               && (limits.fitsWidth(size.width()) || !limits.fitsWidth(view.getBase().width()));
    }

    /**
     * Give the window of the logic its place for this step: the place {@link #place(PlayerView, int)} gives a view of
     * {@link #WINDOW}, the earthquake included, whatever the view drawn (docs/remake/views.md, "Decisions", 1). The
     * actors are created, removed and heard around it; every view drawn lies inside it.
     * 
     * @param window The camera of the window, of the size {@link #WINDOW}.
     * @param margin The columns of the map left of the picture of the original: {@value #MARGIN_TWO} with two
     *            playfields, {@value #MARGIN_ONE} with one.
     */
    public void placeWindow(Camera window, int margin)
    {
        final int height = WINDOW.height();
        place(window, WINDOW.width(), height, margin, getWindowLeft(margin), getStillTop(height));
    }

    /**
     * Give a camera of a size its place for this step: moved by the earthquake, kept inside the map.
     * 
     * @param camera The camera.
     * @param width The width of its view, pixels.
     * @param height The height of its view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @param stillLeft The left of the view without the earthquake, pixels of the map.
     * @param stillTop The top of the view without the earthquake, pixels of the map, downwards.
     */
    private void place(Camera camera, int width, int height, int margin, int stillLeft, int stillTop)
    {
        place(camera,
              new ViewSize(width, height),
              margin,
              stillLeft + earthquake.getOffsetX(),
              stillTop + earthquake.getOffsetY());
    }

    /**
     * Put a camera at a place of the map, kept inside it.
     * 
     * @param camera The camera.
     * @param size The size of its view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @param left The left of the view, pixels of the map.
     * @param top The top of the view, pixels of the map, downwards.
     */
    private void place(Camera camera, ViewSize size, int margin, int left, int top)
    {
        final int mapHeight = limits.getMapHeight();
        final int mapLow = limits.getMapLow(margin);
        final int mapRight = Math.max(mapLow, limits.getMapWidth() - size.width());
        final int mapBottom = Math.max(0, mapHeight - size.height());
        final int inLeft = Math.clamp(left, mapLow, mapRight);
        final int inTop = Math.clamp(top, 0, mapBottom);
        camera.setPosition(Scale.toMeters(inLeft + size.width() / 2.0),
                           Scale.toMeters(mapHeight - inTop - size.height() / 2.0));
    }

    /**
     * Give the camera of a view its place for this step as {@link #place(PlayerView, int)}, and jump there without
     * moving between the steps, at a start.
     * 
     * @param view The view of the player.
     * @param margin The columns of the map left of the picture of the original: {@value #MARGIN_TWO} with two
     *            playfields, {@value #MARGIN_ONE} with one.
     */
    public void snap(PlayerView view, int margin)
    {
        place(view, margin);
        view.getCamera().capture();
    }

    /**
     * Get the left column of the window of the logic in this step, without the earthquake. In the ride it keeps the
     * columns of the widest view left of the picture of the original inside the map, moved as little as needed to hold
     * the view of the last place.
     * 
     * @param margin The columns of the map left of the picture of the original: {@value #MARGIN_TWO} with two
     *            playfields, {@value #MARGIN_ONE} with one.
     * @return The left column of the window, pixels of the map.
     */
    public int getWindowLeft(int margin)
    {
        final int width = WINDOW.width();
        if (!limits.isRide())
        {
            return getStillLeft(width, margin);
        }
        final int low = limits.getLeftLimit() + margin;
        final int own = Math.clamp((long) screenX + margin - ViewShift.getX(width),
                                   low,
                                   Math.max(low, limits.getHigh(width, margin)));
        final int held = getStillLeft(heldWidth, margin);
        return Math.clamp(own, held + heldWidth - width, held);
    }

    /**
     * Get where the picture of the original lies in a view: its columns left of it, the shift of the view
     * ({@link ViewShift#getX(PlayerView)}, at most {@value #FLIGHT_SHIFT} in the flight). The move that keeps the view
     * inside the map is not added: the layers are placed from the view as it is shown, so a view stopped at a side of
     * the map stops its layers too, whatever the camera of the logic does behind it.
     * 
     * @param view The view.
     * @return The column of the view of the column 0 of the picture of the original.
     */
    public int getOriginX(AmbienceView view)
    {
        return getViewShiftX(view.getWidth());
    }

    /**
     * Get the shift of a view of a width from the view of the original for this camera: the one that keeps the
     * proportion of the hero ({@link ViewShift#getX(int)}), less at the start of the ride ({@link #setRide(boolean)}),
     * except in the flight, where it is {@value #FLIGHT_SHIFT} (docs/game.md, "World 6 and the boss maps"). The flight
     * starts at the left of the map and scrolls by itself, and no view starts left of the picture of the original
     * there: with a shift the view stood still until the camera of the logic had moved by it (2 columns in a picture,
     * the owner saw it in 7_1); the columns added go to the right, ahead of the flight. A view of several side by side
     * that is narrower than the picture starts at its left too, to show what comes from the right.
     * 
     * @param width The width of the view, pixels.
     * @return The columns added left of the column of the original, 0 in the view of the original.
     */
    private int getViewShiftX(int width)
    {
        if (apart && flight)
        {
            return FLIGHT_SHIFT;
        }
        final int shift = ViewShift.getX(width);
        return Math.min(shift, flight ? FLIGHT_SHIFT : limits.getMostShift());
    }

    /**
     * Get the left of a view of a width in this step, kept inside what the original can show, without the earthquake.
     * 
     * @param width The width of the view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @return The left, pixels of the map.
     */
    private int getStillLeft(int width, int margin)
    {
        return Math.clamp((long) screenX + margin - getViewShiftX(width),
                          limits.getLow(width, margin),
                          limits.getHigh(width, margin));
    }

    /**
     * Get the top of a view of a height in this step, without the earthquake.
     * 
     * @param height The height of the view, pixels.
     * @return The top, pixels of the map, downwards.
     */
    private int getStillTop(int height)
    {
        return Math.clamp((long) screenY + TOP - ViewShift.getY(height, heroCenter),
                          limits.getTopLow(height),
                          limits.getTopHigh(height));
    }

    /**
     * Get where the picture of the original lies in a view: its lines above it, the shift of the view
     * ({@link ViewShift#getY(PlayerView, int)}), without the move that keeps the view inside the map, as
     * {@link #getOriginX(PlayerView)}.
     * 
     * @param view The view.
     * @return The line of the view of the line 0 of the picture of the original.
     */
    public int getOriginY(PlayerView view)
    {
        return ViewShift.getY(view, heroCenter);
    }

    /**
     * Get the horizontal camera of the logic.
     * 
     * @return The camera, in pixels of the map.
     */
    public int getScreenX()
    {
        return screenX;
    }

    /**
     * Get the vertical camera of the logic.
     * 
     * @return The camera, in pixels from the top of the map.
     */
    public int getScreenY()
    {
        return screenY;
    }

    /**
     * Get the wanted {@code heroY - screenY}.
     * 
     * @return The distance, in pixels.
     */
    public int getHeroCenter()
    {
        return heroCenter;
    }

    /**
     * Set the left limit of the camera (camera-display.md, "Limits of the camera"): 0 for a map, the left of the
     * placement of a boss part at its switch (9136 in 1_e, bosses.md, "Start of the fight of boss 1", 3). Below it
     * the camera of the logic is put on it. A larger view that shows columns left of the picture of the original there
     * does not move: its own limit goes up with the camera of the logic, never faster, to this one, and it shows no
     * more of these columns than it did. A start of the camera puts it on the limit at once.
     * 
     * @param leftLimit The limit, pixels from the left of the map.
     */
    public void setLeftLimit(int leftLimit)
    {
        limits.setLeftLimit(leftLimit);
    }

    /**
     * Get the left limit of the camera.
     * 
     * @return The limit, pixels from the left of the map, 0 by default.
     */
    public int getLeftLimit()
    {
        return limits.getLeftLimit();
    }

    /**
     * Get the right limit of the camera.
     * 
     * @return The limit, {@code mapW x 16 - 304}.
     */
    public int getRightLimit()
    {
        return limits.getRightLimit();
    }

    /**
     * Get the lower limit of the camera.
     * 
     * @return The limit, {@code mapH x 16 - 224}.
     */
    public int getLowerLimit()
    {
        return limits.getLowerLimit();
    }

    /**
     * Get the present forced speed.
     * 
     * @return The speed, 16.16 pixels by step.
     */
    public int getForce()
    {
        return currForceX;
    }

    /**
     * Get the earthquake.
     * 
     * @return The earthquake.
     */
    public Earthquake getEarthquake()
    {
        return earthquake;
    }

    /**
     * Get the width of the map.
     * 
     * @return The width, in pixels.
     */
    public int getMapWidth()
    {
        return limits.getMapWidth();
    }

    /**
     * Get the height of the map.
     * 
     * @return The height, in pixels.
     */
    public int getMapHeight()
    {
        return limits.getMapHeight();
    }

    /**
     * Copy what places a view, for the camera of another machine ({@link #show(int[])}).
     * 
     * @param state The numbers written, {@link #STATE} long.
     */
    public void copyTo(int[] state)
    {
        state[SCREEN_X] = screenX;
        state[SCREEN_Y] = screenY;
        state[HERO_COLUMN] = heroColumn;
        state[HERO_LINE] = heroLine;
        state[CENTER] = heroCenter;
        state[QUAKE_X] = earthquake.getOffsetX();
        state[QUAKE_Y] = earthquake.getOffsetY();
        state[LEFT_LIMIT] = limits.getLeftLimit();
        state[VIEW_LIMIT] = limits.getViewLimit();
        state[MOST_SHIFT] = limits.getMostShift();
    }

    /**
     * Show the camera of another machine, which places the view of this one whatever its size. Its limits must be
     * inside the map; the other numbers place a view that is kept in these limits.
     * 
     * @param state The numbers of {@link #copyTo(int[])}.
     * @throws IllegalStateException If the limits are not those of a camera of this map.
     */
    public void show(int[] state)
    {
        limits.show(state[LEFT_LIMIT], state[VIEW_LIMIT], state[MOST_SHIFT]);
        screenX = state[SCREEN_X];
        screenY = state[SCREEN_Y];
        heroColumn = state[HERO_COLUMN];
        heroLine = state[HERO_LINE];
        heroCenter = state[CENTER];
        earthquake.show(state[QUAKE_X], state[QUAKE_Y]);
    }

    /**
     * Get the column of the hero.
     * 
     * @return The column of its middle, in pixels from the left of the map.
     */
    public int getHeroColumn()
    {
        return heroColumn;
    }
}
