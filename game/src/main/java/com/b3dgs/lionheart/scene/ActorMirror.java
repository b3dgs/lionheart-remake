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

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownActor;
import com.b3dgs.lionheart.network.ShownBoss;
import com.b3dgs.lionheart.network.ShownWorld;

/**
 * Shows the actors that the host of a network game sends in the play of the guest, which runs none itself.
 */
final class ActorMirror
{
    /** Pixels between two steps beyond which an object is at another place, not on its way. */
    static final int LEAP = 48;

    /** The play. */
    private final StagePlay play;
    /** The world received. */
    private final ShownWorld world;
    /** The checks of what is received. */
    private final MirrorCheck check;
    /** The numbers of the kinds. */
    private final PlayKinds kinds;
    /** The actor of each object received. */
    private final Map<Long, Mirrored> actors = new HashMap<>();
    /** The number of the pass over the actors. */
    private int pass;

    /**
     * Create the actors, those of the play itself until {@link #clear()}.
     * 
     * @param play The play.
     * @param world The world received.
     * @param kinds The numbers of the kinds, kept by the mirror of the play.
     * @param check The checks of what is received.
     */
    ActorMirror(StagePlay play, ShownWorld world, PlayKinds kinds, MirrorCheck check)
    {
        super();

        this.play = play;
        this.world = world;
        this.kinds = kinds;
        this.check = check;
    }

    /**
     * Remove the actors of the play itself: those of the host are shown.
     */
    void clear()
    {
        actors.clear();
        play.getActors().removeAll();
        play.getSimulation().getWorld().flush();
        play.getActors().compact();
    }

    /**
     * Move an object to its next place.
     * 
     * @param place The object.
     * @param x The next x, m.
     * @param y The next y, m.
     * @param cut {@code true} if it does not come from its last place.
     */
    static void move(Transformable place, double x, double y, boolean cut)
    {
        final double most = Scale.toMeters(LEAP);
        final boolean jump = cut || Math.abs(x - place.getX()) > most || Math.abs(y - place.getY()) > most;
        place.setPreviousPosition(jump ? x : place.getX(), jump ? y : place.getY());
        place.setPosition(x, y);
    }

    /**
     * Show the actors, and remove those that the host sends no more. One of a kind that this play does not know waits:
     * the actors of a boss part may be received before its start.
     */
    void show()
    {
        final Actors all = play.getActors();
        pass++;
        BossPart.get(all).setBoss(World.NO_OBJECT);
        for (int i = 0; i < world.count(ShownActor.LOOK); i++)
        {
            final long object = world.getObject(ShownActor.LOOK, i);
            final Shown look = world.get(object, ShownActor.LOOK);
            final Shown place = world.get(object, ShownActor.PLACE);
            final ActorKind kind = kinds.get(look.get(ShownActor.KIND));
            if (kind != null && place != null)
            {
                showActor(object, look, place, kind);
            }
        }
        removeLeft();
    }

    /**
     * Remove the actors that the last pass did not show.
     */
    private void removeLeft()
    {
        final Actors all = play.getActors();
        boolean removed = false;
        final Iterator<Mirrored> left = actors.values().iterator();
        while (left.hasNext())
        {
            final Mirrored actor = left.next();
            if (actor.pass != pass)
            {
                play.getSimulation().getWorld().remove(actor.id);
                left.remove();
                removed = true;
            }
        }
        play.getSimulation().getWorld().flush();
        if (removed)
        {
            all.compact();
        }
    }

    /**
     * Show an actor.
     * 
     * @param object The object received.
     * @param look Its look.
     * @param shown Its place.
     * @param kind Its kind.
     */
    private void showActor(long object, Shown look, Shown shown, ActorKind kind)
    {
        final Actors all = play.getActors();
        final Mirrored known = actors.get(Long.valueOf(object));
        final boolean first = known == null || !known.is(kind, look);
        final Mirrored mirrored = first ? replace(object, known, look, kind) : known;
        mirrored.pass = pass;
        final Actor actor = all.get(mirrored.id);
        actor.getAnimation().show(look.get(ShownActor.FRAME));
        actor.setFlashSteps(look.has(ShownActor.FLAGS, ShownActor.FLASH) ? 1 : 0);
        actor.setOffset(toMeters(look.get(ShownActor.OFFSET_X)), toMeters(look.get(ShownActor.OFFSET_Y)));
        actor.setClip(look.has(ShownActor.FLAGS, ShownActor.CLIPPED) ? toMeters(look.get(ShownActor.CLIP))
                                                                      : Actor.NO_CLIP);
        move(all.getTransformable(mirrored.id),
             Scale.toMeters(shown.get(ShownActor.COLUMN)),
             Scale.toMeters(shown.get(ShownActor.LINE)),
             first);
        if (mirrored.behaviour instanceof final MirrorBeam beam)
        {
            beam.setReach(look.get(ShownActor.REACH));
        }
        if (look.has(ShownActor.FLAGS, ShownActor.BOSS))
        {
            BossPart.get(all).setBoss(mirrored.id);
            final Shown body = world.get(object, ShownBoss.COLOURS);
            if (body != null)
            {
                check.checkBoss(kind, body);
                mirrored.behaviour.show(body);
            }
        }
    }

    /**
     * Create the actor of an object.
     * 
     * @param object The object received.
     * @param known The actor it had, {@code null} for none.
     * @param look Its look.
     * @param kind Its kind.
     * @return The actor.
     */
    private Mirrored replace(long object, Mirrored known, Shown look, ActorKind kind)
    {
        if (known != null)
        {
            play.getSimulation().getWorld().remove(known.id);
        }
        final int reach = look.get(ShownActor.REACH);
        final int order = look.get(ShownActor.ORDER);
        final MirrorBehaviour behaviour = reach > 0 ? new MirrorBeam(reach) : new MirrorBehaviour();
        final boolean front = look.has(ShownActor.FLAGS, ShownActor.FRONT);
        final long id = play.getActors().show(kind, behaviour, order, front);
        play.getSimulation().getWorld().flush();
        final Mirrored made = new Mirrored(id, kind, order, behaviour);
        actors.put(Long.valueOf(object), made);
        return made;
    }

    /**
     * Get a length from parts of a pixel.
     * 
     * @param parts The parts.
     * @return The length, m.
     */
    private static double toMeters(int parts)
    {
        return Scale.toMeters(parts / (double) ShownActor.PART);
    }

    /**
     * The actor of an object received.
     */
    private static final class Mirrored
    {
        /** The actor. */
        private final long id;
        /** Its kind. */
        private final ActorKind kind;
        /** Its order of creation. */
        private final int order;
        /** Its behaviour. */
        private final MirrorBehaviour behaviour;
        /** The last pass that showed it. */
        private int pass;

        /**
         * Create the actor of an object.
         * 
         * @param id The actor.
         * @param kind Its kind.
         * @param order Its order of creation.
         * @param behaviour Its behaviour.
         */
        Mirrored(long id, ActorKind kind, int order, MirrorBehaviour behaviour)
        {
            super();

            this.id = id;
            this.kind = kind;
            this.order = order;
            this.behaviour = behaviour;
        }

        /**
         * Tell if it is the same actor.
         * 
         * @param other The kind received.
         * @param look The look received.
         * @return {@code true} if so.
         */
        boolean is(ActorKind other, Shown look)
        {
            return kind == other && order == look.get(ShownActor.ORDER);
        }
    }
}
