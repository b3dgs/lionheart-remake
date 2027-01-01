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
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import com.b3dgs.lionengine.editor.swing.EditorIcon;

/**
 * The editor of a copper list: its bar, and the line and the colour of the key selected.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class GradientEditor implements GradientBar.Listener
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Space between the parts. */
    private static final int GAP = 8;
    /** The highest line. */
    private static final int MAX_LINE = 4095;

    /** Takes the keys. */
    private final Listener listener;
    /** The panel. */
    private final JPanel component = new JPanel(new BorderLayout(GAP, GAP));
    /** The bar. */
    private final GradientBar bar = new GradientBar(this);
    /** The colour of the key selected. */
    private final ColorPicker picker = new ColorPicker(this::color);
    /** The line of the key selected. */
    private final JSpinner line = new JSpinner(new SpinnerNumberModel(0, 0, MAX_LINE, 1));
    /** Removes the key. */
    private final JButton removing = new JButton("Remove", EditorIcon.REMOVE);
    /** The keys. */
    private List<ColorKey> keys = List.of();
    /** The key selected. */
    private int selected;
    /** {@code true} while the keys are shown, not changed by the user. */
    private boolean showing;

    /**
     * Create an editor.
     * 
     * @param listener Takes the keys.
     */
    GradientEditor(Listener listener)
    {
        super();
        this.listener = listener;
        line.setName("line");
        line.getAccessibleContext().setAccessibleName("Line of the key colour");
        line.setToolTipText("Line of the key colour, from the top");
        line.addChangeListener(event ->
        {
            if (!showing)
            {
                move(((Number) line.getValue()).intValue(), false);
            }
        });
        final JButton adding = new JButton("Add", EditorIcon.ADD);
        adding.setToolTipText("Add a key colour half way to the next one, or double click on the bar");
        adding.addActionListener(event -> addAfter());
        removing.setToolTipText("Remove the key colour selected, or the delete key");
        removing.addActionListener(event -> remove());
        final JPanel buttons = new JPanel(new GridLayout(1, 2, GAP, GAP));
        buttons.add(adding);
        buttons.add(removing);
        final JPanel place = new JPanel(new BorderLayout(GAP, GAP));
        final JLabel label = new JLabel("Line");
        label.setLabelFor(line);
        place.add(label, BorderLayout.LINE_START);
        place.add(line, BorderLayout.CENTER);
        final JPanel top = new JPanel(new BorderLayout(GAP, GAP));
        top.add(buttons, BorderLayout.NORTH);
        top.add(place, BorderLayout.CENTER);
        top.add(picker.getComponent(), BorderLayout.SOUTH);
        final JPanel side = new JPanel(new BorderLayout());
        side.add(top, BorderLayout.NORTH);
        component.add(bar, BorderLayout.LINE_START);
        component.add(side, BorderLayout.CENTER);
    }

    /**
     * Get the component of the editor.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return component;
    }

    /**
     * Show keys.
     * 
     * @param shown The keys, one at least.
     * @param lines The line after the last one shown.
     * @param amiga {@code true} to give colours of the Amiga only.
     * @param colors The colours of the theme, to take one again.
     */
    void show(List<ColorKey> shown, int lines, boolean amiga, List<Integer> colors)
    {
        keys = new ArrayList<>(shown);
        selected = Math.clamp(selected, 0, keys.size() - 1);
        showing = true;
        line.setValue(Integer.valueOf(keys.get(selected).line()));
        showing = false;
        removing.setEnabled(keys.size() > 1);
        bar.show(keys, selected, lines);
        picker.show(keys.get(selected).color(), amiga, colors);
    }

    /**
     * Add a key between the one selected and the next one.
     */
    private void addAfter()
    {
        final int from = keys.get(selected).line();
        final int to = selected + 1 < keys.size() ? keys.get(selected + 1).line() : from + 2 * GAP;
        add((from + to) / 2);
    }

    @Override
    public void select(int index)
    {
        selected = index;
        listener.refresh();
    }

    @Override
    public void add(int wanted)
    {
        final int at = Math.clamp(wanted, 0, MAX_LINE);
        final List<ColorKey> next = new ArrayList<>(keys);
        int index = 0;
        while (index < next.size() && next.get(index).line() < at)
        {
            index++;
        }
        if (index == next.size() || next.get(index).line() != at)
        {
            next.add(index, new ColorKey(at, ColorKey.colorAt(keys, at)));
            selected = index;
            listener.change(next, false);
        }
        else
        {
            select(index);
        }
    }

    @Override
    public void move(int to, boolean held)
    {
        final int low = selected == 0 ? 0 : keys.get(selected - 1).line() + 1;
        final int high = selected + 1 < keys.size() ? keys.get(selected + 1).line() - 1 : MAX_LINE;
        final int at = Math.clamp(to, low, Math.max(low, high));
        if (at != keys.get(selected).line())
        {
            keys.set(selected, new ColorKey(at, keys.get(selected).color()));
            listener.change(keys, held);
        }
        else if (!held)
        {
            listener.refresh();
        }
    }

    @Override
    public void drop()
    {
        listener.change(keys, false);
    }

    @Override
    public void remove()
    {
        if (keys.size() > 1)
        {
            keys.remove(selected);
            listener.change(keys, false);
        }
    }

    /**
     * Change the colour of the key selected.
     * 
     * @param color The colour.
     * @param held {@code true} while a slider is dragged.
     */
    private void color(int color, boolean held)
    {
        keys.set(selected, new ColorKey(keys.get(selected).line(), color));
        listener.change(keys, held);
    }

    /**
     * Takes the keys.
     */
    interface Listener
    {
        /**
         * Take the keys changed.
         * 
         * @param keys The keys, by line.
         * @param held {@code true} while the mouse drags.
         */
        void change(List<ColorKey> keys, boolean held);

        /**
         * Show the keys again.
         */
        void refresh();
    }
}
