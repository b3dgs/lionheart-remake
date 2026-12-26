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
package com.b3dgs.lionheart.debug;

import java.util.Locale;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.fight.Fighter;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;

/**
 * The state of each hero in text: his pose, his picture, his place in pixels of the map, his speed, his hit points, his
 * lives, the steps he is pushed, his stroke.
 */
final class StateDrawing
{
    /** Colour of the text. */
    static final int COLOR = 0xFFFFFF60;

    /** The play. */
    private final DebugPlay play;
    /** The texts. */
    private final DebugText text;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param text The texts.
     */
    StateDrawing(DebugPlay play, DebugText text)
    {
        super();

        this.play = play;
        this.text = text;
    }

    /**
     * Draw the state of the heroes.
     * 
     * @param frame The frame.
     * @param x The left of the lines.
     * @param top The top of the first line.
     * @param width The width of the lines at most.
     * @return The top of the line after the last one.
     */
    int render(CommandBuffer frame, int x, int top, int width)
    {
        int y = top;
        for (int player = 0; player < play.simulation().getPlayerCount(); player++)
        {
            if (play.simulation().getHero(player) != World.NO_OBJECT)
            {
                describe(play.fights().get(player), player);
                y = text.drawWrapped(frame, x, y, width, COLOR);
            }
        }
        return y;
    }

    /**
     * Write the state of a hero in the text.
     * 
     * @param fighter The fighter of the player.
     * @param player The player.
     */
    private void describe(Fighter fighter, int player)
    {
        final Simulation simulation = play.simulation();
        final Heroes heroes = play.heroes();
        final long id = simulation.getHero(player);
        final Hero hero = heroes.get(id);
        final Transformable place = simulation.getTransformables().get(id);
        final Stock stock = simulation.getStock(player);
        text.start()
            .append('P')
            .append(player + 1)
            .append(' ')
            .append(heroes.getPose(hero).toUpperCase(Locale.ROOT))
            .append(" PIC ")
            .append(hero.getPicture())
            .append(" X ")
            .append(Math.round(Scale.toPixels(place.getX())))
            .append(" Y ")
            .append(Math.round(Scale.toPixels(place.getY() - place.getHeight() / 2.0)))
            .append(" VX ")
            .append(Math.round(Scale.toPixels(hero.getSpeedX() * Scale.STEP_SECONDS)))
            .append(" HP ")
            .append(stock.getHitPoints())
            .append('/')
            .append(stock.getHearts())
            .append(" L ")
            .append(stock.getLives())
            .append(" PUSH ")
            .append(hero.getPushed())
            .append(" STROKE ")
            .append(fighter.getType())
            .append(':')
            .append(fighter.getCounter());
    }
}
