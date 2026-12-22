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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 79: the statue of the last fight, which leaves the wall over the throne (docs/reference/specs/bosses.md, "Boss
 * 7: before the demon", "Statue"). Created by the boss where the statue of the map was, its hit points are those of its
 * type file (7). It hurts from its creation; the sword does nothing to it, only its own shots sent back
 * ({@link LanderShot}): each one is a point in its next routine, effect 66 and a flash of 19 steps during which it does
 * not hurt. It wakes 38 steps 96 pixels over the ground, falls and lands (effect 65 and, by requirement B17, an
 * earthquake of 16 as at its other landings), turns to the hero, then jumps and shoots by its attack choice. Its last
 * point taken, it still does its mode in that step, then explodes.
 *
 * <p>
 * Value of the type file: {@value #SHOT_ENEMY}, the enemy of the set of its shot. Its animations: {@code star} and
 * {@code warn} facing right in their first parts, left in the next ones ({@code star-2}, {@code warn-3}); {@code turn}
 * to the left, its second part to the right; {@code move} the front picture of the wake and the fall, the picture of
 * the statue of the map (bosses.md, "The statue in colours 3, 4, 5"); the first turn starts from the front (docs/
 * game.md, open point of G20), the pictures of {@code slid}. A jump shows the side picture of its way ({@code star},
 * {@code star-2}) from its start to its landing, without a turn: the owner's recording of 7_2 shows the left picture
 * from the end of the first turn (video frame 1774) through the jump (1778 to 1830).
 */
public final class WallLander implements ActorBehaviour
{
    /** Name of the value of the type file: the enemy of the set of its shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Mode -1: wakes. */
    static final int WAKE = -1;
    /** Mode 0: falls. */
    static final int FALL = 0;
    /** Mode 1: turns. */
    static final int TURN = 1;
    /** Mode 2: jumps. */
    static final int JUMP = 2;
    /** Mode 3: shoots. */
    static final int SHOOT = 3;
    /** Steps of the wake. */
    static final int WAKE_STEPS = 38;
    /** Height over the ground at the wake, pixels. */
    static final int WAKE_HEIGHT = 96;
    /** Gravity, pixels per step per step. */
    static final double GRAVITY = 1.0 / 8.0;
    /** Speed up of a jump, pixels per step. */
    static final double JUMP_SPEED = 4.0;
    /** Wait after the landing of a jump, steps. */
    static final int LANDED_STEPS = 21;
    /** First turn, steps. */
    static final int FIRST_TURN = 16;
    /** Other turns, steps. */
    static final int TURN_STEPS = 28;
    /** Step of the shot in the shoot. */
    static final int SHOT_STEP = 35;
    /** Step of the end of the picture of the shot. */
    static final int SHOT_END = 45;
    /** Steps of the shoot. */
    static final int SHOOT_STEPS = 75;
    /** Farthest distance of a shot, pixels. */
    static final int FAR = 128;
    /** Nearest distance of a shot, pixels. */
    static final int NEAR = 50;
    /** Distance from the left to the place of the distance, pixels. */
    static final int CENTER = 8;
    /** Distance from the left to the place of the side and of the shot, pixels. */
    static final int SIDE = 16;
    /** Effect of a landing. */
    static final int SOUND_LANDING = 65;
    /** Effect of a hit. */
    static final int SOUND_HIT = 66;
    /** Effect of a shot. */
    static final int SOUND_SHOT = 67;
    /** Flash of a hit, steps. */
    static final int FLASH = 19;
    /** Speed of a shot, 1/16 pixel: 2.5 pixels. */
    static final int SHOT_SPEED = 40;
    /** First height of the aim over the feet of the hero, pixels. */
    static final int AIM_LOW = 32;
    /** Second height of the aim over the feet of the hero, pixels. */
    static final int AIM_HIGH = 55;
    /** Part of the shoot facing left. */
    private static final int SHOOT_LEFT = 2;

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** The top on the ground, pixels from the top of the map. */
    private double ground;
    /** Vertical speed, pixels per step, down positive. */
    private double speedY;
    /** The mode. */
    private int mode;
    /** Steps in the mode. */
    private int steps;
    /** Way of a jump: 1 right, -1 left. */
    private int sideSign;
    /** {@code true} when it faces right. */
    private boolean right;
    /** {@code true} until the first turn is over. */
    private boolean first;
    /** {@code true} when the next choice in range is a shot. */
    private boolean nextShot;
    /** {@code true} when the last attack was a shot: the side is not looked at again. */
    private boolean shot;
    /** {@code true} when the next shot aims high. */
    private boolean high;
    /** {@code true} once a jump landed. */
    private boolean landed;
    /** Its hit points. */
    private int hitPoints;
    /** Flash counter. */
    private int flashSteps;
    /** Shots made. */
    private int shots;
    /** Jumps made. */
    private int jumps;

    /**
     * Create the behaviour.
     */
    public WallLander()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        x = MapUnits.x(actors, id);
        y = MapUnits.y(actors, id);
        ground = y + WAKE_HEIGHT;
        hitPoints = Math.max(1, actor.getKind().getFile().hits());
        actor.setHitPoints(hitPoints);
        mode = WAKE;
        steps = 0;
        first = true;
        nextShot = true;
        right = false;
        final PhasedFight fight = PhasedFight.get(actors);
        fight.setStatue(id);
        fight.setFloor(ground + Scale.toPixels(actor.getKind().getSheet().cellHeight()));
        actor.getAnimation().start(Chunks.MOVE);
        MapUnits.moveTo(actors, id, actor, x, y);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        hits(actors, id, actor);
        steps++;
        switch (mode)
        {
            case WAKE -> wake(actors, id, actor);
            case FALL -> fall(actors, id, actor);
            case TURN -> turn(actors, id, actor);
            case JUMP -> jump(actors, id, actor);
            default -> shoot(actors, id, actor);
        }
        if (mode != WAKE)
        {
            MapUnits.moveTo(actors, id, actor, x, y);
        }
        if (hitPoints <= 0)
        {
            PhasedFight.get(actors).killStatue();
            actors.explode(id);
        }
    }

    /**
     * Take the points of the shots sent back since the last step: effect 66 and the flash of 19 steps, without hurting.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hits(Actors actors, long id, Actor actor)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        final int taken = fight.getStatue() == id ? fight.takeStatueHits() : 0;
        if (taken > 0)
        {
            hitPoints -= taken;
            actor.setHitPoints(Math.max(1, hitPoints));
            actors.sound(id, SOUND_HIT);
            flashSteps = FLASH;
        }
        else if (flashSteps > 0)
        {
            flashSteps--;
        }
        actor.setFlashSteps(flashSteps);
        if (flashSteps > 0)
        {
            actor.clear(Actor.DAMAGING);
        }
        else
        {
            actor.set(Actor.DAMAGING);
        }
    }

    /**
     * Mode -1: shakes 38 steps by 1 to 3 pixels, then falls.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void wake(Actors actors, long id, Actor actor)
    {
        final int shake = (steps & 1) == 0 ? 1 + steps % 3 : -(1 + steps % 3);
        MapUnits.moveTo(actors, id, actor, x, y + (steps < WAKE_STEPS ? shake : 0));
        if (steps >= WAKE_STEPS)
        {
            mode = FALL;
            steps = 0;
            speedY = 0.0;
            actor.getAnimation().start(Chunks.MOVE);
        }
    }

    /**
     * Mode 0: falls by the gravity of 1/8 until the ground, lands (effect 65 and the earthquake, requirement B17),
     * turns to the hero.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fall(Actors actors, long id, Actor actor)
    {
        if (gravity())
        {
            land(actors, id);
            startTurn(actors, id, actor);
        }
    }

    /**
     * Move by the vertical speed then add the gravity.
     *
     * @return {@code true} once on the ground.
     */
    private boolean gravity()
    {
        y += speedY;
        speedY += GRAVITY;
        if (y >= ground)
        {
            y = ground;
            speedY = 0.0;
            return true;
        }
        return false;
    }

    /**
     * Land: effect 65 and the earthquake of 16.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private static void land(Actors actors, long id)
    {
        actors.sound(id, SOUND_LANDING);
        BossPart.get(actors).shake();
    }

    /**
     * Turn to the hero: the whole turn of 28 steps from one side to the other, the first time its last 16 steps, from
     * the front where the fall left it.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void startTurn(Actors actors, long id, Actor actor)
    {
        right = isHeroRight(actors, id);
        mode = TURN;
        steps = 0;
        final ActorAnimation animation = actor.getAnimation();
        animation.start(Chunks.TURN, right ? 1 : 0);
        if (first)
        {
            for (int i = 0; i < TURN_STEPS - FIRST_TURN; i++)
            {
                animation.advance();
            }
        }
    }

    /**
     * Mode 1: 16 steps the first time, 28 later, then the attack choice.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void turn(Actors actors, long id, Actor actor)
    {
        if (steps >= (first ? FIRST_TURN : TURN_STEPS))
        {
            first = false;
            choose(actors, id, actor);
        }
    }

    /**
     * Choose the attack (20987-21013): with {@code d = |x + 8 - heroX|} over 128 or under 50, a jump, and the next
     * choice in range is a shot; else a jump and a shot in turn. The side of a jump is the side of the hero against
     * {@code x + 16}, not looked at again after a shot: the jump after a shot goes the way it faces, the way of the
     * shot, and never straight up.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void choose(Actors actors, long id, Actor actor)
    {
        final int heroX = getHeroX(actors, id);
        final double distance = Math.abs(x + CENTER - heroX);
        final boolean jump;
        if (distance > FAR || distance < NEAR)
        {
            jump = true;
            nextShot = true;
        }
        else
        {
            jump = !nextShot;
            nextShot = !nextShot;
        }
        if (jump)
        {
            if (!shot)
            {
                right = heroX >= x + SIDE;
            }
            sideSign = right ? 1 : -1;
            shot = false;
            landed = false;
            speedY = -JUMP_SPEED;
            mode = JUMP;
            jumps++;
            actor.getAnimation().start(Chunks.STAR, right ? 0 : 1);
        }
        else
        {
            shot = true;
            mode = SHOOT;
            start(actor, Chunks.WARN, 0);
        }
        steps = 0;
    }

    /**
     * Mode 2: 1 pixel per step to its side, up at 4 pixels per step with the gravity of 1/8 (64 pixels, 66 high); on
     * the ground the earthquake and effect 65, a wait of 21 steps, then a turn if the hero is on the other side, else
     * the attack choice.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void jump(Actors actors, long id, Actor actor)
    {
        if (!landed)
        {
            if (gravity())
            {
                landed = true;
                steps = 0;
                land(actors, id);
            }
            else
            {
                x += sideSign;
            }
        }
        else if (steps >= LANDED_STEPS)
        {
            if (isHeroRight(actors, id) != right)
            {
                startTurn(actors, id, actor);
            }
            else
            {
                choose(actors, id, actor);
            }
        }
    }

    /**
     * Mode 3: 35 steps, a shot with effect 67, 10 steps, then 30, then the attack choice.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void shoot(Actors actors, long id, Actor actor)
    {
        if (steps == SHOT_STEP)
        {
            fire(actors, id, actor);
            start(actor, Chunks.WARN, 1);
        }
        else if (steps >= SHOOT_STEPS)
        {
            choose(actors, id, actor);
        }
    }

    /**
     * Fire a shot at {@code x + 16, y}, at 2.5 pixels per step towards {@code heroX} and in turn {@code heroY - 32}
     * and {@code heroY - 55}, the first time 32.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fire(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        final int heroY = MapUnits.lookY(actors, id);
        if (kind != null && heroY != ActorUnits.NO_HERO)
        {
            final double left = x + SIDE;
            final int dx = getHeroX(actors, id) - (int) left;
            final int dy = heroY - (high ? AIM_HIGH : AIM_LOW) - (int) y;
            final int[] speed = ActorUnits.aim(dx, dy, SHOT_SPEED);
            MapUnits.launch(actors, kind, left, y, Placed.LARGE_WINDOW, speed[0], speed[1]);
            actors.sound(id, SOUND_SHOT);
            high = !high;
            shots++;
        }
    }

    /**
     * Tell if the hero is right of {@code x + 16}.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if he is on the right.
     */
    private boolean isHeroRight(Actors actors, long id)
    {
        return getHeroX(actors, id) >= x + SIDE;
    }

    /**
     * Get {@code heroX}, its own x without a hero.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The pixel.
     */
    private int getHeroX(Actors actors, long id)
    {
        final int heroX = MapUnits.lookX(actors, id);
        return heroX == ActorUnits.NO_HERO ? (int) x : heroX;
    }

    /**
     * Start a chunk the way it faces.
     *
     * @param actor Its trait.
     * @param chunk The chunk.
     * @param part The part facing right.
     */
    private void start(Actor actor, String chunk, int part)
    {
        final int left = Chunks.WARN.equals(chunk) ? SHOOT_LEFT : 1;
        actor.getAnimation().start(chunk, right ? part : part + left);
    }

    /**
     * Get the mode.
     *
     * @return The mode.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the hit points.
     *
     * @return The hit points.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Get the shots made.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }

    /**
     * Get the jumps made.
     *
     * @return The count.
     */
    public int getJumps()
    {
        return jumps;
    }

    /**
     * Get the left.
     *
     * @return The left, pixels.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get the top.
     *
     * @return The top, pixels from the top of the map.
     */
    public double getY()
    {
        return y;
    }

    /**
     * Get the top on the ground.
     *
     * @return The top, pixels from the top of the map.
     */
    public double getGround()
    {
        return ground;
    }
}
