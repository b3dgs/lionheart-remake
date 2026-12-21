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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test of {@link ActorAnimation}: the codes of {@code UpdateFramePointer} (objects.md, "Animations"), counted in steps.
 */
final class ActorAnimationTest
{
    /**
     * Start an animation of a kind made of the given animations.
     * 
     * @param animations The animations.
     * @return The cursor, on the sheet.
     */
    private static ActorAnimation of(String... animations)
    {
        final ActorAnimation animation = new ActorAnimation();
        animation.setSheet(ActorFixture.kind(10, null, animations).getSheet());
        return animation;
    }

    /**
     * Test the names of the parts of a chunk.
     */
    @Test
    void testNames()
    {
        assertEquals("move", ActorAnimation.getName("move", 0));
        assertEquals("move-2", ActorAnimation.getName("move", 1));
        assertEquals("jump-5", ActorAnimation.getName("jump", 4));
    }

    /**
     * Test an animation played once: 0 while it runs, -1 at its end and after, each frame lasting its steps. The big
     * explosion of 12 pictures of 4 steps ends at its 48th advance.
     */
    @Test
    void testOnce()
    {
        final ActorAnimation animation = of("star 12 4 once");
        assertTrue(animation.start("star"));

        for (int step = 1; step < 48; step++)
        {
            assertEquals(ActorAnimation.RUNNING, animation.advance(), "step " + step);
        }
        assertEquals(11, animation.getFrame());
        assertEquals(ActorAnimation.END, animation.advance());
        assertTrue(animation.isEnded());
        assertEquals(ActorAnimation.END, animation.advance());
    }

    /**
     * Test a part played backwards (the walk of boss 7 to the left): from its last frame to its first one, each frame
     * lasting its steps, then from its last frame again with 1 if it loops; -1 on its first frame if it is played once;
     * a start forwards plays it forwards again.
     */
    @Test
    void testBackward()
    {
        final ActorAnimation animation = of("move 3 2 loop", "star 2 1 once");
        assertTrue(animation.startBackward("move"));
        assertTrue(animation.isBackward());
        assertEquals(2, animation.getFrame());
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(2, animation.getFrame());
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(1, animation.getFrame());
        animation.advance();
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(0, animation.getFrame());
        animation.advance();
        assertEquals(ActorAnimation.LOOPED, animation.advance());
        assertEquals(2, animation.getFrame(), "from its last frame again");
        assertTrue(animation.startBackward("star"));
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(0, animation.getFrame());
        assertEquals(ActorAnimation.END, animation.advance());
        assertEquals(0, animation.getFrame(), "ended on its first frame");
        assertTrue(animation.start("move"));
        assertFalse(animation.isBackward());
        assertEquals(0, animation.getFrame());
        assertFalse(animation.startBackward("none"));
    }

    /**
     * Test a loop: 1 when it starts again, and the switch to the part {@code -loop} at the end of a part played once.
     */
    @Test
    void testLoops()
    {
        final ActorAnimation animation = of("move 2 1 loop", "jump 2 1 once", "jump-loop 3 1 loop", "turn 3 1 pingpong");
        animation.start("move");
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(ActorAnimation.LOOPED, animation.advance());
        assertEquals(0, animation.getIndex());

        animation.start("jump");
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(ActorAnimation.LOOPED, animation.advance());
        assertEquals("jump-loop", animation.getName());
        assertTrue(animation.is("jump"));

        animation.start("turn");
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(2, animation.getIndex());
        assertEquals(ActorAnimation.RUNNING, animation.advance());
        assertEquals(ActorAnimation.LOOPED, animation.advance());
        assertEquals(0, animation.getIndex());
    }

    /**
     * Test the parts: the next part, a missing part refused, no animation ending at once.
     */
    @Test
    void testParts()
    {
        final ActorAnimation animation = of("jump 1 1 once", "jump-2 1 1 once");
        assertTrue(animation.start("jump", 0));
        assertTrue(animation.nextPart());
        assertEquals(1, animation.getPart());
        assertFalse(animation.nextPart());
        assertFalse(animation.start("warn"));

        final ActorAnimation none = new ActorAnimation();
        assertEquals(ActorAnimation.END, none.advance());
        assertEquals(-1, none.getFrame());
    }
}
