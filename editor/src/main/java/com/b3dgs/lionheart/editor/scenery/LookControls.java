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

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.Timer;

import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Where the view of a theme looks: the stage, and the place of the camera in it. Nothing of it is in the file.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class LookControls
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Space between the parts. */
    private static final int GAP = 6;
    /** The steps of a slider. */
    private static final int STEPS = 1000;
    /** Milliseconds between two readings of the place. */
    private static final int DELAY = 100;
    /** The label of the stages. */
    private static final String SHOWN = "Shown in";
    /** What the button of the way does. */
    private static final String ALONG = "Go along the map";
    /** End of the key of a stage file. */
    private static final String STAGE = "/stage.json";

    /** The place. */
    private final ThemeLook look;
    /** The slider along the map. */
    private final JSlider across = new JSlider(0, STEPS);
    /** The slider of the height. */
    private final JSlider height = new JSlider(0, STEPS);
    /** The panel. */
    private final JPanel component = new JPanel(new GridLayout(0, 1, GAP, 2));
    /** {@code true} while the place is shown, not changed by the user. */
    private boolean showing;

    /**
     * Create the controls.
     * 
     * @param themes The stages the theme can be shown in.
     * @param theme The key of the theme file.
     */
    LookControls(ThemeStages themes, ResourceKey theme)
    {
        super();
        look = ThemeLook.of(theme);
        look.setUsual(themes.getUsual());
        final List<String> stages = new ArrayList<>();
        stages.add("The stage of this theme");
        themes.getStages().forEach(key -> stages.add(key.path()));
        final JComboBox<String> stage = new JComboBox<>(stages.stream()
                                                              .map(LookControls::getName)
                                                              .toArray(String[]::new));
        stage.setName("stage");
        stage.setToolTipText("The stages made of the tiles of this theme");
        stage.setSelectedIndex(look.getStage() == null ? 0 : Math.max(0, stages.indexOf(look.getStage().path())));
        stage.addActionListener(event -> look.setStage(stage.getSelectedIndex() == 0
                                                       ? null
                                                       : new ResourceKey(stages.get(stage.getSelectedIndex()))));
        final JToggleButton moving = new JToggleButton(EditorIcon.PLAY);
        moving.setName("moving");
        moving.setToolTipText(ALONG);
        moving.getAccessibleContext().setAccessibleName(ALONG);
        moving.addActionListener(event -> look.setMoving(moving.isSelected()));
        final JPanel first = new JPanel(new BorderLayout(GAP, GAP));
        final JLabel label = new JLabel(SHOWN);
        label.setLabelFor(stage);
        first.add(label, BorderLayout.LINE_START);
        first.add(stage, BorderLayout.CENTER);
        first.add(moving, BorderLayout.LINE_END);
        component.add(first);
        add("Along", across);
        add("Height", height);
        final Timer timer = new Timer(DELAY, event -> show());
        component.addHierarchyListener(event ->
        {
            if (component.isShowing())
            {
                timer.start();
            }
            else
            {
                timer.stop();
            }
        });
    }

    /**
     * Get the name of a stage.
     * 
     * @param key The key of its file, or a text.
     * @return Its name: its world and its folder.
     */
    private static String getName(String key)
    {
        return key.replace("worlds/", "").replace("/levels/", " / ").replace(STAGE, "");
    }

    /**
     * Add a slider.
     * 
     * @param name Its name.
     * @param slider The slider.
     */
    private void add(String name, JSlider slider)
    {
        final JPanel row = new JPanel(new BorderLayout(GAP, 0));
        final JLabel label = new JLabel(name);
        label.setLabelFor(slider);
        label.setPreferredSize(new JLabel(SHOWN).getPreferredSize());
        slider.setName(name);
        slider.getAccessibleContext().setAccessibleName(name + " of the camera");
        slider.addChangeListener(event ->
        {
            if (!showing)
            {
                look.setPlace(across.getValue() / (double) STEPS, height.getValue() / (double) STEPS);
            }
        });
        row.add(label, BorderLayout.LINE_START);
        row.add(slider, BorderLayout.CENTER);
        component.add(row);
    }

    /**
     * Get the component of the controls.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return component;
    }

    /**
     * Show the place of the camera.
     */
    private void show()
    {
        if (!across.getValueIsAdjusting() && !height.getValueIsAdjusting() && look.getAcross() >= 0.0)
        {
            showing = true;
            across.setValue((int) Math.round(look.getAcross() * STEPS));
            height.setValue((int) Math.round(look.getHeight() * STEPS));
            showing = false;
        }
    }
}
