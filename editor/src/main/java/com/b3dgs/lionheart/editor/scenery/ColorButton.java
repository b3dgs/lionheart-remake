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
import java.awt.Dimension;
import java.awt.Insets;
import java.util.List;
import java.util.function.IntSupplier;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

/**
 * The button of a colour: it shows the colour, a press opens its editor under it.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class ColorButton
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Width of the editor. */
    private static final int WIDTH = 300;
    /** Side of the colour. */
    private static final int SIDE = 16;
    /** Space around the editor. */
    private static final int GAP = 8;

    /** The button. */
    private final JButton button = new JButton();
    /** The colour. */
    private final IntSupplier color;
    /** The editor. */
    private final ColorPicker picker;

    /**
     * Create a button.
     * 
     * @param name What the colour is.
     * @param color Gives the colour, {@code 0xRRGGBB}.
     * @param change Takes the colour changed.
     */
    ColorButton(String name, IntSupplier color, ColorPicker.Listener change)
    {
        super();
        this.color = color;
        picker = new ColorPicker(change);
        final JPopupMenu popup = new JPopupMenu();
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        panel.add(picker.getComponent());
        panel.setPreferredSize(new Dimension(WIDTH, panel.getPreferredSize().height));
        popup.add(panel);
        button.setName(name);
        button.setMargin(new Insets(2, 2, 2, 2));
        button.getAccessibleContext().setAccessibleName(name);
        button.addActionListener(event -> popup.show(button, 0, button.getHeight()));
        refresh();
    }

    /**
     * Get the component.
     * 
     * @return The button.
     */
    JComponent getComponent()
    {
        return button;
    }

    /**
     * Show the colour again.
     */
    void refresh()
    {
        final int shown = color.getAsInt();
        button.setIcon(new ColorSquare(SIDE, shown, false));
        button.setText(CopperSteps.format(shown));
        button.setToolTipText(CopperSteps.format(shown));
        picker.show(shown, true, List.of());
    }
}
