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

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.weakpoint.BeamBody;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownActor;
import com.b3dgs.lionheart.network.ShownBoss;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * Writes the actors that the guest of a network game may see: those around his view, the boss and its beam wherever
 * they are.
 */
final class ActorWriter
{
    /** Pixels around the view of the guest within which an actor is sent, for a screen a bit larger. */
    static final int MARGIN = 96;

    /** The play. */
    private final StagePlay play;
    /** The world sent. */
    private final ShownWorld world;
    /** The numbers of the kinds. */
    private final PlayKinds kinds;
    /** The object of each actor sent. */
    private final Map<Long, Sent> actors = new HashMap<>();
    /** The colours of the boss written. */
    private final int[] colours = new int[BossBody.COLOURS];
    /** The number of the pass over the actors. */
    private int pass;

    /**
     * Start to write the actors.
     * 
     * @param play The play.
     * @param world The world sent.
     * @param kinds The numbers of the kinds, kept by the writer of the play.
     */
    ActorWriter(StagePlay play, ShownWorld world, PlayKinds kinds)
    {
        super();

        this.play = play;
        this.world = world;
        this.kinds = kinds;
    }

    /**
     * Write the actors around the view of the guest, and remove those that left it.
     */
    void write()
    {
        pass++;
        final Actors all = play.getActors();
        final long boss = BossPart.get(all).getBoss();
        for (int i = 0; i < all.getCount(); i++)
        {
            final long id = all.getOrdered(i);
            if (play.getSimulation().getWorld().isAlive(id) && all.get(id).isShown())
            {
                writeActor(all, id, id == boss);
            }
        }
        final Iterator<Sent> left = actors.values().iterator();
        while (left.hasNext())
        {
            final Sent sent = left.next();
            if (sent.pass != pass)
            {
                world.remove(sent.object);
                left.remove();
            }
        }
    }

    /**
     * Write an actor if the guest may see it.
     * 
     * @param all The actors.
     * @param id The actor.
     * @param boss {@code true} for the boss.
     */
    private void writeActor(Actors all, long id, boolean boss)
    {
        final Actor actor = all.get(id);
        final int kind = kinds.getNumber(actor.getKind());
        final Transformable place = all.getTransformable(id);
        final boolean everywhere = boss || actor.getBehaviour() instanceof BeamBody;
        final boolean known = actor.getAnimation().getFrame() >= 0 && kind != PlayKinds.NONE;
        if (!known || !everywhere && !isNear(actor, place))
        {
            return;
        }
        final Sent sent = actors.computeIfAbsent(Long.valueOf(id), key -> create());
        if (boss && sent.body == null)
        {
            sent.body = world.add(sent.object, ShownBoss.COLOURS);
        }
        sent.pass = pass;
        writeLook(sent.look, actor, kind, boss);
        sent.place.set(ShownActor.COLUMN, PlayerView.getColumn(place));
        sent.place.set(ShownActor.LINE, PlayerView.getLine(place));
        if (boss && actor.getBehaviour() instanceof final BossBody body)
        {
            writeBoss(sent.body, body);
        }
    }

    /**
     * Write the look of an actor.
     * 
     * @param look The values written.
     * @param actor The actor.
     * @param kind The number of its kind.
     * @param boss {@code true} for the boss.
     */
    private static void writeLook(Shown look, Actor actor, int kind, boolean boss)
    {
        look.set(ShownActor.KIND, kind);
        look.set(ShownActor.ORDER, (int) actor.getSequence());
        look.set(ShownActor.FLAGS, getFlags(actor, boss));
        look.set(ShownActor.FRAME, actor.getAnimation().getFrame());
        look.set(ShownActor.OFFSET_X, toParts(actor.getOffsetX()));
        look.set(ShownActor.OFFSET_Y, toParts(actor.getOffsetY()));
        look.set(ShownActor.CLIP, Double.isInfinite(actor.getClip()) ? 0 : toParts(actor.getClip()));
        look.set(ShownActor.REACH, actor.getBehaviour() instanceof final BeamBody body ? body.getReach() : 0);
    }

    /**
     * Get the flags of an actor.
     * 
     * @param actor The actor.
     * @param boss {@code true} for the boss.
     * @return The flags.
     */
    private static int getFlags(Actor actor, boolean boss)
    {
        int flags = actor.isFlashShown() ? ShownActor.FLASH : 0;
        flags |= Double.isInfinite(actor.getClip()) ? 0 : ShownActor.CLIPPED;
        flags |= actor.isFront() ? ShownActor.FRONT : 0;
        flags |= boss ? ShownActor.BOSS : 0;
        return flags;
    }

    /**
     * Create the object of an actor.
     *
     * @return The object.
     */
    private Sent create()
    {
        final long object = world.create(ShownActor.OBJECT);
        return new Sent(object, world.add(object, ShownActor.LOOK), world.add(object, ShownActor.PLACE));
    }

    /**
     * Write the body of the boss.
     * 
     * @param shown The values written.
     * @param body The body.
     */
    private void writeBoss(Shown shown, BossBody body)
    {
        body.getColours(colours);
        shown.set(ShownBoss.PICTURE, body.getPicture());
        shown.set(ShownBoss.COLOURED, body.hasColours() ? 1 : 0);
        PlayWriter.writeColours(shown, ShownBoss.BODY_COLOURS, colours);
    }

    /**
     * Get a length in parts of a pixel.
     * 
     * @param meters The length, m.
     * @return The parts.
     */
    private static int toParts(double meters)
    {
        return (int) Math.round(Scale.toPixels(meters) * ShownActor.PART);
    }

    /**
     * Tell if the picture of an actor is around the view of the guest.
     * 
     * @param actor The actor.
     * @param place Its place.
     * @return {@code true} if so.
     */
    private boolean isNear(Actor actor, Transformable place)
    {
        final PlayerView seen = play.getView(play.getViews().getViewCount() - 1);
        final double left = seen.getScreenX(place, 1.0) + Scale.toPixels(actor.getOffsetX());
        final double top = seen.getScreenY(place, 1.0) - Scale.toPixels(actor.getOffsetY());
        final double width = Scale.toPixels(actor.getKind().getSheet().cellWidth());
        final double height = Scale.toPixels(actor.getKind().getSheet().cellHeight());
        return left > -MARGIN - width
               && left < seen.getWidth() + MARGIN
               && top > -MARGIN - height
               && top < seen.getHeight() + MARGIN;
    }

    /**
     * The object of an actor.
     */
    private static final class Sent
    {
        /** The object. */
        private final long object;
        /** The look. */
        private final Shown look;
        /** The place. */
        private final Shown place;
        /** The last pass that wrote it. */
        private int pass;
        /** The body, {@code null} for an actor that is no boss. */
        private Shown body;

        /**
         * Create the object of an actor.
         * 
         * @param object The object.
         * @param look The look.
         * @param place The place.
         */
        Sent(long object, Shown look, Shown place)
        {
            super();

            this.object = object;
            this.look = look;
            this.place = place;
        }
    }
}
