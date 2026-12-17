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

import com.b3dgs.lionengine.editor.EditorExtension;
import com.b3dgs.lionengine.editor.EditorRegistry;
import com.b3dgs.lionengine.editor.EngineExtension;
import com.b3dgs.lionengine.editor.swing.SwingLauncher;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The editor launcher of the game: the desktop editor of the engine, its window or its command line, with the
 * extension of the engine and this one, which gives the actions of the game, its scale and base view, and its playtest
 * hook ({@link FirstScenePlaytest}). Register here what the game adds: its trait factories and formats. The data of
 * the game is at the root of the class path ({@link Game#RESOURCES} is empty), so the data folder given to a command,
 * {@code game/src/main/resources}, is the root of the keys and no root is added.
 */
public final class Editor implements EditorExtension
{
    /**
     * Open the editor window on the data folders given, or on none, when a display is there; otherwise run a command
     * of the editor with the extension of the game, then exit with its code.
     * 
     * @param args The data folders of the window, or the command ({@code validate}, {@code serve}, {@code playtest},
     *            {@code help}...) and its arguments.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        SwingLauncher.run(args, new EngineExtension(), new Editor());
    }

    /**
     * Create the extension of the game.
     */
    public Editor()
    {
        super();
    }

    @Override
    public void register(EditorRegistry registry)
    {
        for (final Action action : Actions.LIST)
        {
            registry.addAction(action);
        }
        registry.setPixelsPerMeter(Scale.PIXELS_PER_METER);
        registry.setLogicalFrame(ViewMode.BASE.getMinWidth(), ViewMode.BASE.getHeight());
        registry.setPlaytest(new FirstScenePlaytest());
    }
}
