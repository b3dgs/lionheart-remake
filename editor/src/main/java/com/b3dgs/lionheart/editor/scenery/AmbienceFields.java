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

import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.JToggleButton;

import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;
import com.b3dgs.lionengine.editor.swing.color.ColorKey;
import com.b3dgs.lionengine.editor.swing.color.ColorSquare;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The fields of what is in the air.
 */
final class AmbienceFields
{
    /** The step of a value. */
    private static final double STEP = 0.1;
    /** The step of a density. */
    private static final double STEP_DENSITY = 0.001;
    /** The side of a tone. */
    private static final int SIDE = 10;
    /** The tones of a row. */
    private static final int ROW = 8;

    /** The theme. */
    private final ThemeDraft draft;
    /** Changes the theme. */
    private final ThemePage.Change change;
    /** The form. */
    private final Form form;
    /** Adds the fields. */
    private final ThemeFields fields;

    /**
     * Create the fields.
     * 
     * @param draft The theme.
     * @param change Changes the theme.
     * @param form The form, added to.
     */
    AmbienceFields(ThemeDraft draft, ThemePage.Change change, Form form)
    {
        super();
        this.draft = draft;
        this.change = change;
        this.form = form;
        fields = new ThemeFields(draft, change, form);
    }

    /**
     * Add the fields of the ambience.
     * 
     * @param path Its path.
     */
    void add(String path)
    {
        final List<ThemeAmbience.Kind> kinds = List.of(ThemeAmbience.Kind.values());
        final List<String> names = kinds.stream().map(ThemeAmbience.Kind::getName).toList();
        form.addChoice("Kind",
                       "What is in the air",
                       names,
                       () -> names.indexOf(draft.getText(ThemePath.of(path, ThemePath.KIND), "")),
                       index -> change.set(ThemePath.of(path, ThemePath.KIND), names.get(index)));
        fields.addReal("Density",
                path + "/density",
                new FormNumber(ThemeAmbience.MIN_DENSITY,
                               ThemeAmbience.MAX_DENSITY,
                               STEP_DENSITY,
                               "",
                               "By tile: about 0.005 for leaves, 0.01 for lights, 0.5 for rain, 1.5 for dust"));
        fields.addReal("Wind",
                path + "/wind",
                new FormNumber(-ThemeAmbience.MAX_WIND, ThemeAmbience.MAX_WIND, STEP, "m/s", "To the right over 0"));
        fields.addReal("Gusts", path + "/gusts", new FormNumber(0.0, 1.0, STEP, "", "0 for steady, 1 with calms"));
        form.addRow("Tones", "", createTones(path + "/registers"), "");
    }

    /**
     * Create the tones of the ambience: colours of the palette, from the darkest. The last one cannot be taken away,
     * nor one more than the game takes be added.
     * 
     * @param path The path of their list.
     * @return The boxes.
     */
    private JPanel createTones(String path)
    {
        final JPanel row = new JPanel(new GridLayout(0, ROW, 2, 2));
        for (int i = 1; i < ThemeColor.COLORS / 2; i++)
        {
            final Integer register = Integer.valueOf(i);
            final JToggleButton button = new JToggleButton();
            button.setMargin(new Insets(2, 2, 2, 2));
            button.setName("tone" + i);
            button.setToolTipText("Colour " + i);
            button.getAccessibleContext().setAccessibleName("Tone of the colour " + i);
            button.addActionListener(event -> setTone(path, register, button.isSelected()));
            form.onRefresh(() ->
            {
                button.setIcon(new ColorSquare(SIDE, draft.getColor(ThemePage.PALETTE + '/' + register), false));
                final List<Object> tones = draft.getList(path);
                final boolean used = tones.contains(register);
                button.setSelected(used);
                button.setEnabled(used ? tones.size() > 1 : tones.size() < ThemeAmbience.MAX_REGISTERS);
            });
            row.add(button);
        }
        return row;
    }

    /**
     * Add or remove a tone of the ambience.
     * 
     * @param path The path of the tones.
     * @param register The register of the colour.
     * @param used {@code true} to use it.
     */
    private void setTone(String path, Integer register, boolean used)
    {
        final List<Object> tones = draft.getList(path);
        tones.remove(register);
        if (used)
        {
            tones.add(register);
        }
        tones.sort((one, two) -> Integer.compare(getLight((Integer) one), getLight((Integer) two)));
        change.set(path, tones);
    }

    /**
     * Get how light a colour of the palette is.
     * 
     * @param register Its register.
     * @return Its lightest component.
     */
    private int getLight(Integer register)
    {
        final int color = draft.getColor(ThemePage.PALETTE + '/' + register);
        return ColorKey.distance(color, 0);
    }
}
