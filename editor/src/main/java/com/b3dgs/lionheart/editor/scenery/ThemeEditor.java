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
package com.b3dgs.lionheart.editor.scenery;

import java.util.Map;
import java.util.WeakHashMap;

import javax.swing.JComponent;

import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.inspector.InspectorRow;
import com.b3dgs.lionengine.editor.swing.CustomInspector;

/**
 * The inspector of a theme file in the window of the editor, one {@link ThemeForm} by document, kept while the document
 * changes so that a colour can be dragged with the view beside it. Swing event thread only.
 */
public final class ThemeEditor implements CustomInspector
{
    /** The name of the inspector, bound to the schema of the theme files. */
    public static final String NAME = "lionheart:theme";

    /** The forms, by document. */
    private final Map<InspectorModel, ThemeForm> forms = new WeakHashMap<>();

    /**
     * Create the inspector.
     */
    public ThemeEditor()
    {
        super();
    }

    @Override
    public JComponent create(InspectorModel model, InspectorRow row)
    {
        final ThemeForm form = forms.computeIfAbsent(model, ThemeForm::new);
        form.refresh();
        return form.getComponent();
    }
}
