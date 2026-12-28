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

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.panel.HintView;
import com.b3dgs.lionheart.stage.StageHint;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The drawing of the hints of a stage over the play: the text of the hint of each player ({@link TrainingHints}) in
 * his view ({@link HintView}). It decides nothing. Call {@link #close()} when the stage is left.
 */
final class TrainingDrawing implements AutoCloseable
{
    /** The play. */
    private final StagePlay play;
    /** The hints shown. */
    private final TrainingHints hints;
    /** The texts. */
    private final TrainingTexts texts;
    /** The drawing of a text. */
    private final HintView view;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param hints The hints shown to the players.
     * @param services The services of the launcher.
     * @param cache The images of the scene.
     */
    TrainingDrawing(StagePlay play, TrainingHints hints, PlayServices services, ImageCache cache)
    {
        super();

        this.play = play;
        this.hints = hints;
        texts = TrainingTexts.of(services);
        view = new HintView(cache, services.resources(), services.textures());
    }

    /**
     * Draw the hint of each player in his view; nothing while the play is black ({@link StagePlay#isBlack()}).
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    void render(CommandBuffer frame)
    {
        if (play.isBlack())
        {
            return;
        }
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final StageHint hint = hints.get(player);
            if (hint != null)
            {
                final PlayerView shown = play.getView(player);
                shown.openFront(frame);
                view.render(frame, texts.get(hint), shown.getFront());
            }
        }
        frame.resetViewport();
    }

    @Override
    public void close()
    {
        view.close();
    }
}
