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

import java.awt.Container;
import java.awt.HeadlessException;
import java.awt.IllegalComponentStateException;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollBar;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

/**
 * A hand that uses a form at random, always the same way for a seed: it presses buttons, picks choices and lines, gives
 * the numbers their limits and types texts that mean nothing. It remembers what it did, to find a failure again.
 */
public final class RandomHand
{
    /** What it types. */
    private static final List<String> TEXTS = List.of("", "abc", "12", "xyz", "-5", "#12345", "fff");
    /** What it does to a number. */
    private static final int NUMBER_WAYS = 4;
    /** The gestures told. */
    private static final int TOLD = 8;

    /** The chance. */
    private final SplittableRandom random;
    /** What it did. */
    private final List<String> done = new ArrayList<>();

    /**
     * Create a hand.
     * 
     * @param seed The seed.
     */
    public RandomHand(long seed)
    {
        super();
        random = new SplittableRandom(seed);
    }

    /**
     * Get a number.
     * 
     * @param size The number of choices.
     * @return The choice, from 0.
     */
    public int pick(int size)
    {
        return random.nextInt(size);
    }

    /**
     * Remember a gesture.
     * 
     * @param gesture The gesture.
     */
    public void tell(String gesture)
    {
        done.add(gesture);
    }

    /**
     * Use a component of a form.
     * 
     * @param form The form.
     * @param without The text of the buttons never pressed, those that write a file.
     */
    public void use(Container form, List<String> without)
    {
        final List<JComponent> usable = ToolBench.findAll(form, JComponent.class)
                                                 .stream()
                                                 .filter(one -> isUsable(one, without))
                                                 .toList();
        if (!usable.isEmpty())
        {
            final JComponent one = usable.get(random.nextInt(usable.size()));
            tell(one.getClass().getSimpleName() + ' ' + one.getName());
            try
            {
                use(one);
            }
            catch (final IllegalComponentStateException | HeadlessException exception)
            {
                tell("a menu or a dialog, which needs a window: " + exception.getMessage());
            }
        }
    }

    /**
     * Tell whether a component is one the hand uses, not a part of another one.
     * 
     * @param one The component.
     * @param without The text of the buttons never pressed.
     * @return {@code true} if it is.
     */
    private static boolean isUsable(JComponent one, List<String> without)
    {
        final boolean known = one instanceof JComboBox
                              || one instanceof JSpinner
                              || one instanceof JSlider
                              || one instanceof JList
                              || one instanceof JTextField
                              || one instanceof final AbstractButton button && !without.contains(button.getText());
        final boolean part = List.of(JSpinner.class, JComboBox.class, JScrollBar.class)
                                 .stream()
                                 .anyMatch(type -> SwingUtilities.getAncestorOfClass(type, one) != null);
        return known && !part && one.isEnabled() && one.isVisible();
    }

    /**
     * Use a component.
     * 
     * @param one The component.
     */
    private void use(JComponent one)
    {
        switch (one)
        {
            case final AbstractButton button -> button.doClick(0);
            case final JComboBox<?> box when box.getItemCount() > 0 -> box.setSelectedIndex(pick(box.getItemCount()));
            case final JSpinner spinner -> turn(spinner);
            case final JSlider slider ->
                slider.setValue(slider.getMinimum() + pick(slider.getMaximum() - slider.getMinimum() + 1));
            case final JList<?> list when list.getModel().getSize() > 0 ->
                list.setSelectedIndex(pick(list.getModel().getSize()));
            case final JTextField field ->
            {
                field.setText(TEXTS.get(pick(TEXTS.size())));
                field.postActionEvent();
            }
            default -> tell("nothing in it");
        }
    }

    /**
     * Turn a number.
     * 
     * @param spinner The number.
     */
    private void turn(JSpinner spinner)
    {
        if (spinner.getModel() instanceof final SpinnerNumberModel model)
        {
            final Object value = switch (pick(NUMBER_WAYS))
            {
                case 0 -> model.getMinimum();
                case 1 -> model.getMaximum();
                case 2 -> model.getNextValue();
                default -> model.getPreviousValue();
            };
            if (value != null)
            {
                tell("to " + value);
                spinner.setValue(value);
            }
        }
    }

    @Override
    public String toString()
    {
        return "last gestures: " + done.subList(Math.max(0, done.size() - TOLD), done.size());
    }
}
