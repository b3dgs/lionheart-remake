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
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.panel.ClockView;
import com.b3dgs.lionheart.panel.HintView;

/**
 * The drawing of a run whose time counts (the speedrun, the battle) over the play: the clock in the view of the player
 * ({@link ClockView}), then what the end of the run tells ({@link HintView}). It decides nothing. Call {@link
 * #close()} when the stage is left.
 */
final class SpeedrunDrawing implements AutoCloseable
{
    /** The play. */
    private final StagePlay play;
    /** The run. */
    private final ModeRun run;
    /** The clock. */
    private final SpeedrunClock clock;
    /** The drawing of the clock. */
    private final ClockView clockView;
    /** The drawing of the end. */
    private final HintView endView;
    /** The steps whose text is kept. */
    private long shown;
    /** The time as the player reads it. */
    private final StringBuilder time = new StringBuilder();

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param run The run.
     * @param clock The clock of the play.
     * @param services The services of the launcher.
     * @param cache The images of the scene.
     */
    SpeedrunDrawing(StagePlay play, ModeRun run, SpeedrunClock clock, PlayServices services, ImageCache cache)
    {
        super();

        this.play = play;
        this.run = run;
        this.clock = clock;
        ClockView.writeTime(time, shown);
        clockView = new ClockView(cache, services.resources(), services.textures());
        endView = new HintView(cache, services.resources(), services.textures());
    }

    /**
     * Draw the clock, unless the play has no time any more, and the end of the run; nothing while the play is black
     * ({@link StagePlay#isBlack()}).
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    void render(CommandBuffer frame)
    {
        if (play.isBlack())
        {
            return;
        }
        play.getView(0).openFront(frame);
        final Viewport view = play.getView(0).getFront();
        if (clock.hasTime())
        {
            if (clock.getSteps() != shown)
            {
                shown = clock.getSteps();
                ClockView.writeTime(time, shown);
            }
            // In a shared view the swords are beside the panels, at the sides: nothing is under the clock
            final boolean underSword = play.getPlayerCount() == 1 && play.getPanel(0).isSwordVisible();
            clockView.render(frame, time, view, underSword ? ClockView.TOP_UNDER_SWORD : ClockView.TOP);
        }
        if (run.isEnded())
        {
            endView.renderMiddle(frame, run.getText(), view);
        }
        frame.resetViewport();
    }

    @Override
    public void close()
    {
        clockView.close();
        endView.close();
    }
}
