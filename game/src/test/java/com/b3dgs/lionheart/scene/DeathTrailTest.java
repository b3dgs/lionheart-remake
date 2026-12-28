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

import java.util.function.UnaryOperator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.HeroSprites;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the trail of the sword of a hero who dies in a stroke (docs/game.md, "Sword trail of a death"): it is not drawn over
 * the pictures of his death.
 */
final class DeathTrailTest
{
    /** Most steps to a trail, or of a death. */
    private static final int LIMIT = 400;

    /**
     * Test every step from the hit that kills him, or from the bite of an eater, to the end of his death.
     * 
     * @param eaten {@code true} if he is eaten.
     */
    @ParameterizedTest
    @ValueSource(booleans = { false, true })
    void testDeath(boolean eaten)
    {
        try (DrawnStage stage = new DrawnStage("1-1", new ViewSize(320, 240), UnaryOperator.identity()))
        {
            final StagePlay play = stage.getPlay();
            stage.step(50);
            int steps = 0;
            while (play.getLook(0).trail == HeroSprites.NO_TRAIL && steps < LIMIT)
            {
                final boolean first = steps % 20 == 0;
                stage.getInput().setDigital(Actions.ATTACK, true, first, false);
                stage.getInput().setDigital(Actions.RIGHT, true, first, false);
                stage.step(1);
                steps++;
            }
            assertTrue(steps < LIMIT, "a trail");
            final Hero hero = play.getHeroes().get(play.getHero(0));
            if (eaten)
            {
                hero.startEaten();
            }
            else
            {
                assertTrue(hero.die(play.getPlace(0)));
            }
            int dying = 0;
            while ((hero.isDying() || hero.isEaten()) && dying < LIMIT)
            {
                stage.step(1);
                assertEquals(HeroSprites.NO_TRAIL, play.getLook(0).trail, "step " + dying + " of the death");
                dying++;
            }
            assertTrue(dying > 10, "a death");
        }
    }
}
