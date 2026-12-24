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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.crumbling.CrumblingBoss;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the frames of the boss of bones (docs/remake/desert.md, "Boss"): a frame of each move, the rise, the assemble,
 * the stand, the hurt, the walk, the slam, the fall, the spit and the death, each drawn again without the pictures of
 * the boss: it changes only around the boss. With the system property {@value StageFramesTest#FRAMES} naming a
 * folder, the frames are written there, to compare with {@code original/desert/boss/moves.png}.
 */
final class DesertBossFramesTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** The ground of the table, meters. */
    private static final double GROUND = 4.0;
    /** Most steps of a wait. */
    private static final int WAIT = 2000;
    /** Fewest pixels of the boss in a frame. */
    private static final int PIXELS = 300;
    /** Widest band of the pixels of the boss, pixels. */
    private static final int WIDTH = 240;

    /** The stage drawn. */
    private DrawnStage drawn;
    /** The middle of the hero, pixels. */
    private double hero = 300.0;

    /**
     * Get the boss.
     *
     * @return Its behaviour, {@code null} before it is created.
     */
    private CrumblingBoss getBoss()
    {
        final Actors actors = drawn.getPlay().getActors();
        final long id = BossPart.get(actors).getBoss();
        if (actors.exists(id) && actors.get(id).getBehaviour() instanceof final CrumblingBoss boss)
        {
            return boss;
        }
        return null;
    }

    /**
     * Run steps until the boss is in a mode at a frame, the hero held at his place, his hearts full.
     *
     * @param mode The mode.
     * @param frame The frame.
     */
    private void until(int mode, int frame)
    {
        final StagePlay play = drawn.getPlay();
        for (int i = 0; i < WAIT && !isAt(mode, frame); i++)
        {
            play.getStock(0).setHitPoints(play.getStock(0).getHearts());
            play.place(0, Scale.toMeters(hero), GROUND);
            drawn.step(1);
        }
        assertEquals(mode, getBoss().getMode());
    }

    /**
     * Tell if the boss is in a mode at a frame.
     *
     * @param mode The mode.
     * @param frame The frame.
     * @return {@code true} if there.
     */
    private boolean isAt(int mode, int frame)
    {
        final CrumblingBoss boss = getBoss();
        return boss != null && boss.getMode() == mode && boss.getFrame() == frame;
    }

    /**
     * Strike the skull.
     *
     * @param strength The strength.
     */
    private void strike(int strength)
    {
        final Actors actors = drawn.getPlay().getActors();
        assertTrue(actors.get(BossPart.get(actors).getBoss()).strike(strength, Actor.LEFT));
    }

    /**
     * Draw the frame of a move, then again without the pictures of the boss: they differ in a band around the boss.
     *
     * @param name The move.
     * @throws IOException If the frame cannot be written.
     */
    private void check(String name) throws IOException
    {
        final int[] frame = drawn.draw(1.0);
        drawn.write(frame, "d-e-boss-" + name + ".png");
        final Actors actors = drawn.getPlay().getActors();
        final long head = BossPart.get(actors).getBoss();
        for (final long part : getBoss().getParts())
        {
            actors.get(part).getAnimation().clear();
        }
        actors.get(head).getAnimation().clear();
        final int[] without = drawn.draw(1.0);
        int changed = 0;
        int left = SIZE.width();
        int right = 0;
        for (int i = 0; i < frame.length; i++)
        {
            if (frame[i] != without[i])
            {
                changed++;
                left = Math.min(left, i % SIZE.width());
                right = Math.max(right, i % SIZE.width());
            }
        }
        assertTrue(changed > PIXELS, name + ": " + changed);
        assertTrue(right - left < WIDTH, name + ": " + left + " to " + right);
    }

    /**
     * Test a frame of each move, in the order of a fight.
     *
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testMoves() throws IOException
    {
        try (DrawnStage stage = new DrawnStage(new ResourceKey("worlds/desert/levels/d-e/stage.json"),
                                               SIZE,
                                               UnaryOperator.identity()))
        {
            drawn = stage;
            until(CrumblingBoss.RISE, 100);
            check("rise");
            until(CrumblingBoss.ASSEMBLE, 15);
            check("assemble");
            until(CrumblingBoss.STAND, 10);
            check("stand");
            strike(10);
            until(CrumblingBoss.HURT, 10);
            check("hurt");
            until(CrumblingBoss.WALK, 10);
            check("walk");
            until(CrumblingBoss.SLAM, 30);
            check("slam");
            strike(getBoss().getHitPoints() - getBoss().getFullHitPoints() * 2 / 3);
            until(CrumblingBoss.FALL, 60);
            check("fall");
            hero = 100.0;
            until(CrumblingBoss.SLAM, 0);
            hero = 300.0;
            until(CrumblingBoss.SPIT, 30);
            check("spit");
            strike(getBoss().getHitPoints());
            until(CrumblingBoss.DIE, 100);
            check("die");
        }
    }
}
