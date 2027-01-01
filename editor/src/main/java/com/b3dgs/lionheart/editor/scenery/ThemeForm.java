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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.swing.EditorIcon;

/**
 * The form of a theme: where the view looks, then a page for the sky, one for the colours of the tiles and one for what
 * stands behind them.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class ThemeForm
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Space around the parts. */
    private static final int GAP = 8;
    /** Colour of a refusal. */
    private static final Color REFUSED = new Color(0xD03030);

    /** The theme. */
    private final ThemeDraft draft;
    /** The place of the view. */
    private final LookControls look;
    /** The sky. */
    private final SkyPage sky;
    /** The colours of the tiles. */
    private final ColorsPage colors;
    /** What stands behind the tiles. */
    private final ScenePage scene;
    /** Why the last change was refused. */
    private final JLabel refusal = new JLabel();
    /** The panel. */
    private final JPanel component = new Panel();

    /**
     * Create a form.
     * 
     * @param model The document.
     */
    ThemeForm(InspectorModel model)
    {
        super();
        draft = new ThemeDraft(model);
        final ThemePictures pictures = new ThemePictures(model);
        look = new LookControls(pictures.getStages(), pictures.getKey());
        final ThemePage.Change change = this::change;
        sky = new SkyPage(draft, change);
        colors = new ColorsPage(draft, change);
        scene = new ScenePage(draft, pictures, change);
        refusal.setForeground(REFUSED);
        final JTabbedPane pages = new JTabbedPane();
        pages.setName("themePages");
        pages.addTab("Sky", EditorIcon.THEME, sky.getComponent(), "The colours of the sky, from top to bottom");
        pages.addTab("Colours", EditorIcon.TILES, colors.getComponent(), "The colours of the tiles and of the objects");
        pages.addTab("Background", EditorIcon.SCENERY, scene.getComponent(), "What is behind the tiles, and the air");
        final JPanel top = new JPanel(new BorderLayout(GAP, GAP));
        top.add(look.getComponent(), BorderLayout.NORTH);
        top.add(OriginalNote.create(draft, pictures), BorderLayout.CENTER);
        top.add(refusal, BorderLayout.SOUTH);
        component.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        component.add(top, BorderLayout.NORTH);
        component.add(pages, BorderLayout.CENTER);
    }

    /**
     * Get the component of the form.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return component;
    }

    /**
     * Change a value of the theme.
     * 
     * @param path Its path.
     * @param value The value, {@code null} to remove it.
     * @param held {@code true} while the mouse drags.
     * @return {@code true} if the theme took it.
     */
    private boolean change(String path, Object value, boolean held)
    {
        if (held)
        {
            draft.hold(true);
        }
        final boolean done = draft.set(path, value);
        if (!held)
        {
            draft.hold(false);
        }
        show();
        return done;
    }

    /**
     * Show the document again if it changed.
     */
    void refresh()
    {
        if (draft.read())
        {
            show();
        }
    }

    /**
     * Show every value again.
     */
    private void show()
    {
        final String text = draft.getRefusal();
        refusal.setText(text.isEmpty() ? "" : "<html>Not changed: " + text.replace("<", "&lt;") + "</html>");
        sky.show();
        colors.show();
        scene.show();
    }

    /**
     * The panel: as narrow as the inspector is, never higher than it needs.
     */
    @SuppressWarnings("serial")
    private static final class Panel extends JPanel
    {
        /**
         * Create the panel.
         */
        Panel()
        {
            super(new BorderLayout(GAP, GAP));
        }

        @Override
        public Dimension getMinimumSize()
        {
            return new Dimension(0, getPreferredSize().height);
        }
    }
}
