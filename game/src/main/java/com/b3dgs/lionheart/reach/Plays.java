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
package com.b3dgs.lionheart.reach;

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.StagePlay;
import com.b3dgs.lionheart.scene.StageStart;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The plays of a stage, never drawn, each new and alike.
 */
final class Plays
{
    /** The resources of the stage, their files kept in memory. */
    private final Resources resources;
    /** The stage and how it starts. */
    private final StageStart stage;
    /** The size of the view. */
    private final ViewSize view;
    /** The texts of the panel. */
    private final StringTable strings;

    /**
     * Create the plays of a stage.
     * 
     * @param resources The resources of the game and of the stage.
     * @param stage The stage and how it starts.
     * @param view The size of the view.
     */
    Plays(Resources resources, StageStart stage, ViewSize view)
    {
        super();

        this.resources = KeptFiles.keep(resources);
        this.stage = stage;
        this.view = view;
        strings = Strings.load(resources, Strings.REFERENCE);
    }

    /**
     * Create a play.
     * 
     * @param from The place of the hero, {@code null} for the start of the stage.
     * @return The run, to close.
     */
    Run open(Place from)
    {
        final StagePlay play = new StagePlay(resources,
                                             new SheetGroup(new ImageCache(resources, new NoTextures())),
                                             stage,
                                             Actions.createPlayers(1),
                                             List.of(new PlayerView(0, view)),
                                             strings);
        if (from != null)
        {
            play.place(0, from.x(), from.feet());
        }
        return new Run(play);
    }
}
