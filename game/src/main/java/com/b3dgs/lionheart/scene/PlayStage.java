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

import java.util.List;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A stage loaded in the play scene: its pictures, its {@link StagePlay} and its {@link PlayDrawing}. Call
 * {@link #close()} when another stage is loaded or the scene ends.
 */
final class PlayStage implements AutoCloseable
{
    /** The sheets of the stage. */
    private final SheetGroup group;
    /** The pictures of the stage. */
    private final ImageCache cache;
    /** The play. */
    private final StagePlay play;
    /** The drawing. */
    private final PlayDrawing drawing;
    /** The hints of the stage shown to the players. */
    private final TrainingHints hints;
    /** The drawing of the hints, {@code null} for a stage without hint. */
    private final TrainingDrawing hintDrawing;

    /**
     * Load a stage.
     * 
     * @param services The services of the launcher.
     * @param start How the stage starts.
     * @param players The players.
     * @param views The view of each player.
     * @param size The size of the frame.
     */
    PlayStage(PlayServices services, StageStart start, List<Player> players, List<PlayerView> views, ViewSize size)
    {
        super();

        cache = new ImageCache(services.resources(), services.textures());
        group = new SheetGroup(cache);
        play = new StagePlay(services.resources(), group, start, players, views, services.strings());
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final Hero hero = play.getHeroes().get(play.getHero(player));
            hero.getAssist().setEnabled(services.assistedJump());
            hero.getStick().setJumpWithUp(services.jumpWithUp());
            views.get(player).setPictureOptions(services.pictureOptions());
        }
        drawing = new PlayDrawing(play, services.resources(), cache, group, services.textures(), size.height());
        hints = TrainingHints.of(play);
        hintDrawing = play.getStage().getFile().hints().isEmpty() ? null
                                                                  : new TrainingDrawing(play, hints, services, cache);
    }

    /**
     * Get the sheets of the stage.
     * 
     * @return The sheets.
     */
    SheetGroup getGroup()
    {
        return group;
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    StagePlay getPlay()
    {
        return play;
    }

    /**
     * Get the drawing.
     * 
     * @return The drawing.
     */
    PlayDrawing getDrawing()
    {
        return drawing;
    }

    /**
     * Follow a step of the play: the effects of the pictures, then the hint of each player.
     */
    void step()
    {
        drawing.step();
        hints.step();
    }

    /**
     * Draw the stage in the views of the players, then its hints.
     * 
     * @param frame The frame.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame, double alpha)
    {
        drawing.render(frame, alpha);
        if (hintDrawing != null)
        {
            hintDrawing.render(frame);
        }
    }

    @Override
    public void close()
    {
        if (hintDrawing != null)
        {
            hintDrawing.close();
        }
        drawing.close();
        play.close();
    }
}
