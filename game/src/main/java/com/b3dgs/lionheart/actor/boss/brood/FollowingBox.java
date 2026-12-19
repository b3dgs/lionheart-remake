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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;

/**
 * Type 52: an invisible box that follows the boss (docs/reference/specs/bosses.md, "Objects of boss 1"): the platform
 * on its back, 48 x 9 at boss x + 10, y + 8, and the hit box under it, 160 x 40 at boss x - 20, y + 9. The boss creates
 * it at its place and chooses its bits each step (walkable while the platform is open, hurting while the hit box
 * hurts); it moves with the boss and its sway. It disappears with its boss.
 */
public final class FollowingBox implements ActorBehaviour
{
    /** The boss, {@link World#NO_OBJECT} until given. */
    private long owner = World.NO_OBJECT;
    /** Horizontal place from the boss, meters. */
    private double fromX;
    /** Vertical place from the boss, meters, y upwards. */
    private double fromY;

    /**
     * Create the behaviour.
     */
    public FollowingBox()
    {
        super();
    }

    /**
     * Follow a boss from the place the box has now.
     * 
     * @param actors The actors of the play.
     * @param id The box.
     * @param boss The boss.
     */
    void follow(Actors actors, long id, long boss)
    {
        owner = boss;
        fromX = actors.getTransformable(id).getX() - actors.getTransformable(boss).getX();
        fromY = actors.getTransformable(id).getY() - actors.getTransformable(boss).getY();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (owner == World.NO_OBJECT || !actors.exists(owner))
        {
            actors.erase(id);
            return;
        }
        final Actor boss = actors.get(owner);
        final double x = actors.getTransformable(owner).getX() + boss.getMotionX() + fromX;
        final double y = actors.getTransformable(owner).getY() + boss.getMotionY() + fromY;
        actor.setMotion(x - actors.getTransformable(id).getX(), y - actors.getTransformable(id).getY());
        actor.setOffset(boss.getOffsetX(), boss.getOffsetY());
    }
}
