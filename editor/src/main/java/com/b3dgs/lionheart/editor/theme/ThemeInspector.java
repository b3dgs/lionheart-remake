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
package com.b3dgs.lionheart.editor.theme;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JComponent;

import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.inspector.InspectorRow;
import com.b3dgs.lionengine.editor.swing.CustomInspector;

/**
 * The inspector of the source of a theme in the window of the editor: it creates a {@link ThemePanel} and remembers
 * the choices of the themes made since the window is open. Swing event thread only.
 */
public final class ThemeInspector implements CustomInspector
{
    /** The name of the inspector, bound to {@link ThemeChoices#getSourceSchema()}. */
    public static final String NAME = "lionheart:theme-source";

    /** The choices of the themes on the disk, by document. */
    private final Map<File, ThemeChoices> made = new HashMap<>();

    /**
     * Create the inspector.
     */
    public ThemeInspector()
    {
        super();
    }

    @Override
    public JComponent create(InspectorModel model, InspectorRow row)
    {
        return new ThemePanel(model, row, made, null);
    }
}
