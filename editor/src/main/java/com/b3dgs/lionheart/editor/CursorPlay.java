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
package com.b3dgs.lionheart.editor;

import com.b3dgs.lionengine.editor.PlayFrom;
import com.b3dgs.lionengine.editor.PlayStart;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play from the cursor of the editor (engine ADR-0446): the stage beside the level shown ({@link LevelStage}) played
 * in a window of its own ({@link PlayWindow}), on a thread of its own, the hero of the first player placed at the
 * point of the cursor. Closing the window ends the play; the editor is not waited for and keeps its own state.
 */
final class CursorPlay implements PlayFrom
{
    /** Start of the refusal of a level without a stage beside it. */
    static final String NO_STAGE = "No stage file beside the level that plays it: ";
    /** Name of the thread of a play. */
    static final String THREAD = "lionheart-play-from-cursor";

    /**
     * Create the hook.
     */
    CursorPlay()
    {
        super();
    }

    /** Scale of the window: the original frame three times. */
    static final int SCALE = 3;

    /**
     * Get the display request of the window of a play: the original frame at the scale {@value #SCALE}, in a window.
     * 
     * @return The request, {@link ScreenMode#WINDOWED}.
     */
    static DisplayRequest request()
    {
        final ViewSize frame = Game.frameOriginal();
        return new DisplayRequest(ScreenMode.WINDOWED,
                                  null,
                                  new WindowSize(frame.width() * SCALE, frame.height() * SCALE),
                                  Game.display().scalingPolicy(),
                                  Game.display().filters());
    }

    /**
     * Get the window of a play from a start, without opening it.
     * 
     * @param start The level, its resources as edited and the point.
     * @return The window to run.
     * @throws IllegalArgumentException If no stage file beside the level plays it.
     */
    static PlayWindow prepare(PlayStart start)
    {
        final LevelStage stage = LevelStage.find(start.resources(), start.level());
        if (stage == null)
        {
            throw new IllegalArgumentException(NO_STAGE + start.level().path());
        }
        return new PlayWindow(start, stage);
    }

    @Override
    public void play(PlayStart start)
    {
        final Thread thread = new Thread(prepare(start), THREAD);
        thread.setDaemon(true);
        thread.start();
    }
}
