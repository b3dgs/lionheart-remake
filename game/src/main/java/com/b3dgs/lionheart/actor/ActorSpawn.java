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
package com.b3dgs.lionheart.actor;

import java.util.Arrays;
import java.util.function.Predicate;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * The creation of the actors from the records of the stage near the views, and their removal far from them
 * (docs/reference/specs/objects.md, "Creation and drawing: DoGegner", "Windows", "Attached records"), at
 * {@link com.b3dgs.lionheart.core.Slots#SPAWN}, after the cameras of the last step.
 * 
 * <p>
 * The inner window is the window of the logic of a camera ({@link Simulation#getWindow(int)}): the widest view, the
 * same whatever the view drawn, which lies inside it (docs/remake/views.md, "Decisions", 1). A record is created
 * when its area touches the creation window of a camera (the window and 16 pixels around) and the inner window of
 * none, so nothing appears in sight of a player; there is no limit of objects (requirement P8). A record in sight is
 * still created when it was out of the creation window of the step before: a view that jumps more than 16 pixels in
 * a step (the flight of the cheat mode, owner 2026-12-21) creates what it reaches, as the original does with the
 * inner window of the step before (objects.md, "Creation and drawing: DoGegner"). An actor is removed when it is out
 * of the window of removal of every camera (64 pixels around the window, 176 with {@link Placed#SMALL_WINDOW}, 640
 * with {@link Placed#LARGE_WINDOW}); its record may then be created again, unless {@link Placed#INIT_ONLY_ONCE}. The
 * area of a record whose parts reach beyond it ({@link ActorFactory#getReach()}) is widened by its reach plus
 * {@link #CREATION} for both tests. An actor ended by its own routine keeps its record used: a pickup taken or an
 * enemy killed does not come back. The parts of a chain are never removed for their distance. An actor is heard
 * ({@link Actors#sound(long, int)}) while one of its pictures is in the window of a camera.
 * 
 * <p>
 * In world 6 ({@link #setFlight(boolean, double)}) the creation from the level has no vertical limit and the inner
 * window starts at x 0 (objects.md, "Windows"): a record is created when it touches the creation window at any height
 * and its left side is beyond the right side of the view of the step before, so the enemies of the flight come in from
 * the right, off screen, whatever the height of the hero; none comes from the left. Its windows of removal take {@code
 * camY = screenY x 85 / 100} for the top of the window of the original (objects.md, "Windows"): the window of removal
 * around the view is moved up by {@code screenY - camY} pixels, {@code screenY} the top of the window of the original
 * of the player ({@link #setWindow(int, double, double)}) from the top of the map.
 */
public final class ActorSpawn implements GameSystem
{
    /** Margin of the creation window around the view, 16 pixels. */
    public static final double CREATION = Scale.toMeters(16.0);
    /** Margin of the usual window of removal around the view, 64 pixels. */
    public static final double REMOVAL = Scale.toMeters(64.0);
    /** Margin of the small window of removal around the view, 176 pixels. */
    public static final double REMOVAL_SMALL = Scale.toMeters(176.0);
    /** Margin of the large window of removal around the view, 640 pixels. */
    public static final double REMOVAL_LARGE = Scale.toMeters(640.0);
    /** Width of the inner window of the original from {@code screenX}, 336 pixels (objects.md, "Windows"). */
    public static final double WINDOW_WIDTH = Scale.toMeters(336.0);
    /** Height of the inner window of the original from {@code screenY}, 224 pixels (objects.md, "Windows"). */
    public static final double WINDOW_HEIGHT = Scale.toMeters(224.0);
    /** Numerator of {@code camY} from {@code screenY} in world 6 (objects.md, "Windows"). */
    private static final int FLIGHT_CAMERA_NUMERATOR = 85;
    /** Denominator of {@code camY} from {@code screenY} in world 6. */
    private static final int FLIGHT_CAMERA_DENOMINATOR = 100;

    /** The actors. */
    private final Actors actors;
    /** The play. */
    private final Simulation simulation;
    /** The world. */
    private final World world;
    /** The placement, {@code null} for none. */
    private PlacementFile placement;
    /** The index of each record by its number, -1 for none. */
    private int[] indexes = new int[0];
    /** The object created from the level for each record, {@link World#NO_OBJECT} for none. */
    private long[] objects = new long[0];
    /** {@code true} for each record created from the level and not removed for its distance. */
    private boolean[] initialized = new boolean[0];
    /** {@code true} when the records may be created inside the views: at the start and at a restart. */
    private boolean inside = true;
    /** The kinds kept out of the play. */
    private Predicate<ActorKind> held = kind -> false;
    /** The kinds kept out of it before, created in the views if they are near. */
    private Predicate<ActorKind> freed = kind -> false;
    /** {@code true} for the windows of the creation and of the removal of world 6. */
    private boolean flight;
    /** Top of the map in world 6, meters, y upwards: the origin of {@code screenY}. */
    private double mapTop;
    /** Width of the level when nothing is far inside it, meters, 0 for the windows of removal of the views. */
    private double levelWidth;
    /** Height of the level when nothing is far inside it, meters. */
    private double levelHeight;
    /** Left of the inner window of the original of each player, meters. */
    private double[] windowLeft = new double[0];
    /** Top of the inner window of the original of each player, meters, y upwards. */
    private double[] windowTop = new double[0];
    /** Left of the view of each camera in the last step, meters. */
    private double[] innerLeft = new double[0];
    /** Bottom of the view of each camera in the last step, meters. */
    private double[] innerBottom = new double[0];
    /** Right of the view of each camera in the last step, meters. */
    private double[] innerRight = new double[0];
    /** Top of the view of each camera in the last step, meters. */
    private double[] innerTop = new double[0];
    /** Number of views kept from the last step, 0 for none: the views of this step are taken. */
    private int innerCount;

    /**
     * Create the spawn of the actors.
     * 
     * @param actors The actors.
     */
    ActorSpawn(Actors actors)
    {
        super();

        this.actors = actors;
        simulation = actors.getSimulation();
        world = simulation.getWorld();
    }

    /**
     * Set the records of the stage: they are created near the views from the next step on, inside them the first time.
     * 
     * @param placement The placement of the stage.
     */
    public void setPlacement(PlacementFile placement)
    {
        this.placement = placement;
        final int size = placement.records().size();
        int last = 0;
        for (int i = 0; i < size; i++)
        {
            last = Math.max(last, placement.records().get(i).getRecord());
        }
        indexes = new int[last + 1];
        Arrays.fill(indexes, -1);
        for (int i = 0; i < size; i++)
        {
            indexes[placement.records().get(i).getRecord()] = i;
        }
        objects = new long[size];
        Arrays.fill(objects, World.NO_OBJECT);
        initialized = new boolean[size];
        inside = true;
    }

    /**
     * Use the windows of world 6, or not (objects.md, "Windows"): no vertical limit for the creation from the level, an
     * inner window from x 0, and the windows of removal from {@code camY = screenY x 85 / 100}.
     * 
     * @param flight {@code true} in a stage of the flight.
     * @param mapTop The top of the map, meters, y upwards: {@code screenY} is counted down from it.
     */
    public void setFlight(boolean flight, double mapTop)
    {
        this.flight = flight;
        this.mapTop = mapTop;
    }

    /**
     * Keep kinds out of the play: their records are not created from the level until {@link #free()}.
     * 
     * @param kinds The kinds.
     */
    public void hold(Predicate<ActorKind> kinds)
    {
        held = kinds;
    }

    /**
     * Give back the kinds kept out of the play: a record near a view is created at once, inside it too.
     */
    public void free()
    {
        freed = held;
        held = kind -> false;
    }

    /**
     * Keep the actors of the whole level, whatever the views: they are removed out of the level and its margin only
     * (docs/remake/battle.md, "Waves"): the enemies of an arena come from its sides and look for the hero.
     * 
     * @param width The width of the level, meters.
     * @param height The height of the level, meters.
     */
    public void setWholeLevel(double width, double height)
    {
        levelWidth = width;
        levelHeight = height;
    }

    /**
     * Set the inner window of the original of a player in this step (objects.md, "Windows": {@code screenX},
     * {@code screenY}, 336 x 224 pixels), whatever the size of his view: the generators that create even in view
     * wait for it.
     * 
     * @param player The index of the player.
     * @param left The left of the window, meters.
     * @param top The top of the window, meters, y upwards.
     */
    public void setWindow(int player, double left, double top)
    {
        if (player >= windowLeft.length)
        {
            windowLeft = Arrays.copyOf(windowLeft, player + 1);
            windowTop = Arrays.copyOf(windowTop, player + 1);
        }
        windowLeft[player] = left;
        windowTop[player] = top;
    }

    /**
     * Tell if the area of a record touches the inner window of the original of a player plus a margin, the limits
     * included; without a window set, the view of a camera plus the margin.
     * 
     * @param placed The record.
     * @param margin The margin around the window, meters.
     * @return {@code true} if it touches the window of one player.
     */
    public boolean touchesWindow(Placed placed, double margin)
    {
        if (windowLeft.length == 0)
        {
            return touchesView(placed, margin);
        }
        boolean touches = false;
        for (int i = 0; i < windowLeft.length; i++)
        {
            touches |= placed.getX() <= windowLeft[i] + WINDOW_WIDTH + margin
                       && placed.getX() + placed.getWidth() >= windowLeft[i] - margin
                       && placed.getY() <= windowTop[i] + margin
                       && placed.getTop() >= windowTop[i] - WINDOW_HEIGHT - margin;
        }
        return touches;
    }

    /**
     * Get the margin of the window of removal of a record.
     * 
     * @param placed The record.
     * @return {@link #REMOVAL_SMALL} with {@link Placed#SMALL_WINDOW}, {@link #REMOVAL_LARGE} with
     *         {@link Placed#LARGE_WINDOW}, else {@link #REMOVAL}.
     */
    public static double getRemovalMargin(Placed placed)
    {
        final double margin;
        if (placed.hasFlag(Placed.SMALL_WINDOW))
        {
            margin = REMOVAL_SMALL;
        }
        else if (placed.hasFlag(Placed.LARGE_WINDOW))
        {
            margin = REMOVAL_LARGE;
        }
        else
        {
            margin = REMOVAL;
        }
        return margin;
    }

    /**
     * Get the widening of the area of a record by the reach of its parts.
     * 
     * @param placed The record.
     * @return The reach plus {@link #CREATION}, meters, 0 without reach.
     */
    double getWidening(Placed placed)
    {
        final ActorKind kind = placed.hasObject() ? actors.getSet().getEnemy(placed.getEnemy()) : null;
        final double reach = kind == null ? 0.0 : kind.getFactory().getReach().applyAsDouble(placed, actors.getSet());
        return reach > 0.0 ? reach + CREATION : 0.0;
    }

    /**
     * Restart the stage after a death (objects.md, "Record"): every actor is removed; the records of the actors alive
     * may be created again, those of the actors ended by their own routine stay used. The next creation may happen
     * inside the views.
     * 
     * @param all {@code true} to create every record again, as at each restart in world 7 and on the ride.
     */
    public void restart(boolean all)
    {
        for (int i = 0; i < objects.length; i++)
        {
            if (all || world.isAlive(objects[i]) || world.isPending(objects[i]))
            {
                initialized[i] = false;
            }
            objects[i] = World.NO_OBJECT;
        }
        actors.removeAll();
        inside = true;
    }

    /**
     * Tell if a record is created from the level and not removed for its distance ({@code ALREADY_INITIALIZED}).
     * 
     * @param number The number of the record.
     * @return {@code true} if it is used.
     */
    public boolean isInitialized(int number)
    {
        final int index = getIndex(number);
        return index >= 0 && initialized[index];
    }

    /**
     * Get the object created from the level for a record.
     * 
     * @param number The number of the record.
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    public long getObject(int number)
    {
        final int index = getIndex(number);
        if (index < 0)
        {
            return World.NO_OBJECT;
        }
        return objects[index];
    }

    /**
     * Find a record by its number.
     * 
     * @param number The number of the record.
     * @return The record, {@code null} for none.
     */
    public Placed find(int number)
    {
        final int index = getIndex(number);
        if (index < 0)
        {
            return null;
        }
        return placement.records().get(index);
    }

    /**
     * Create the object of a record by another object, a generator (objects.md, "InitGegner", with -1): at the place of
     * the record, refused if its own area, not widened by the reach of its parts, touches the view of a camera unless
     * allowed. The record is not marked as used.
     * 
     * @param placed The record.
     * @param inView {@code true} to create it even if its area is in a view.
     * @return The object, {@link World#NO_OBJECT} if refused.
     */
    public long generate(Placed placed, boolean inView)
    {
        final ActorKind kind = actors.getSet().getEnemy(placed.getEnemy());
        if (kind == null || !inView && touchesView(placed, 0.0, 0.0, false))
        {
            return World.NO_OBJECT;
        }
        return actors.create(kind, placed, placed.getX(), placed.getTop());
    }

    @Override
    public void update(double stepSeconds)
    {
        actors.compact();
        updateVisible();
        remove();
        if (placement != null && simulation.getCameraCount() > 0)
        {
            create();
            inside = false;
        }
        keepViews();
    }

    /**
     * Keep the view of each camera of this step, for the creation of the next step.
     */
    private void keepViews()
    {
        final int count = simulation.getCameraCount();
        if (innerLeft.length < count)
        {
            innerLeft = new double[count];
            innerBottom = new double[count];
            innerRight = new double[count];
            innerTop = new double[count];
        }
        for (int i = 0; i < count; i++)
        {
            final CameraView view = simulation.getWindow(i);
            innerLeft[i] = view.getLeft();
            innerBottom[i] = view.getBottom();
            innerRight[i] = view.getLeft() + view.getWidth();
            innerTop[i] = view.getBottom() + view.getHeight();
        }
        innerCount = count;
    }

    /**
     * Tell if the area of a record, widened by its reach, touches the creation window of a camera in the last step,
     * the limits included; {@code true} when no view is kept or a camera was added. In world 6 the window is the inner
     * window of the last step, from x 0 and without vertical limit (objects.md, "Creation and drawing: DoGegner").
     * 
     * @param placed The record.
     * @return {@code true} if it touches the creation window of one camera of the last step.
     */
    private boolean touchedBefore(Placed placed)
    {
        if (innerCount != simulation.getCameraCount())
        {
            return true;
        }
        final double widening = getWidening(placed);
        final double margin = flight ? widening : widening + CREATION;
        boolean touches = false;
        for (int i = 0; i < innerCount; i++)
        {
            touches |= touchesSides(placed, innerLeft[i], innerRight[i], margin, flight)
                       && (flight || touchesHeight(placed, innerBottom[i], innerTop[i], margin));
        }
        return touches;
    }

    /**
     * Tell if the area of a record touches the sides of a window, the limits included.
     * 
     * @param placed The record.
     * @param left The left of the view, meters.
     * @param right The right of the view, meters.
     * @param margin The margin around the view, meters.
     * @param fromZero {@code true} for a window that starts at x 0, the inner window of world 6.
     * @return {@code true} if it is between the sides.
     */
    private static boolean touchesSides(Placed placed, double left, double right, double margin, boolean fromZero)
    {
        return placed.getX() <= right + margin && (fromZero || placed.getX() + placed.getWidth() >= left - margin);
    }

    /**
     * Tell if the area of a record touches the height of a window, the limits included.
     * 
     * @param placed The record.
     * @param bottom The bottom of the view, meters.
     * @param top The top of the view, meters.
     * @param margin The margin around the view, meters.
     * @return {@code true} if it is between the bottom and the top.
     */
    private static boolean touchesHeight(Placed placed, double bottom, double top, double margin)
    {
        return placed.getY() <= top + margin && placed.getTop() >= bottom - margin;
    }

    /**
     * Get the index of a record.
     * 
     * @param number The number of the record.
     * @return The index, -1 for none.
     */
    private int getIndex(int number)
    {
        if (number < 0 || number >= indexes.length)
        {
            return -1;
        }
        return indexes[number];
    }

    /**
     * Create the records near the views, in the order of the file, with their attached records.
     */
    private void create()
    {
        final int size = placement.records().size();
        for (int i = 0; i < size; i++)
        {
            final Placed placed = placement.records().get(i);
            final ActorKind kind = getKind(placed);
            if (!initialized[i] && kind != null && isCreated(placed, kind))
            {
                createRecord(i, placed, kind);
                attach(placed);
            }
        }
    }

    /**
     * Tell if a record is created from the level in this step, its kind not kept out of the play; one that was is
     * created as soon as it is near a view.
     * 
     * @param placed The record.
     * @param kind Its kind.
     * @return {@code true} if it is created.
     */
    private boolean isCreated(Placed placed, ActorKind kind)
    {
        final boolean back = freed.test(kind) && touchesView(placed, CREATION);
        return !held.test(kind) && (back || isCreated(placed));
    }

    /**
     * Tell if a record is created from the level in this step: near a view, in none unless at the start or out of the
     * creation windows of the step before; in world 6 near a view at any height and out of the inner window of the step
     * before, from x 0.
     * 
     * @param placed The record.
     * @return {@code true} if it is created.
     */
    private boolean isCreated(Placed placed)
    {
        final boolean created;
        if (placed.hasFlag(Placed.GENERATED_ONLY))
        {
            created = false;
        }
        else if (flight)
        {
            created = touchesView(placed, CREATION, getWidening(placed), true) && (inside || !touchedBefore(placed));
        }
        else
        {
            created = touchesView(placed, CREATION) && (inside || !touchesView(placed, 0.0) || !touchedBefore(placed));
        }
        return created;
    }

    /**
     * Get the kind of a record that can be created.
     * 
     * @param placed The record.
     * @return The kind, {@code null} for a place without object.
     */
    private ActorKind getKind(Placed placed)
    {
        return placed.hasObject() ? actors.getSet().getEnemy(placed.getEnemy()) : null;
    }

    /**
     * Create the object of a record from the level.
     * 
     * @param index The index of the record.
     * @param placed The record.
     * @param kind The kind.
     */
    private void createRecord(int index, Placed placed, ActorKind kind)
    {
        objects[index] = actors.create(kind,
                                       placed,
                                       placed.getX(),
                                       placed.getTop(),
                                       placed.getDelay(),
                                       placed.hasFlag(Placed.FORE_ENEMY));
        initialized[index] = true;
    }

    /**
     * Follow the records attached to a record created from the level (objects.md, "Attached records"): each is
     * created wherever it is, or started again if it lives, until the circle closes or a record only a generator
     * creates.
     * 
     * @param first The record created.
     */
    private void attach(Placed first)
    {
        Placed next = find(first.getAttached());
        int left = placement.records().size();
        while (next != null
               && next.getRecord() != first.getRecord()
               && !next.hasFlag(Placed.GENERATED_ONLY)
               && left > 0)
        {
            final int index = getIndex(next.getRecord());
            final ActorKind kind = getKind(next);
            if (!initialized[index] && kind != null)
            {
                createRecord(index, next, kind);
            }
            else if (world.isAlive(objects[index]))
            {
                actors.restart(objects[index]);
            }
            next = find(next.getAttached());
            left--;
        }
    }

    /**
     * Tell if the area of a record, widened by its reach, touches a window around the view of a camera, the limits
     * included.
     * 
     * @param placed The record.
     * @param around The margin around the view, meters; 0 for the inner window, the view.
     * @return {@code true} if it touches the window of one camera.
     */
    private boolean touchesView(Placed placed, double around)
    {
        return touchesView(placed, around, getWidening(placed), false);
    }

    /**
     * Tell if the area of a record, widened by a reach, touches a window around the view of a camera, the limits
     * included. The refusal of a generator (objects-common.md, "Type 13: generator", point 5) tests the area of the
     * attached record alone, not widened by the reach of its parts.
     * 
     * @param placed The record.
     * @param around The margin around the view, meters; 0 for the inner window, the view.
     * @param widening The widening of the area of the record, meters, 0 for its area alone.
     * @param level {@code true} for the creation from the level, without vertical limit in world 6.
     * @return {@code true} if it touches the window of one camera.
     */
    private boolean touchesView(Placed placed, double around, double widening, boolean level)
    {
        final double margin = around + widening;
        boolean touches = false;
        for (int i = 0; i < simulation.getCameraCount(); i++)
        {
            final CameraView view = simulation.getWindow(i);
            final double left = view.getLeft();
            final double bottom = view.getBottom();
            final double right = left + view.getWidth();
            final double top = bottom + view.getHeight();
            touches |= touchesSides(placed, left, right, margin, false)
                       && (flight && level || touchesHeight(placed, bottom, top, margin));
        }
        return touches;
    }

    /**
     * Update the visibility of the actors: one of their pictures in a view.
     */
    private void updateVisible()
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (world.isAlive(id))
            {
                final Actor actor = actors.get(id);
                final Transformable transformable = actors.getTransformable(id);
                final double left = transformable.getX() + actor.getOffsetX();
                final double top = transformable.getY() + actor.getOffsetY();
                final ActorSheet sheet = actor.getKind().getSheet();
                actor.setVisible(isInView(left, top - sheet.cellHeight(), sheet.cellWidth(), sheet.cellHeight()));
            }
        }
    }

    /**
     * Tell if an area overlaps the view of a camera.
     * 
     * @param x The left, meters.
     * @param y The bottom, meters.
     * @param width The width, meters.
     * @param height The height, meters.
     * @return {@code true} if it overlaps the view of one camera.
     */
    private boolean isInView(double x, double y, double width, double height)
    {
        boolean in = false;
        for (int i = 0; i < simulation.getCameraCount(); i++)
        {
            final CameraView view = simulation.getWindow(i);
            final double left = view.getLeft();
            final double bottom = view.getBottom();
            in |= x < left + view.getWidth()
                  && x + width > left
                  && y < bottom + view.getHeight()
                  && y + height > bottom;
        }
        return in;
    }

    /**
     * Remove the actors far from every view.
     */
    private void remove()
    {
        if (simulation.getCameraCount() == 0)
        {
            return;
        }
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (world.isAlive(id))
            {
                final Actor actor = actors.get(id);
                if (actor.getDelay() >= 0 && !actor.has(Actor.CHAIN) && !actor.isErased() && isFar(id, actor))
                {
                    removeFar(id, actor);
                }
            }
        }
    }

    /**
     * Tell if an actor, widened by the reach of its parts, is out of the window of removal of every camera.
     * 
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it is far from every view.
     */
    private boolean isFar(long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        final double margin = getRemovalMargin(placed) + getWidening(placed);
        if (levelWidth > 0.0)
        {
            return isOut(id, -margin, -margin, levelWidth + margin, levelHeight + margin);
        }
        boolean far = true;
        for (int i = 0; i < simulation.getCameraCount(); i++)
        {
            final CameraView view = simulation.getWindow(i);
            final double shift = getFlightShift(i);
            final double left = view.getLeft() - margin;
            final double bottom = view.getBottom() + shift - margin;
            final double right = view.getLeft() + view.getWidth() + margin;
            final double top = view.getBottom() + view.getHeight() + shift + margin;
            far &= isOut(id, left, bottom, right, top);
        }
        return far;
    }

    /**
     * Tell if an actor is out of an area.
     * 
     * @param id The object.
     * @param left The left of the area, meters.
     * @param bottom The bottom of the area, meters.
     * @param right The right of the area, meters.
     * @param top The top of the area, meters.
     * @return {@code true} if it is out of it.
     */
    private boolean isOut(long id, double left, double bottom, double right, double top)
    {
        final Transformable transformable = actors.getTransformable(id);
        return transformable.getX() > right
               || actors.getRight(id) < left
               || transformable.getY() < bottom
               || actors.getBottom(id) > top;
    }

    /**
     * Get the rise of the window of removal of a player in world 6 (objects.md, "Windows": {@code camY = screenY x 85 /
     * 100}, unsigned): {@code screenY - camY} pixels, {@code screenY} the top of the window of the original of the
     * player from the top of the map.
     * 
     * @param player The index of the player.
     * @return The rise, meters; 0 out of world 6 or without a window set.
     */
    private double getFlightShift(int player)
    {
        if (!flight || player >= windowTop.length)
        {
            return 0.0;
        }
        final int screenY = Math.max(0, (int) Math.round(Scale.toPixels(mapTop - windowTop[player])));
        final int camY = screenY * FLIGHT_CAMERA_NUMERATOR / FLIGHT_CAMERA_DENOMINATOR;
        return Scale.toMeters((double) screenY - camY);
    }

    /**
     * Remove an actor for its distance, with its chain: its record may be created again, unless only once.
     * 
     * @param id The object.
     * @param actor Its trait.
     */
    private void removeFar(long id, Actor actor)
    {
        long part = actor.getChainNext();
        while (part != World.NO_OBJECT && world.isAlive(part))
        {
            final long next = actors.get(part).getChainNext();
            actors.erase(part);
            part = next;
        }
        actors.erase(id);
        final int index = getIndex(actor.getRecord().getRecord());
        if (index >= 0)
        {
            if (!actor.getRecord().hasFlag(Placed.INIT_ONLY_ONCE))
            {
                initialized[index] = false;
            }
            if (objects[index] == id)
            {
                objects[index] = World.NO_OBJECT;
            }
        }
    }
}
