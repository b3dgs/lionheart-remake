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
package com.b3dgs.lionheart.menu;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * A model of the launcher menu over the memory provider of the engine, for the tests: what the model asked of the game
 * is kept in {@link #asked}, the pings played in {@link #pings}.
 */
final class LauncherFixture
{
    /** The resources. */
    static final Resources RESOURCES = Game.createResources();

    /** The storage. */
    final MemoryProvider storage = new MemoryProvider();
    /** What the model asked of the game. */
    final List<String> asked = new ArrayList<>();
    /** The pings played. */
    final List<String> pings = new ArrayList<>();
    /** The saves. */
    final Saves saves = new Saves(storage, new Log((level, message, error) ->
    {
        // Silent
    }));
    /** The sounds. */
    private final MenuSound sound = new MenuSound()
    {
        @Override
        public void ping()
        {
            pings.add("ping");
        }

        @Override
        public void tune(int number)
        {
            // Nothing
        }
    };

    /**
     * Create the fixture, the options read.
     */
    LauncherFixture()
    {
        super();

        saves.loadOptions();
    }

    /**
     * Create a model on a platform that offers everything: every filter, the touch controls, the view, the vertical
     * synchronization.
     * 
     * @return The model.
     */
    LauncherModel model()
    {
        return model(new LauncherModel.Features(filter -> true, true, true, true, "fr"), true);
    }

    /**
     * Create a model.
     * 
     * @param features What the platform offers.
     * @param quit {@code true} if the platform can quit.
     * @return The model.
     */
    LauncherModel model(LauncherModel.Features features, boolean quit)
    {
        final LauncherModel.Requests requests = new LauncherModel.Requests(() -> asked.add("start"),
                                                                           () -> asked.add("resume"),
                                                                           quit ? () -> asked.add("quit") : null,
                                                                           strings -> asked.add("language "
                                                                                                + strings.getLanguage()),
                                                                           bindings -> asked.add("bindings "
                                                                                                 + bindings.size()),
                                                                           options -> asked.add("display "
                                                                                                + options.filter()
                                                                                                + " "
                                                                                                + options.wholeScaling()
                                                                                                + (options.verticalSync() ? ""
                                                                                                    : " unsynchronized")),
                                                                           options -> asked.add("volumes "
                                                                                                + options.musicVolume()
                                                                                                + " "
                                                                                                + options.effectsVolume()));
        return new LauncherModel(RESOURCES, saves, Strings.load(RESOURCES, Strings.REFERENCE), features, requests, sound);
    }

    /**
     * Get the options.
     * 
     * @return The options now.
     */
    Options options()
    {
        return saves.getOptions();
    }
}
