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

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.fight.Fighter;
import com.b3dgs.lionheart.fight.Fights;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The debug view of a development build (requirement G8): over each view, the state of each hero (pose, picture,
 * place in pixels of the map, speed, hit points, lives, steps pushed, stroke) and the hit points of each actor that
 * can be hit, above it. Developer text in English, not localized. It changes nothing of the play.
 */
public final class DebugView
{
    /** Font of the text. */
    public static final ResourceKey FONT = new ResourceKey("panel/fonts/font-panel.fnt");
    /** Layer of the text, above the panel and the touch controls. */
    public static final int LAYER = 70;
    /** Colour of the text of a hero. */
    public static final int HERO = 0xFFFFFF60;
    /** Colour of the hit points of an actor. */
    public static final int ACTOR = 0xFFFF6060;
    /** Line of the first text, under the panel. */
    private static final int TOP = 24;
    /** Margin of the text. */
    private static final int LEFT = 4;
    /** Lines above an actor of its hit points. */
    private static final int ABOVE = 8;

    /** The font. */
    private final BitmapFont bitmapFont;
    /** The style of the texts. */
    private final TextStyle textStyle = new TextStyle().layer(LAYER);
    /** The text, reused. */
    private final StringBuilder text = new StringBuilder();
    /** A line of the text, reused. */
    private final StringBuilder line = new StringBuilder();
    /** The actors drawn, grown when needed. */
    private long[] drawn = new long[0];

    /**
     * Create the view.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the font cannot be read.
     */
    public DebugView(Resources resources, SheetGroup group)
    {
        super();

        bitmapFont = new FontLoader(resources).load(group, FONT);
    }

    /**
     * Draw the debug view over the views of the players.
     * 
     * @param frame The frame.
     * @param simulation The play.
     * @param heroes The heroes.
     * @param fights The fight.
     * @param actors The actors.
     * @param views The view of each player.
     */
    public void render(CommandBuffer frame,
                       Simulation simulation,
                       Heroes heroes,
                       Fights fights,
                       Actors actors,
                       Iterable<PlayerView> views)
    {
        for (final PlayerView view : views)
        {
            final Viewport viewport = view.getView().getViewport();
            int y = viewport.y() + TOP;
            for (int player = 0; player < simulation.getPlayerCount(); player++)
            {
                describe(simulation, heroes, fights.get(player), player);
                y = renderWrapped(frame, viewport.x() + LEFT, y, viewport.width() - LEFT * 2);
            }
            renderActors(frame, actors, view);
        }
    }

    /**
     * Draw the text in lines that fit a width, broken between words, so that no line is cut by the edge of a view of
     * 280, 320 or more columns, or of half of it with two players. A word wider than the width stays whole on its line.
     * 
     * @param frame The frame.
     * @param x The left of the lines.
     * @param top The top of the first line.
     * @param width The width of the lines at most.
     * @return The top of the line after the last one.
     */
    private int renderWrapped(CommandBuffer frame, int x, int top, int width)
    {
        int y = top;
        line.setLength(0);
        int start = 0;
        while (start < text.length())
        {
            int end = text.indexOf(" ", start);
            if (end < 0)
            {
                end = text.length();
            }
            final int before = line.length();
            if (before > 0)
            {
                line.append(' ');
            }
            line.append(text, start, end);
            if (before > 0 && bitmapFont.getWidth(line, 1) > width)
            {
                line.setLength(before);
                bitmapFont.draw(frame, line, x, y, textStyle.tint(HERO));
                y += bitmapFont.getLineHeight();
                line.setLength(0);
                line.append(text, start, end);
            }
            start = end + 1;
        }
        // CharSequence.isEmpty needs the API 35 of Android, which the minimum 26 has not
        final int rest = line.length();
        if (rest > 0)
        {
            bitmapFont.draw(frame, line, x, y, textStyle.tint(HERO));
            y += bitmapFont.getLineHeight();
        }
        return y;
    }

    /**
     * Write the state of a hero in the text.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param fighter The fighter of the player.
     * @param player The player.
     */
    private void describe(Simulation simulation, Heroes heroes, Fighter fighter, int player)
    {
        final long id = simulation.getHero(player);
        final Hero hero = heroes.get(id);
        final Transformable place = simulation.getTransformables().get(id);
        final Stock stock = simulation.getStock(player);
        text.setLength(0);
        text.append('P')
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

    /**
     * Draw the hit points of the actors that can be hit, above them, kept inside the view.
     * 
     * @param frame The frame.
     * @param actors The actors.
     * @param view The view.
     */
    private void renderActors(CommandBuffer frame, Actors actors, PlayerView view)
    {
        if (drawn.length < actors.getCount())
        {
            drawn = new long[actors.getCount() * 2];
        }
        final Viewport viewport = view.getView().getViewport();
        final int count = actors.copyDrawn(drawn);
        for (int i = 0; i < count; i++)
        {
            final Actor actor = actors.get(drawn[i]);
            if (actor.isHittable())
            {
                final Transformable place = actors.getTransformable(drawn[i]);
                text.setLength(0);
                text.append(actor.getHitPoints());
                final double right = (double) viewport.x() + viewport.width() - bitmapFont.getWidth(text, 1);
                final double x = Math.clamp(viewport.x() + view.getScreenX(place, 1.0), viewport.x(), right);
                final double bottom = (double) viewport.y() + viewport.height() - bitmapFont.getLineHeight();
                final double y = Math.clamp(viewport.y() + view.getScreenY(place, 1.0) - ABOVE, viewport.y(), bottom);
                bitmapFont.draw(frame, text, x, y, textStyle.tint(ACTOR));
            }
        }
    }
}
