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
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;

/**
 * The actors of a play: their trait in the world of the {@link Simulation}, the step of their behaviours, their
 * contacts with the heroes, their creation near the views and their end (docs/reference/specs/objects.md). Created
 * once per play by the scene, with the kinds of the stage ({@link ActorSet}) and its cells ({@link Cells}).
 * 
 * <p>
 * Systems, in the world of the play:
 * <ol>
 * <li>{@link Slots#ACTORS}: each actor, in the order of creation, sees the contacts and strokes of the last step, then
 * runs its behaviour unless its initial delay runs, and gets its motion and its box;</li>
 * <li>{@link Slots#PICKUPS}: the contacts of the heroes with the actors found by the collision of this step, and the
 * hero standing on each actor that can be walked on, seen in the next step;</li>
 * <li>{@link Slots#SPAWN}: {@link ActorSpawn}, creation from the records near the views and removal far from them.</li>
 * </ol>
 * The actors find the heroes only through {@link Simulation#getHero(int)}, whatever the number of players.
 */
public final class Actors
{
    /** Effect of an explosion (objects-common.md, "End of an object"). */
    public static final int SOUND_EXPLOSION = 12;
    /** Initial delay of an object created by another: neither drawn nor touched before its second step. */
    public static final int CREATED_DELAY = -2;
    /** Widest box replaced by a small explosion, 16 pixels. */
    private static final double SMALL_WIDTH = Scale.toMeters(16.0);
    /** Half of a small explosion, 8 pixels. */
    private static final double SMALL_HALF = Scale.toMeters(8.0);
    /** Half of a big explosion, 16 pixels. */
    private static final double BIG_HALF = Scale.toMeters(16.0);
    /** Distance under which a hero stands on an actor, half a pixel. */
    private static final double STANDING = Scale.toMeters(0.5);
    /** Actors ready at the start. */
    private static final int CAPACITY = 256;
    /** Initial number of creations waiting for the flush. */
    private static final int PENDING = 16;

    /** The play. */
    private final Simulation simulation;
    /** The world of the play. */
    private final World world;
    /** The actors. */
    private final TraitStorage<Actor> actorStorage;
    /** The positions. */
    private final TraitStorage<Transformable> transformables;
    /** The speeds. */
    private final TraitStorage<Movable> movables;
    /** The boxes. */
    private final TraitStorage<Collidable> collidables;
    /** The kinds of the stage, then of its boss part when it has a set of its own. */
    private ActorSet set;
    /** The cells of the level, {@code null} for none. */
    private final Cells cells;
    /** The search of the ground. */
    private final ActorGround ground;
    /** The creation and removal near the views. */
    private final ActorSpawn spawn;
    /** The body of the heroes for the contacts. */
    private HeroBody body;
    /** The actors in the order of creation, the first {@link #count}. */
    private long[] order = new long[CAPACITY];
    /** Number of actors in the order. */
    private int count;
    /** Last order of creation given. */
    private long sequence;
    /** The farthest checkpoint reached, {@code null} for none. */
    private Placed checkpoint;
    /** {@code true} if the next debris goes to the right (objects-common.md, "Type 15", 3.4). */
    private boolean debrisRight;
    /** The states shared by the actors of a package, by their class. */
    private final Map<Class<?>, Object> shared = new HashMap<>();
    /** The objects created and waiting for the flush, the first {@link #pendingCount}. */
    private long[] pendingIds = new long[PENDING];
    /** Their actors. */
    private Actor[] pendingActors = new Actor[PENDING];
    /** Their positions. */
    private Transformable[] pendingPlaces = new Transformable[PENDING];
    /** Their boxes. */
    private Collidable[] pendingBoxes = new Collidable[PENDING];
    /** The number of the creations kept. */
    private int pendingCount;
    /** Players of the vertical window ({@code yWindow}) set in the pass running, one bit by player. */
    private int windowsNext;
    /** Players of the vertical window set in the last pass, read by the cameras, one bit by player. */
    private int windows;
    /** Passes over the actors since the start of the play. */
    private long steps;

    /**
     * Create the actors of a play and add their systems to its world.
     * 
     * @param simulation The play.
     * @param set The kinds of the stage.
     * @param cells The cells of the level, {@code null} for none.
     */
    public Actors(Simulation simulation, ActorSet set, Cells cells)
    {
        super();

        this.simulation = simulation;
        this.set = set;
        this.cells = cells;
        world = simulation.getWorld();
        actorStorage = world.register(Actor.TYPE);
        transformables = simulation.getTransformables();
        movables = simulation.getMovables();
        collidables = simulation.getCollidables();
        ground = new ActorGround(simulation.getCollision());
        spawn = new ActorSpawn(this);
        body = new BoxBody(transformables, collidables);
        world.addSystem(this::step, Slots.ACTORS);
        world.addSystem(this::contacts, Slots.PICKUPS);
        world.addSystem(spawn, Slots.SPAWN);
    }

    /**
     * Give the body of the heroes for their contacts with the actors, the one of the specs, which the fight knows
     * (kneeling, hanging). Without it, the box of collision of each hero.
     * 
     * @param body The body of the heroes.
     */
    public void setHeroBody(HeroBody body)
    {
        this.body = body;
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    public Simulation getSimulation()
    {
        return simulation;
    }

    /**
     * Get the storage of the actors.
     * 
     * @return The storage.
     */
    public TraitStorage<Actor> getActors()
    {
        return actorStorage;
    }

    /**
     * Get the kinds of the stage.
     * 
     * @return The kinds.
     */
    public ActorSet getSet()
    {
        return set;
    }

    /**
     * Give the kinds of the boss part with a set of its own ({@code monster}, game-loop.md, "Boss sets"): the records
     * of its placement and the objects created from then on take their kinds from it.
     * 
     * @param set The kinds of the boss part.
     */
    public void setSet(ActorSet set)
    {
        this.set = set;
    }

    /**
     * Get the passes over the actors since the start of the play: in world 6, where a frame of the original has two
     * steps (objects-castle-flight.md, "Units"), an odd count is the first step of a frame.
     * 
     * @return The count, 0 before the first pass.
     */
    public long getSteps()
    {
        return steps;
    }

    /**
     * Get the cells of the level.
     * 
     * @return The cells, {@code null} for none.
     */
    public Cells getCells()
    {
        return cells;
    }

    /**
     * Get the search of the ground.
     * 
     * @return The search, shared by the actors.
     */
    public ActorGround getGround()
    {
        return ground;
    }

    /**
     * Get the creation and the removal near the views.
     * 
     * @return The spawn.
     */
    public ActorSpawn getSpawn()
    {
        return spawn;
    }

    /**
     * Get the randomness of the play.
     * 
     * @return The randomness of the world.
     */
    public RandomSource getRandom()
    {
        return simulation.getRandom();
    }

    /**
     * Get the position of an actor.
     * 
     * @param id The object, alive or created in this step.
     * @return Its position.
     */
    public Transformable getTransformable(long id)
    {
        final int index = findPending(id);
        return index < 0 ? transformables.get(id) : pendingPlaces[index];
    }

    /**
     * Get the actor of an object. An actor created in this step is seen before the flush, so that its creator gives it
     * its picture and its bits at once.
     * 
     * @param id The object, alive or created in this step.
     * @return Its trait.
     */
    public Actor get(long id)
    {
        final int index = findPending(id);
        return index < 0 ? actorStorage.get(id) : pendingActors[index];
    }

    /**
     * Tell if an object is an actor that lives or waits for the flush of its creation, and is not erased.
     * 
     * @param id The object, {@link World#NO_OBJECT} for none.
     * @return {@code true} if it is there.
     */
    public boolean exists(long id)
    {
        final boolean alive = world.isAlive(id) && actorStorage.has(id);
        final boolean there = id != World.NO_OBJECT && (alive || findPending(id) >= 0);
        return there && !get(id).isErased();
    }

    /**
     * Find the hero an actor looks at: the nearest living hero by the sum of the distances on both axes, whatever the
     * number of players (docs/game.md, "Open points", "Hero of the actors").
     * 
     * @param id The actor.
     * @return The hero, {@link World#NO_OBJECT} for none.
     */
    public long findHero(long id)
    {
        final Transformable self = getTransformable(id);
        long found = World.NO_OBJECT;
        double best = Double.POSITIVE_INFINITY;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            if (hero != World.NO_OBJECT && world.isAlive(hero))
            {
                final Transformable place = transformables.get(hero);
                final double distance = Math.abs(place.getX() - self.getX()) + Math.abs(place.getY() - self.getY());
                if (distance < best)
                {
                    best = distance;
                    found = hero;
                }
            }
        }
        return found;
    }

    /**
     * Find a creation of this step.
     * 
     * @param id The object.
     * @return Its index in the creations, -1 if it is not waiting for the flush.
     */
    private int findPending(long id)
    {
        if (world.isPending(id))
        {
            for (int i = 0; i < pendingCount; i++)
            {
                if (pendingIds[i] == id)
                {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Keep a creation until its flush, after forgetting those flushed.
     * 
     * @param id The object.
     * @param actor Its actor.
     * @param place Its position.
     * @param box Its box.
     */
    private void addPending(long id, Actor actor, Transformable place, Collidable box)
    {
        int kept = 0;
        for (int i = 0; i < pendingCount; i++)
        {
            if (world.isPending(pendingIds[i]))
            {
                pendingIds[kept] = pendingIds[i];
                pendingActors[kept] = pendingActors[i];
                pendingPlaces[kept] = pendingPlaces[i];
                pendingBoxes[kept] = pendingBoxes[i];
                kept++;
            }
        }
        for (int i = kept; i < pendingCount; i++)
        {
            pendingActors[i] = null;
            pendingPlaces[i] = null;
            pendingBoxes[i] = null;
        }
        pendingCount = kept;
        if (pendingCount == pendingIds.length)
        {
            final int length = pendingIds.length * 2;
            pendingIds = Arrays.copyOf(pendingIds, length);
            pendingActors = Arrays.copyOf(pendingActors, length);
            pendingPlaces = Arrays.copyOf(pendingPlaces, length);
            pendingBoxes = Arrays.copyOf(pendingBoxes, length);
        }
        pendingIds[pendingCount] = id;
        pendingActors[pendingCount] = actor;
        pendingPlaces[pendingCount] = place;
        pendingBoxes[pendingCount] = box;
        pendingCount++;
    }

    /**
     * Get the box of an actor.
     * 
     * @param id The object, alive or created in this step.
     * @return Its box.
     */
    private Collidable getBox(long id)
    {
        final int index = findPending(id);
        return index < 0 ? collidables.get(id) : pendingBoxes[index];
    }

    /**
     * Copy the actors to draw, in the order of drawing (objects.md, "Draw order"): alive, shown.
     * 
     * @param buffer The buffer, at least {@link #getCount()} long.
     * @return The number of actors copied.
     */
    public int copyDrawn(long[] buffer)
    {
        int drawn = 0;
        for (int i = 0; i < count; i++)
        {
            final long id = order[i];
            if (world.isAlive(id) && actorStorage.get(id).isShown())
            {
                buffer[drawn] = id;
                drawn++;
            }
        }
        DrawOrder.sort(actorStorage, buffer, drawn);
        return drawn;
    }

    /**
     * Get the number of actors created and not yet forgotten.
     * 
     * @return The number, alive or waiting for the flush.
     */
    public int getCount()
    {
        return count;
    }

    /**
     * Get an actor in the order of creation.
     * 
     * @param index The index, from 0 to {@link #getCount()}.
     * @return The object, alive or waiting for the flush.
     */
    public long getOrdered(int index)
    {
        return order[index];
    }

    /**
     * Create an actor by another object ({@code InitGegner}): placed in this step, it runs in the next one and is
     * shown from its second step. It is drawn behind. Its creator reads it at once through {@link #get(long)}.
     * 
     * @param kind The kind.
     * @param placed The record of the object, the one of its creator or one made by the code.
     * @param x The left of its picture, meters.
     * @param top The top of its picture, meters, y upwards.
     * @return The object.
     */
    public long create(ActorKind kind, Placed placed, double x, double top)
    {
        return create(kind, placed, x, top, CREATED_DELAY, false);
    }

    /**
     * Create an actor.
     * 
     * @param kind The kind.
     * @param placed The record of the object.
     * @param x The left of its picture, meters.
     * @param top The top of its picture, meters, y upwards.
     * @param delay The initial delay: positive, steps before it lives; negative, steps before it is shown.
     * @param front {@code true} to draw it among the objects in front.
     * @return The object.
     */
    public long create(ActorKind kind, Placed placed, double x, double top, int delay, boolean front)
    {
        final long id = world.create();
        final Actor actor = actorStorage.add(id);
        final Transformable transformable = transformables.add(id);
        transformable.setPosition(x, top);
        transformable.setPreviousPosition(x, top);
        transformable.setSize(kind.getSheet().cellWidth(), kind.getSheet().cellHeight());
        movables.add(id);
        final Collidable box = collidables.add(id);
        addPending(id, actor, transformable, box);
        final ActorBehaviour behaviour = kind.getFactory().create();
        sequence++;
        actor.prepare(kind, behaviour, placed, delay, sequence, front);
        behaviour.init(this, id, actor);
        updateBox(actor, box);
        if (count == order.length)
        {
            order = Arrays.copyOf(order, order.length * 2);
        }
        order[count] = id;
        count++;
        return id;
    }

    /**
     * Start an actor again in place, from its record (objects.md, "Attached records", 5): a new behaviour, its
     * position back to the record.
     * 
     * @param id The object, alive.
     */
    void restart(long id)
    {
        final Actor actor = actorStorage.get(id);
        final Placed placed = actor.getRecord();
        final Transformable transformable = transformables.get(id);
        transformable.setPosition(placed.getX(), placed.getTop());
        transformable.setPreviousPosition(placed.getX(), placed.getTop());
        final ActorBehaviour behaviour = actor.getKind().getFactory().create();
        actor.prepare(actor.getKind(), behaviour, placed, 0, actor.getSequence(), actor.isFront());
        actor.setChainNext(World.NO_OBJECT);
        behaviour.init(this, id, actor);
    }

    /**
     * Erase an actor ({@code EraseGegner}): it disappears at the end of the step. Its record stays used: it does not
     * come back. Its chain is not freed.
     * 
     * @param id The object.
     */
    public void erase(long id)
    {
        final Actor actor = get(id);
        if (!actor.isErased())
        {
            actor.erase();
            world.remove(id);
        }
    }

    /**
     * End an actor by an explosion ({@code InitExplosion}, objects-common.md "End of an object"): erased, an explosion
     * at the middle of its box, small up to 16 pixels wide, big above; the effect of the explosion if it is visible.
     * 
     * @param id The object.
     */
    public void explode(long id)
    {
        sound(id, SOUND_EXPLOSION);
        replace(id, ActorSet.EXPLOSION_SMALL, true);
    }

    /**
     * Explode an actor that stays ({@code InitExplosion} without {@code EraseGegner}, as the stump of a pod): an
     * explosion at the middle of its box, small up to 16 pixels wide, big above; the effect of the explosion if it is
     * visible.
     * 
     * @param id The object.
     */
    public void burst(long id)
    {
        sound(id, SOUND_EXPLOSION);
        replace(id, ActorSet.EXPLOSION_SMALL, false);
    }

    /**
     * End a pickup by stars ({@code InitStars}): erased, stars at the middle of its box, or a big explosion if it is
     * wider than 16 pixels; no sound.
     * 
     * @param id The object.
     */
    public void stars(long id)
    {
        replace(id, ActorSet.CRYSTAL_STARS, true);
    }

    /**
     * Create an object at the middle of the box of an actor, and erase it.
     * 
     * @param id The object.
     * @param small The role of the object created for a box of 16 pixels or less.
     * @param end {@code true} to erase the actor.
     */
    private void replace(long id, String small, boolean end)
    {
        final double left = getLeft(id);
        final double right = getRight(id);
        final double middle = (getTop(id) + getBottom(id)) / 2.0;
        if (end)
        {
            erase(id);
        }
        final boolean narrow = right - left <= SMALL_WIDTH;
        final ActorKind kind = set.getRole(narrow ? small : ActorSet.EXPLOSION_BIG);
        if (kind != null)
        {
            final double half = narrow ? SMALL_HALF : BIG_HALF;
            final double x = (left + right) / 2.0 - half;
            final double top = middle + half;
            create(kind, Placed.at(kind.getType(), x, top), x, top);
        }
    }

    /**
     * Ask for a sound effect at the place of an actor if it is visible.
     * 
     * @param id The object.
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     */
    public void sound(long id, int effect)
    {
        if (get(id).isVisible())
        {
            soundAlways(id, effect);
        }
    }

    /**
     * Ask for a sound effect at the place of an actor, visible or not ({@code PLAYFX}).
     * 
     * @param id The object.
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     */
    public void soundAlways(long id, int effect)
    {
        final Transformable transformable = getTransformable(id);
        simulation.getEvents().sound(effect, transformable.getX(), transformable.getY());
    }

    /**
     * Get the left of the box of an actor, its picture if it has no box.
     * 
     * @param id The object, alive.
     * @return The left, meters.
     */
    public double getLeft(long id)
    {
        final Collidable box = getBox(id);
        return getTransformable(id).getX() + box.getOffsetX() - box.getWidth() / 2.0;
    }

    /**
     * Get the right of the box of an actor.
     * 
     * @param id The object, alive.
     * @return The right, meters.
     */
    public double getRight(long id)
    {
        final Collidable box = getBox(id);
        return getTransformable(id).getX() + box.getOffsetX() + box.getWidth() / 2.0;
    }

    /**
     * Get the top of the box of an actor.
     * 
     * @param id The object, alive.
     * @return The top, meters, y upwards.
     */
    public double getTop(long id)
    {
        final Collidable box = getBox(id);
        return getTransformable(id).getY() + box.getOffsetY() + box.getHeight() / 2.0;
    }

    /**
     * Get the bottom of the box of an actor.
     * 
     * @param id The object, alive.
     * @return The bottom, meters, y upwards.
     */
    public double getBottom(long id)
    {
        final Collidable box = getBox(id);
        return getTransformable(id).getY() + box.getOffsetY() - box.getHeight() / 2.0;
    }

    /**
     * Get the middle of the box of an actor ({@code geg_center}).
     * 
     * @param id The object, alive.
     * @return The middle, meters.
     */
    public double getCenterX(long id)
    {
        return (getLeft(id) + getRight(id)) / 2.0;
    }

    /**
     * Reach a checkpoint: the restart is at the farthest one reached, not at the last touched (requirement P3), the
     * farthest by x, then by y, as the order of the checkpoints of the level file.
     * 
     * @param placed The record of the checkpoint.
     * @return {@code true} if it is the new farthest.
     */
    public boolean reach(Placed placed)
    {
        final boolean farther = checkpoint == null
                                || Double.compare(placed.getX(), checkpoint.getX()) > 0
                                || Double.compare(placed.getX(), checkpoint.getX()) == 0
                                   && placed.getTop() > checkpoint.getTop();
        if (farther)
        {
            checkpoint = placed;
        }
        return farther;
    }

    /**
     * Get the farthest checkpoint reached, for the restart of the stage (batch G13).
     * 
     * @return The record of the checkpoint, {@code null} for none.
     */
    public Placed getCheckpoint()
    {
        return checkpoint;
    }

    /**
     * Get the way of the next debris: the first of the play goes to the left, then they alternate.
     * 
     * @return {@code true} for the right.
     */
    public boolean nextDebrisRight()
    {
        final boolean right = debrisRight;
        debrisRight = !debrisRight;
        return right;
    }

    /**
     * Get a state shared by the actors of a package in the play, created at the first call: the parts kept by the
     * destroy generators, for example.
     * 
     * @param <T> The type of the state.
     * @param type The class of the state.
     * @param factory Creates the state.
     * @return The state of the play.
     */
    public <T> T getShared(Class<T> type, Supplier<T> factory)
    {
        return type.cast(shared.computeIfAbsent(type, key -> factory.get()));
    }

    /**
     * Set the vertical window of the camera of a player ({@code yWindow}, camera-display.md, "Camera, vertical", and
     * objects-common.md, "Spring", "Type 2"): a trembling platform he stands on keeps his view still while he moves by
     * at most 4 pixels. Cleared at the start of each pass over the actors; the camera reads the flag of the last pass,
     * as the original moves its camera before its objects in a frame (game-loop.md, steps 15 and 18).
     * 
     * @param player The index of the player, {@link Event#NONE} for none (ignored).
     */
    public void setWindow(int player)
    {
        if (player >= 0)
        {
            windowsNext |= 1 << player;
        }
    }

    /**
     * Tell if the camera of a player has its vertical window on ({@code yWindow}): set by the last pass over the
     * actors.
     * 
     * @param player The index of the player.
     * @return {@code true} if a trembling platform under him set it.
     */
    public boolean isWindow(int player)
    {
        return (windows & 1 << player) != 0;
    }

    /**
     * Run the behaviours of the step.
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    private void step(double stepSeconds)
    {
        steps++;
        windows = windowsNext;
        windowsNext = 0;
        final int created = count;
        for (int i = 0; i < created; i++)
        {
            final long id = order[i];
            if (world.isAlive(id))
            {
                final Actor actor = actorStorage.get(id);
                actor.latch();
                actor.getContacts().setStandTop(getTop(id));
                if (!actor.isErased() && actor.countDelay())
                {
                    actor.getBehaviour().step(this, id, actor);
                }
                if (!actor.isErased())
                {
                    actor.countStep();
                    movables.get(id).setVelocity(actor.getMotionX() / stepSeconds, actor.getMotionY() / stepSeconds);
                    placeBox(id, actor);
                }
            }
        }
    }

    /**
     * Place the box of an actor after its step; a walkable or blocking one moved by its offset is swept from where it
     * was.
     * 
     * @param id The actor.
     * @param actor Its trait.
     */
    private void placeBox(long id, Actor actor)
    {
        final Collidable box = collidables.get(id);
        final CollisionRole role = box.getRole();
        final double oldX = box.getOffsetX();
        final double oldY = box.getOffsetY();
        updateBox(actor, box);
        if (role != CollisionRole.NONE && box.getRole() == role)
        {
            // The box starts the step where it was, so that the hero standing on it is carried with it.
            final double shiftX = box.getOffsetX() - oldX;
            final double shiftY = box.getOffsetY() - oldY;
            if (Double.compare(shiftX, 0.0) != 0 || Double.compare(shiftY, 0.0) != 0)
            {
                final Transformable transformable = transformables.get(id);
                transformable.setPreviousPosition(transformable.getPreviousX() - shiftX,
                                                  transformable.getPreviousY() - shiftY);
            }
        }
    }

    /**
     * Place the box of an actor and choose what it meets from its bits: a walkable one carries the hero (a platform), a
     * blocking one stops him at its sides (solid, collisions.md "Contacts with the objects", second pass).
     * 
     * @param actor The actor.
     * @param box Its box.
     */
    private static void updateBox(Actor actor, Collidable box)
    {
        final ActorKind kind = actor.getKind();
        final ActorBox read = kind.getFile().box();
        final double width = read != null ? read.width() : kind.getSheet().cellWidth();
        final double height = read != null ? read.height() : kind.getSheet().cellHeight();
        final double x = read != null ? read.x() : 0.0;
        final double top = read != null ? read.top() : 0.0;
        box.setSize(width, height);
        box.setOffset(x + width / 2.0 + actor.getOffsetX(), top - height / 2.0 + actor.getOffsetY());
        final boolean shown = actor.isShown();
        setRole(actor, box, shown);
        final int touching = Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING | Actor.WALKABLE;
        box.setMask(shown && actor.has(touching) ? CollisionLayers.HERO | CollisionLayers.STROKE : 0);
    }

    /**
     * Choose the role of the box of an actor: a walkable one is a platform, a blocking one whose behaviour is solid
     * stops the hero, the others are triggers on the layer of their behaviour.
     * 
     * @param actor The actor.
     * @param box Its box.
     * @param shown {@code true} if it is shown.
     */
    private static void setRole(Actor actor, Collidable box, boolean shown)
    {
        final boolean walkable = shown && actor.has(Actor.WALKABLE);
        final boolean blocking = shown && !walkable && actor.has(Actor.BLOCKING) && actor.getBehaviour().isSolid();
        if (walkable)
        {
            box.setRole(CollisionRole.PLATFORM);
            box.setLayer(CollisionLayers.PLATFORM);
        }
        else if (blocking)
        {
            box.setRole(CollisionRole.SOLID);
            box.setLayer(CollisionLayers.PLATFORM | actor.getBehaviour().getLayer());
        }
        else
        {
            box.setRole(CollisionRole.NONE);
            box.setLayer(actor.getBehaviour().getLayer());
        }
        box.setTrigger(!walkable && !blocking);
    }

    /**
     * Find the contacts of the heroes with the actors in this step, seen in the next step.
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    private void contacts(double stepSeconds)
    {
        for (int i = 0; i < count; i++)
        {
            final long id = order[i];
            if (world.isAlive(id))
            {
                final Actor actor = actorStorage.get(id);
                if (actor.isShown() && actor.has(Actor.CHECKING))
                {
                    touch(id, actor);
                }
                final boolean walkable = actor.isShown() && actor.has(Actor.WALKABLE);
                actor.getContacts().setStanding(walkable ? findStanding(id) : Event.NONE);
            }
        }
    }

    /**
     * Record the contact of the first hero whose body meets the box of an actor (collisions.md, "Contacts with the
     * objects", first pass): the sides count, the top and the bottom do not. His head hit it from below if his head at
     * the start of the step was not above its bottom.
     * 
     * @param id The actor.
     * @param actor Its trait.
     */
    private void touch(long id, Actor actor)
    {
        final double left = getLeft(id);
        final double right = getRight(id);
        final double top = getTop(id);
        final double bottom = getBottom(id);
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            if (hero != World.NO_OBJECT
                && world.isAlive(hero)
                && collidables.has(hero)
                && meets(hero, left, right, bottom, top))
            {
                actor.getContacts().touch(player, body.getOldHead(hero) <= bottom);
            }
        }
    }

    /**
     * Tell whether the body of a hero meets a box: the sides count, the top and the bottom do not.
     * 
     * @param hero The hero.
     * @param left The left of the box, m.
     * @param right The right of the box, m.
     * @param bottom The bottom of the box, m.
     * @param top The top of the box, m.
     * @return {@code true} if they meet.
     */
    private boolean meets(long hero, double left, double right, double bottom, double top)
    {
        final boolean x = body.getRight(hero) >= left && body.getLeft(hero) <= right;
        return x && body.getBottom(hero) < top && body.getTop(hero) > bottom;
    }

    /**
     * Find the hero standing on an actor: the bottom of his box on the top of its box, now or at the start of the step
     * (it may have sunk or moved under him), the two boxes side by side.
     * 
     * @param id The actor.
     * @return The player, {@link Event#NONE} for none.
     */
    private int findStanding(long id)
    {
        final double top = getTop(id);
        final double before = actorStorage.get(id).getContacts().getStandTop();
        final double left = getLeft(id);
        final double right = getRight(id);
        int found = Event.NONE;
        for (int player = simulation.getPlayerCount() - 1; player >= 0; player--)
        {
            final long hero = simulation.getHero(player);
            if (hero != World.NO_OBJECT && world.isAlive(hero) && collidables.has(hero))
            {
                final Collidable box = collidables.get(hero);
                final double x = transformables.get(hero).getX() + box.getOffsetX();
                final double bottom = transformables.get(hero).getY() + box.getOffsetY() - box.getHeight() / 2.0;
                final double half = box.getWidth() / 2.0;
                final double distance = Math.min(Math.abs(bottom - top), Math.abs(bottom - before));
                if (distance <= STANDING && x + half > left && x - half < right)
                {
                    found = player;
                }
            }
        }
        return found;
    }

    /**
     * Forget the actors removed by the last flush.
     */
    void compact()
    {
        int kept = 0;
        for (int i = 0; i < count; i++)
        {
            final long id = order[i];
            if (world.isAlive(id) || world.isPending(id))
            {
                order[kept] = id;
                kept++;
            }
        }
        count = kept;
    }

    /**
     * Remove every actor, at the next flush: a restart of the stage.
     */
    void removeAll()
    {
        for (int i = 0; i < count; i++)
        {
            final long id = order[i];
            if (world.isAlive(id) || world.isPending(id))
            {
                world.remove(id);
            }
        }
        count = 0;
    }
}
