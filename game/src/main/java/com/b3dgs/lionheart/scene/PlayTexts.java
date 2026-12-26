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

/**
 * The texts drawn over a stage: the hints of a training ({@link TrainingDrawing}) and who is awaited
 * ({@link WaitDrawing}). Call {@link #close()} when the stage is left.
 */
final class PlayTexts implements AutoCloseable
{
    /** The drawing of the hints, {@code null} for a stage without hint. */
    private final TrainingDrawing training;
    /** The drawing of who is awaited, {@code null} where nobody is. */
    private final WaitDrawing waits;

    /**
     * Create the texts of a stage.
     * 
     * @param play The play.
     * @param hints The hints shown to the players.
     * @param services The services of the launcher.
     * @param cache The images of the scene.
     */
    PlayTexts(StagePlay play, TrainingHints hints, PlayServices services, ImageCache cache)
    {
        super();

        final boolean hinted = !play.getStage().getFile().hints().isEmpty();
        training = hinted ? new TrainingDrawing(play, hints, services, cache) : null;
        waits = WaitDrawing.of(play, services, cache);
    }

    /**
     * Draw the texts.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    void render(CommandBuffer frame)
    {
        if (training != null)
        {
            training.render(frame);
        }
        if (waits != null)
        {
            waits.render(frame);
        }
    }

    @Override
    public void close()
    {
        if (training != null)
        {
            training.close();
        }
        if (waits != null)
        {
            waits.close();
        }
    }
}
