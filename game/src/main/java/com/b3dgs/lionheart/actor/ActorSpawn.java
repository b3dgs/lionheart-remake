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
 * The inner window is the view of a camera. A record is created when its area touches the creation window of a camera
 * (the view and 16 pixels around) and the inner window of none, so nothing appears in sight of a player; there is no
 * limit of objects (requirement P8). An actor is removed when it is out of the window of removal of every camera (64
 * pixels around the view, 176 with {@link Placed#SMALL_WINDOW}, 640 with {@link Placed#LARGE_WINDOW}); its record may
 * then be created again, unless {@link Placed#INIT_ONLY_ONCE}. An actor ended by its own routine keeps its record used:
 * a pickup taken or an enemy killed does not come back. The parts of a chain are never removed for their distance.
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
    /** Value of the interpolation: the cameras at the end of the last step. */
    private static final double CURRENT = 1.0;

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
     * @param record The number of the record.
     * @return {@code true} if it is used.
     */
    public boolean isInitialized(int record)
    {
        final int index = getIndex(record);
        return index >= 0 && initialized[index];
    }

    /**
     * Get the object created from the level for a record.
     * 
     * @param record The number of the record.
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    public long getObject(int record)
    {
        final int index = getIndex(record);
        if (index < 0)
        {
            return World.NO_OBJECT;
        }
        return objects[index];
    }

    /**
     * Find a record by its number.
     * 
     * @param record The number of the record.
     * @return The record, {@code null} for none.
     */
    public Placed find(int record)
    {
        final int index = getIndex(record);
        if (index < 0)
        {
            return null;
        }
        return placement.records().get(index);
    }

    /**
     * Create the object of a record by another object, a generator ({@code InitGegner} with -1): at the place of the
     * record, refused if the area touches the view of a camera unless allowed. The record is not marked as used.
     * 
     * @param record The record.
     * @param inView {@code true} to create it even if its area is in a view.
     * @return The object, {@link World#NO_OBJECT} if refused.
     */
    public long generate(Placed record, boolean inView)
    {
        final ActorKind kind = actors.getSet().getEnemy(record.getEnemy());
        if (kind == null || !kind.getFactory().isAvailable() || !inView && touchesView(record, 0.0))
        {
            return World.NO_OBJECT;
        }
        return actors.create(kind, record, record.getX(), record.getTop());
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
    }

    /**
     * Get the index of a record.
     * 
     * @param record The number of the record.
     * @return The index, -1 for none.
     */
    private int getIndex(int record)
    {
        if (record < 0 || record >= indexes.length)
        {
            return -1;
        }
        return indexes[record];
    }

    /**
     * Create the records near the views, in the order of the file, with their attached records.
     */
    private void create()
    {
        final int size = placement.records().size();
        for (int i = 0; i < size; i++)
        {
            final Placed record = placement.records().get(i);
            final ActorKind kind = getKind(record);
            if (!initialized[i] && kind != null && isCreated(record))
            {
                createRecord(i, record, kind);
                attach(record);
            }
        }
    }

    /**
     * Tell if a record is created from the level in this step: near a view, in none unless at the start.
     * 
     * @param record The record.
     * @return {@code true} if it is created.
     */
    private boolean isCreated(Placed record)
    {
        final boolean near = !record.hasFlag(Placed.GENERATED_ONLY) && touchesView(record, CREATION);
        return near && (inside || !touchesView(record, 0.0));
    }

    /**
     * Get the kind of a record that can be created.
     * 
     * @param record The record.
     * @return The kind, {@code null} for a place without object or a behaviour not written yet.
     */
    private ActorKind getKind(Placed record)
    {
        final ActorKind kind = record.hasObject() ? actors.getSet().getEnemy(record.getEnemy()) : null;
        if (kind == null || !kind.getFactory().isAvailable())
        {
            return null;
        }
        return kind;
    }

    /**
     * Create the object of a record from the level.
     * 
     * @param index The index of the record.
     * @param record The record.
     * @param kind The kind.
     */
    private void createRecord(int index, Placed record, ActorKind kind)
    {
        objects[index] = actors.create(kind,
                                       record,
                                       record.getX(),
                                       record.getTop(),
                                       record.getDelay(),
                                       record.hasFlag(Placed.FORE_ENEMY));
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
     * Tell if the area of a record touches a window around the view of a camera, the limits included.
     * 
     * @param record The record.
     * @param margin The margin around the view, meters; 0 for the inner window, the view.
     * @return {@code true} if it touches the window of one camera.
     */
    private boolean touchesView(Placed record, double margin)
    {
        boolean touches = false;
        for (int i = 0; i < simulation.getCameraCount(); i++)
        {
            final CameraView view = simulation.getCamera(i).getView();
            final double left = view.getLeft(CURRENT) - margin;
            final double bottom = view.getBottom(CURRENT) - margin;
            final double right = view.getLeft(CURRENT) + view.getWidth(CURRENT) + margin;
            final double top = view.getBottom(CURRENT) + view.getHeight(CURRENT) + margin;
            touches |= record.getX() <= right
                       && record.getX() + record.getWidth() >= left
                       && record.getY() <= top
                       && record.getTop() >= bottom;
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
            final CameraView view = simulation.getCamera(i).getView();
            final double left = view.getLeft(CURRENT);
            final double bottom = view.getBottom(CURRENT);
            in |= x < left + view.getWidth(CURRENT)
                  && x + width > left
                  && y < bottom + view.getHeight(CURRENT)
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
     * Tell if an actor is out of the window of removal of every camera.
     * 
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it is far from every view.
     */
    private boolean isFar(long id, Actor actor)
    {
        final Placed record = actor.getRecord();
        final double margin;
        if (record.hasFlag(Placed.SMALL_WINDOW))
        {
            margin = REMOVAL_SMALL;
        }
        else if (record.hasFlag(Placed.LARGE_WINDOW))
        {
            margin = REMOVAL_LARGE;
        }
        else
        {
            margin = REMOVAL;
        }
        final Transformable transformable = actors.getTransformable(id);
        boolean far = true;
        for (int i = 0; i < simulation.getCameraCount(); i++)
        {
            final CameraView view = simulation.getCamera(i).getView();
            final double left = view.getLeft(CURRENT) - margin;
            final double bottom = view.getBottom(CURRENT) - margin;
            final double right = view.getLeft(CURRENT) + view.getWidth(CURRENT) + margin;
            final double top = view.getBottom(CURRENT) + view.getHeight(CURRENT) + margin;
            far &= transformable.getX() > right
                   || actors.getRight(id) < left
                   || transformable.getY() < bottom
                   || actors.getBottom(id) > top;
        }
        return far;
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
