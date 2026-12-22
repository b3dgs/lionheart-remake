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
package com.b3dgs.lionheart.actor.boss.deep;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 103: the boss of a pit (docs/remake/underworld.md, "Boss"). It waits under the map once, then runs a turn
 * without end: it rises, attacks with its bubbles while it sways, goes down, and lets swimmers fall while it is
 * hidden. The shake of the screen comes with each rise and each way down. It never moves in x and looks at the hero.
 * It is not drawn under the bottom of the map.
 * 
 * <p>
 * Every stroke counts, in every phase, but for the {@value #SAFE} steps after a hit; the hit points are kept from one
 * try to the next ({@link BossPart#keep(int)}). At 0 the fight is won ({@link BossPart#win(int)}): the tide stops, a
 * bridge closes the pit, and it explodes after its last flash. What it made stays.
 * 
 * <p>
 * Values of the type file: {@code hits} the hit points; {@value #WAIT_TIME}, {@value #ATTACK} and {@value #HIDDEN} the
 * steps of these phases; {@value #RISE} the height of its rise, pixels; {@value #HAPPY} the pose of the end, steps;
 * {@value #HIT_SOUND} the effect of a hit; those of {@link PitMaker}. Its place is the one where it is hidden. The
 * part 0 of its chunk {@code move} looks to the left, the part 1 to the right.
 */
public final class PitBoss implements ActorBehaviour
{
    /** Name of the value of the steps of the wait at the start. */
    public static final String WAIT_TIME = "wait";
    /** Name of the value of the steps of an attack. */
    public static final String ATTACK = "attack";
    /** Name of the value of the steps hidden after an attack. */
    public static final String HIDDEN = "hidden";
    /** Name of the value of the height of its rise, pixels. */
    public static final String RISE = "rise";
    /** Name of the value of the pose of the end of the stage, steps. */
    public static final String HAPPY = "happy";
    /** Name of the value of the effect of a hit. */
    public static final String HIT_SOUND = "hitSound";
    /** Speed of its rise and of its way down, pixels per step. */
    public static final double SPEED = 0.5;
    /** Turn of its sway, degrees per step. */
    public static final double SWAY_TURN = 4.0;
    /** Height of its sway on both sides of its place, pixels. */
    public static final double SWAY = 4.0;
    /** Steps after a hit when no other counts: 300 ms. */
    public static final int SAFE = 15;
    /** Steps of its last flash. */
    public static final int LAST_FLASH = 5;

    /** What it does. */
    public enum Phase
    {
        /** Waits, hidden, once. */
        WAIT,
        /** Rises out of the pit. */
        RISE,
        /** Sways and shoots. */
        ATTACK,
        /** Goes down. */
        DOWN,
        /** Hidden, lets swimmers fall. */
        HIDDEN,
        /** Beaten, flashes. */
        BEATEN
    }

    /** What it does. */
    private Phase phase = Phase.WAIT;
    /** Steps since the phase started. */
    private int elapsed;
    /** Top of its picture when it is hidden, meters. */
    private double hiddenTop;
    /** Height over this place, pixels. */
    private double height;
    /** {@code true} for the attacks of the second kind, one out of two. */
    private boolean next;
    /** {@code true} if it looks to the right. */
    private boolean right;
    /** What it makes. */
    private PitMaker maker;

    /**
     * Create the behaviour.
     */
    public PitBoss()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        final BossPart part = BossPart.get(actors);
        if (part.getKept() >= 0)
        {
            actor.setHitPoints(part.getKept());
        }
        part.setBoss(id);
        maker = new PitMaker(actor.getKind());
        hiddenTop = actors.getTransformable(id).getY();
        actor.setClip(0.0);
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        look(actors, id, actor);
        final int flash = actor.getFlashSteps();
        if (flash > 0)
        {
            actor.setFlashSteps(flash - 1);
        }
        else if (actor.getContacts().isGotHit())
        {
            hit(actors, id, actor);
        }
        if (phase == Phase.BEATEN)
        {
            if (actor.getFlashSteps() == 0)
            {
                actors.explode(id);
            }
        }
        else
        {
            run(actors, id, actor);
            elapsed++;
            actor.setMotion(0.0, hiddenTop + Scale.toMeters(height) - actors.getTransformable(id).getY());
        }
    }

    /**
     * Look at the hero.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void look(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        if (hero != World.NO_OBJECT)
        {
            final Transformable place = actors.getSimulation().getTransformables().get(hero);
            final boolean side = place.getX() >= actors.getCenterX(id);
            if (side != right)
            {
                right = side;
                actor.getAnimation().start(Chunks.MOVE, right ? 1 : 0);
            }
        }
    }

    /**
     * Take a stroke: at 0 hit points the fight is won.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hit(Actors actors, long id, Actor actor)
    {
        ActorUnits.sound(actors, id, actor, HIT_SOUND, false);
        final boolean beaten = actor.hit(actor.getContacts().getStrength());
        final BossPart part = BossPart.get(actors);
        part.keep(actor.getHitPoints());
        actor.setFlashSteps(beaten ? LAST_FLASH : SAFE);
        if (beaten)
        {
            start(Phase.BEATEN);
            actor.setBits(0);
            WaterLine.get(actors).stopTide();
            PitMaker.close(actors, actor);
            part.win(actor.getKind().getInt(HAPPY, 0));
        }
    }

    /**
     * Run a step of the phase.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void run(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = actor.getKind();
        final int rise = kind.getInt(RISE, 0);
        switch (phase)
        {
            case WAIT -> endAfter(actors, kind.getInt(WAIT_TIME, 0), Phase.RISE);
            case RISE ->
            {
                height = (elapsed + 1) * SPEED;
                endAfter(actors, (int) (rise / SPEED), Phase.ATTACK);
            }
            case ATTACK ->
            {
                height = rise + Math.sin(Math.toRadians(elapsed * SWAY_TURN)) * SWAY;
                PitMaker.shoot(actors, id, actor, elapsed, next);
                endAfter(actors, kind.getInt(ATTACK, 0), Phase.DOWN);
            }
            case DOWN ->
            {
                height = Math.max(0.0, height - SPEED);
                endAfter(actors, (int) (rise / SPEED), Phase.HIDDEN);
            }
            default ->
            {
                height = 0.0;
                maker.drop(actors, id, actor, elapsed);
                endAfter(actors, kind.getInt(HIDDEN, 0), Phase.RISE);
            }
        }
    }

    /**
     * Go to the next phase at the end of the steps of this one. The bubbles of an attack change after the way down.
     * 
     * @param actors The actors of the play.
     * @param steps The steps of this phase.
     * @param following The next phase.
     */
    private void endAfter(Actors actors, int steps, Phase following)
    {
        if (elapsed + 1 >= steps)
        {
            if (phase == Phase.DOWN)
            {
                next = !next;
            }
            if (following == Phase.RISE || following == Phase.DOWN)
            {
                BossPart.get(actors).shake();
            }
            start(following);
        }
    }

    /**
     * Start a phase: its first step is the next one.
     * 
     * @param following The phase.
     */
    private void start(Phase following)
    {
        phase = following;
        elapsed = -1;
    }

    /**
     * Get what it does.
     * 
     * @return The phase.
     */
    public Phase getPhase()
    {
        return phase;
    }

    /**
     * Get the height of its feet over the place where it is hidden.
     * 
     * @return The height, pixels.
     */
    public double getHeight()
    {
        return height;
    }

    /**
     * Tell which bubbles its attacks have.
     * 
     * @return {@code true} for the second kind.
     */
    public boolean isNext()
    {
        return next;
    }
}
