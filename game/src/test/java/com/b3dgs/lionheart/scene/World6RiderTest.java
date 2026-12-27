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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the drawing of the hero on his dragon in world 6 between two steps (owner, 2026-12-27: "hero and dragon does not
 * seem to be perfectly synced on rendering or position (as if missing one loop turn)"): the pixels between them are
 * the same at every part of a step, and change only with the picture of the dragon, by the move of its saddle.
 */
final class World6RiderTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Parts of a step drawn. */
    private static final double[] ALPHAS =
    {
        0.0, 0.1, 0.25, 0.5, 0.75, 0.9, 1.0
    };
    /** Steps before the hero sits on his dragon. */
    private static final int LAND = 30;
    /** Steps holding each action. */
    private static final int HOLD = 25;
    /** Columns from the left of the dragon to the middle of the hero: 42 to {@code heroX}, 16 to his middle. */
    private static final int COLUMNS = 58;
    /** Heights of the bob of the saddle, pixels. */
    private static final int HEIGHTS = 7;

    /**
     * Find the dragon of the play.
     *
     * @param actors The actors.
     * @return The dragon, {@link World#NO_OBJECT} for none.
     */
    private static long findMount(Actors actors)
    {
        long found = World.NO_OBJECT;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof Mount)
            {
                found = id;
            }
        }
        return found;
    }

    /**
     * Test the pixels between the hero and the dragon at rest, up, down, and with the hero moving on the screen.
     *
     * @param stage The stage: the flight, then the one of the metal dragon.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "6-1", "6-e"
    })
    void testSitsOnTheDragon(String stage)
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        final ViewSize size = new ViewSize(320, 240);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            StageStart.of(new ResourceKey("worlds/world-6/levels/"
                                                                          + stage
                                                                          + "/stage.json")),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final ActionFrame input = new ActionFrame(Actions.LIST);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(input));
            for (int i = 0; i < LAND; i++)
            {
                play.step(inputs);
                drawing.step();
            }
            final Hero hero = play.getHeroes().get(play.getHero(0));
            assertTrue(hero.isFlying(), "on his dragon");
            final PlayerView view = play.getView(0);
            final List<Long> lines = new ArrayList<>();
            int checked = 0;
            for (final Action action : List.of(Actions.DOWN, Actions.UP, Actions.RIGHT, Actions.LEFT))
            {
                for (int i = 0; i < HOLD; i++)
                {
                    hero.setPushed(1);
                    input.setDigital(action, true, i == 0, false);
                    final boolean sat = isCarried(hero);
                    play.step(inputs);
                    drawing.step();
                    if (sat && isCarried(hero))
                    {
                        final long line = check(play, drawing, view);
                        if (!lines.contains(Long.valueOf(line)))
                        {
                            lines.add(Long.valueOf(line));
                        }
                        checked++;
                    }
                }
                input.clear();
            }
            assertTrue(checked > HOLD * 3, "carried");
            assertTrue(lines.size() <= HEIGHTS, "the bob of the saddle only: " + lines);
        }
    }

    /**
     * Tell whether a hero sits on his dragon.
     *
     * @param hero The hero.
     * @return {@code true} if the saddle carries him.
     */
    private static boolean isCarried(Hero hero)
    {
        return hero.isFlying() && !hero.isInAir() && hero.getGround() < 0;
    }

    /**
     * Check the pixels between the hero and his dragon in the last step.
     *
     * @param play The play.
     * @param drawing Its drawing.
     * @param view The view.
     * @return The lines from the top of the dragon to the feet of the hero.
     */
    private static long check(StagePlay play, PlayDrawing drawing, PlayerView view)
    {
        final Transformable dragon = play.getActors().getTransformable(findMount(play.getActors()));
        final long lines = Math.round(drawing.getHeroFeet(view, 0, 1.0)) - Math.round(view.getScreenY(dragon, 1.0));
        for (final double alpha : ALPHAS)
        {
            assertEquals(COLUMNS,
                         Math.round(drawing.getHeroX(view, 0, alpha)) - Math.round(view.getScreenX(dragon, alpha)),
                         "columns at " + alpha);
            assertEquals(lines,
                         Math.round(drawing.getHeroFeet(view, 0, alpha)) - Math.round(view.getScreenY(dragon, alpha)),
                         "lines at " + alpha + ", hero " + Scale.toPixels(play.getPlace(0).getY()));
        }
        return lines;
    }
}
