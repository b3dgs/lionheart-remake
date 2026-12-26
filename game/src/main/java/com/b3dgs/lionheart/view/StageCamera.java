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
    /**
     * Least of the most columns a view shows left of the picture of the original in the ride: those of the base view,
     * whatever the start.
     */
    private static final int RIDE_SHIFT = ViewShift.getX(ViewMode.BASE.getMaxWidth());
    /** Part of the vertical camera of the flight ({@code x 85 / 100}; camera-display.md, "Camera, vertical"). */
    private static final int FLIGHT_VERTICAL = 85;
    /** Hundred. */
    private static final int HUNDRED = 100;
    /** Most columns a view shows left of the picture of the original: those of {@link #FARTHEST}. */
    private static final int WIDEST_SHIFT = ViewShift.getX(FARTHEST.width());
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

    /** Width of the map, in pixels. */
    private int mapWidth;
    /** Height of the map, in pixels. */
    private int mapHeight;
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
    /** Drop of the vertical camera of the flight: the {@code dracheOffset} of a flying hero, else 0. */
    private int drop;
    /** Left limit of the camera, pixels: 0, or the one a boss part sets (camera-display.md, 9136 in 1_e). */
    private int leftLimit;
    /**
     * Lowest place of the picture of the original for the left of a view, pixels: {@link #leftLimit}, or a lower one
     * until the camera went far enough from a limit set in the play ({@link #setLeftLimit(int)}) or from the start of
     * the map of the airship ({@link #enter(int, int)}). It only goes up to the limit, with the camera, so it
     * never moves a view.
     */
    private int viewLimit;
    /** {@code true} for the camera of the ride of world 5. */
    private boolean ride;
    /** {@code true} in the map of the boss part of the ride: without a tile at its left, a view may start before it. */
    private boolean leftOpen;
    /** Most columns a view shows left of the picture of the original: fewer at the start of the ride. */
    private int mostShift = WIDEST_SHIFT;
    /** {@link #mostShift} at the start of the ride. */
    private int startShift = WIDEST_SHIFT;
    /** Camera of the logic at the start of the ride. */
    private int startX;
    /** Width of the view drawn at its last place, pixels: the forced scrolling holds the hero by its edges. */
    private int heldWidth = PlayerView.ORIGINAL_WIDTH;
    /** Columns of the map left of the picture of the original at the last place of the view drawn. */
    private int heldMargin = MARGIN_ONE;
    /** Column of the middle of the hero at the last step, pixels of the map. */
    private int heroColumn;
    /** Line of the feet of the hero at the last step, pixels of the map, downwards. */
    private int heroLine;

    /**
     * Create the camera of a map.
     * 
     * @param mapWidth The width of the map, in pixels.
     * @param mapHeight The height of the map, in pixels.
     */
    public StageCamera(int mapWidth, int mapHeight)
    {
        super();

        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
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
        mapWidth = width;
        mapHeight = height;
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
        leftLimit = 0;
        viewLimit = 0;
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
        screenX = limitX(x);
        screenY = limitY(y);
        realScreenX = screenX << FRACTION;
        currForceX = forceX;
        smartCenter = false;
        viewLimit = leftOpen ? Math.min(leftLimit, screenX - WIDEST_SHIFT) : leftLimit;
        mostShift = ride && !leftOpen ? Math.clamp(screenX, RIDE_SHIFT, WIDEST_SHIFT) : WIDEST_SHIFT;
        startShift = mostShift;
        startX = screenX;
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
        final int shift = mostShift;
        leftOpen = ride;
        start(x, y);
        mostShift = shift;
        startShift = shift;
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
        this.ride = ride;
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
        screenX = Math.max(leftLimit, camera);
        screenY = limitY(vertical(heroY, yWindow)) + climbOffset;
        openViews();
        heroColumn = (hero >> FRACTION) + HERO_MIDDLE;
        heroLine = heroY;
        return hero;
    }

    /**
     * Let the limits of the views follow the camera of the logic, never faster than it, so that no view moves by
     * itself: the lowest left of the views to the left limit, and in the ride the columns shown left of the picture of
     * the original by the part of the map covered since the start.
     */
    private void openViews()
    {
        viewLimit = Math.min(leftLimit, Math.max(viewLimit, screenX - WIDEST_SHIFT));
        if (mostShift < WIDEST_SHIFT && screenX > startX)
        {
            final int covered = (WIDEST_SHIFT - startShift) * (screenX - startX) / (getRightLimit() - startX);
            mostShift = Math.max(mostShift, startShift + covered);
        }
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
                                        getLow(heldWidth, heldMargin),
                                        getHigh(heldWidth, heldMargin));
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
     * Keep a horizontal camera in the limits.
     * 
     * @param x The camera.
     * @return The camera kept.
     */
    private int limitX(int x)
    {
        return Math.clamp(x, leftLimit, Math.max(leftLimit, getRightLimit()));
    }

    /**
     * Keep a vertical camera in the limits: the lower one, then the upper one.
     * 
     * @param y The camera.
     * @return The camera kept.
     */
    private int limitY(int y)
    {
        return Math.clamp(y, 0, Math.max(0, getLowerLimit()));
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
     * {@value #SIGHT_BOTTOM} under them; docs/remake/views.md, "Zoom").
     * 
     * @param view The view of the player.
     * @param margin The columns of the map left of the picture of the original: {@value #MARGIN_TWO} with two
     *            playfields, {@value #MARGIN_ONE} with one.
     */
    public void place(PlayerView view, int margin)
    {
        final int width = view.getWidth();
        final int height = view.getHeight();
        heldWidth = view.getBase().width();
        heldMargin = margin;
        int left = getStillLeft(width, margin);
        int top = getStillTop(height);
        if (width < heldWidth)
        {
            left = Math.clamp((long) see(left, heroColumn - SIGHT_SIDE, heroColumn + SIGHT_SIDE - width),
                              getLow(width, margin),
                              getHigh(width, margin));
            top = Math.clamp((long) see(top, heroLine - SIGHT_TOP, heroLine + SIGHT_BOTTOM - height),
                             getTopLow(height),
                             getTopHigh(height));
        }
        place(view.getCamera(), width, height, margin, left, top);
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
        return Math.max(least, Math.min(most, side));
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
        return size.width() <= mapWidth
               && size.height() <= mapHeight
               && (fitsWidth(size.width()) || !fitsWidth(view.getBase().width()));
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
        final int mapLow = getMapLow(margin);
        final int mapRight = Math.max(mapLow, mapWidth - width);
        final int mapBottom = Math.max(0, mapHeight - height);
        final int left = Math.clamp((long) stillLeft + earthquake.getOffsetX(), mapLow, mapRight);
        final int top = Math.clamp((long) stillTop + earthquake.getOffsetY(), 0, mapBottom);
        camera.setPosition(Scale.toMeters(left + width / 2.0), Scale.toMeters(mapHeight - top - height / 2.0));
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
        if (!ride)
        {
            return getStillLeft(width, margin);
        }
        final int own = Math.clamp((long) screenX + margin - ViewShift.getX(width),
                                   leftLimit + margin,
                                   Math.max(leftLimit + margin, getHigh(width, margin)));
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
    public int getOriginX(PlayerView view)
    {
        return getViewShiftX(view);
    }

    /**
     * Get the shift of a view from the view of the original for this camera: the one that keeps the proportion of the
     * hero ({@link ViewShift#getX(PlayerView)}), less at the start of the ride ({@link #setRide(boolean)}), except in
     * the flight, where it is {@value #FLIGHT_SHIFT}
     * (docs/game.md, "World 6 and the boss maps"). The flight starts at the left of the map and scrolls by itself, and
     * no view starts left of the picture of the original there: with a shift the view stood still until the camera of
     * the logic had moved by it (2 columns in a picture, the owner saw it in 7_1); the columns added go to the right,
     * ahead of the flight.
     * 
     * @param view The view.
     * @return The columns added left of the column of the original, 0 in the view of the original.
     */
    private int getViewShiftX(PlayerView view)
    {
        return getViewShiftX(view.getWidth());
    }

    /**
     * Get the shift of a view of a width from the view of the original for this camera, as
     * {@link #getViewShiftX(PlayerView)}.
     * 
     * @param width The width of the view, pixels.
     * @return The columns added left of the column of the original, 0 in the view of the original.
     */
    private int getViewShiftX(int width)
    {
        final int shift = ViewShift.getX(width);
        return Math.min(shift, flight ? FLIGHT_SHIFT : mostShift);
    }

    /**
     * Tell if a view of a width fits between the first and the last column the original can show: from the left limit
     * plus the margin to the right limit plus the margin and the width of the picture of the original.
     * 
     * @param width The width of the view, pixels.
     * @return {@code true} if it fits, else it is kept inside the map only.
     */
    private boolean fitsWidth(int width)
    {
        return (long) getRightLimit() + PlayerView.ORIGINAL_WIDTH - leftLimit >= width;
    }

    /**
     * Get the lowest left of a view inside the map: the left of the map, or with a left limit the column where the
     * picture of the original starts at that limit; lower until the views went that far ({@link #viewLimit}).
     * 
     * @param margin The columns of the map left of the picture of the original.
     * @return The lowest left, pixels of the map.
     */
    private int getMapLow(int margin)
    {
        return Math.min(viewLimit + margin, leftLimit > 0 ? leftLimit + margin : 0);
    }

    /**
     * Get the lowest left of a view of a width: the column where the picture of the original starts at the limit of
     * the views, or the left of the map ({@link #getMapLow(int)}) if the view does not fit ({@link #fitsWidth(int)}).
     * 
     * @param width The width of the view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @return The lowest left, pixels of the map.
     */
    private int getLow(int width, int margin)
    {
        return fitsWidth(width) ? viewLimit + margin : getMapLow(margin);
    }

    /**
     * Get the highest left of a view of a width: its right at the last column the original shows, or at the right of
     * the map if the view does not fit ({@link #fitsWidth(int)}), never left of the lowest left.
     * 
     * @param width The width of the view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @return The highest left, pixels of the map.
     */
    private int getHigh(int width, int margin)
    {
        final int high;
        if (fitsWidth(width))
        {
            high = getRightLimit() + margin + PlayerView.ORIGINAL_WIDTH - width;
        }
        else
        {
            high = Math.max(getMapLow(margin), mapWidth - width);
        }
        return high;
    }

    /**
     * Get the highest top of a view of a height kept below the line {@value #TOP}: its bottom at the bottom of the map,
     * never above the line 0.
     * 
     * @param height The height of the view, pixels.
     * @return The highest top, pixels from the top of the map.
     */
    private int getTopHigh(int height)
    {
        return Math.max(0, mapHeight - height);
    }

    /**
     * Get the lowest top of a view of a height: the line {@value #TOP}, or the line 0 for a map too low for it.
     * 
     * @param height The height of the view, pixels.
     * @return The lowest top, pixels from the top of the map.
     */
    private int getTopLow(int height)
    {
        return mapHeight - height >= TOP ? TOP : 0;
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
                          getLow(width, margin),
                          getHigh(width, margin));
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
                          getTopLow(height),
                          getTopHigh(height));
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
        this.leftLimit = leftLimit;
        viewLimit = Math.min(viewLimit, leftLimit);
    }

    /**
     * Get the left limit of the camera.
     * 
     * @return The limit, pixels from the left of the map, 0 by default.
     */
    public int getLeftLimit()
    {
        return leftLimit;
    }

    /**
     * Get the right limit of the camera.
     * 
     * @return The limit, {@code mapW x 16 - 304}.
     */
    public int getRightLimit()
    {
        return mapWidth - RIGHT;
    }

    /**
     * Get the lower limit of the camera.
     * 
     * @return The limit, {@code mapH x 16 - 224}.
     */
    public int getLowerLimit()
    {
        return mapHeight - BOTTOM;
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
        return mapWidth;
    }

    /**
     * Get the height of the map.
     * 
     * @return The height, in pixels.
     */
    public int getMapHeight()
    {
        return mapHeight;
    }
}
