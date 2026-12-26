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

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.device.Checkpoint;

/**
 * The revive points and the values of the boss part read in the placement and the set of a stage.
 */
final class BossPoints
{
    /** Start of the name of a checkpoint of a level, before its record. */
    private static final String CHECKPOINT = "checkpoint-";

    /**
     * Get the order of the checkpoint of the boss point of a stage: the checkpoint of the level named after the record
     * of parameter {@value Checkpoint#BOSS} ({@code checkpoint-<record>}). A boss part played alone starts there.
     * 
     * @param stage The stage.
     * @return The order, {@link LevelProgress#NO_ORDER} for none.
     */
    static int getBossPointOrder(StageLevel stage)
    {
        int order = LevelProgress.NO_ORDER;
        if (stage.getObjects() != null)
        {
            for (final Placed placed : stage.getObjects().records())
            {
                if (isBossPoint(placed))
                {
                    order = BossCheckpoints.findOrder(stage, CHECKPOINT + placed.getRecord());
                }
            }
        }
        return order;
    }

    /**
     * Tell if a record is the boss point.
     * 
     * @param placed The record.
     * @return {@code true} for a parameter 1 of {@value Checkpoint#BOSS}.
     */
    private static boolean isBossPoint(Placed placed)
    {
        return isPoint(placed, Checkpoint.BOSS);
    }

    /**
     * Tell if a record is a revive point of a parameter.
     * 
     * @param placed The record.
     * @param value The parameter 1.
     * @return {@code true} if the record has it.
     */
    static boolean isPoint(Placed placed, int value)
    {
        return placed.getParamCount() > 0 && placed.getParam(1) == value;
    }

    /**
     * Tell if a stage switches in place: its placement has a point {@value Checkpoint#IN_PLACE}.
     * 
     * @param stage The stage.
     * @return {@code true} if it has one.
     */
    static boolean hasInPlacePoint(StageLevel stage)
    {
        return hasInPlacePoint(stage.getObjects());
    }

    /**
     * Tell if a placement has a point {@value Checkpoint#IN_PLACE}.
     * 
     * @param placement The placement, {@code null} for none.
     * @return {@code true} if it has one.
     */
    static boolean hasInPlacePoint(PlacementFile placement)
    {
        if (placement != null)
        {
            for (final Placed placed : placement.records())
            {
                if (isPoint(placed, Checkpoint.IN_PLACE))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Tell if a set has a boss whose whole fight starts again after a death: a kind with
     * {@value BossSwitch#WHOLE_FIGHT}.
     * 
     * @param set The set of the stage.
     * @return {@code true} if it has one.
     */
    static boolean hasWholeFight(ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            if (kind.getBoolean(BossSwitch.WHOLE_FIGHT, false))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Find the line of the hero of a boss part switched in place: the {@value BossSwitch#HERO_LINE} of a kind of its
     * set.
     * 
     * @param set The set of the stage.
     * @return The line, {@link BossSwitch#NO_LINE} for none.
     */
    static int findHeroLine(ActorSet set)
    {
        int line = BossSwitch.NO_LINE;
        for (final ActorKind kind : set.getEnemies().values())
        {
            line = Math.max(line, kind.getInt(BossSwitch.HERO_LINE, BossSwitch.NO_LINE));
        }
        return line;
    }

    /**
     * Tell if a kind is the boss of a stage that switches in place: the one that gives the line of the hero.
     * 
     * @param kind The kind.
     * @return {@code true} if it has a {@value BossSwitch#HERO_LINE}.
     */
    static boolean isInPlaceBoss(ActorKind kind)
    {
        return kind.getInt(BossSwitch.HERO_LINE, BossSwitch.NO_LINE) != BossSwitch.NO_LINE;
    }

    /**
     * Not instantiable.
     */
    private BossPoints()
    {
        throw new IllegalStateException();
    }
}
