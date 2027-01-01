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
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.JPanel;

import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;
import com.b3dgs.lionengine.editor.swing.color.ColorButton;
import com.b3dgs.lionengine.editor.swing.color.ColorDigits;
import com.b3dgs.lionheart.theme.ThemePlace;

/**
 * The fields several items of a scene have: numbers, colours, pictures, a place and a scroll.
 */
final class ThemeFields
{
    /** The unit of the places. */
    static final String PIXELS = "px";
    /** The unit of a part. */
    static final String PERCENT = "%";
    /** The percents of a whole. */
    static final double WHOLE = 100.0;
    /** The most pixels of a place. */
    static final int MOST = 1024;
    /** The label of a shift. */
    static final String SHIFTED = "Shifted by";
    /** The label of colours. */
    static final String COLORS = "Colours";
    /** The anchors of a layer. */
    private static final List<String> ANCHORS = List.of(ThemePlace.TOP,
                                                        ThemePlace.HORIZON,
                                                        ThemePlace.RIDE_U,
                                                        ThemePlace.RIDE_H,
                                                        ThemePlace.RIDE_FOREGROUND);
    /** The names of the anchors. */
    private static final List<String> ANCHOR_NAMES = List.of("Top of the picture",
                                                             "Horizon",
                                                             "Horizon of the ride",
                                                             "Bottom of the map",
                                                             "Foreground of the ride");
    /** The most percents of the camera a layer follows. */
    private static final int MOST_CAMERA = 400;
    /** The widest picture. */
    private static final int MOST_WRAP = 4096;

    /** The theme. */
    private final ThemeDraft draft;
    /** Changes the theme. */
    private final ThemePage.Change change;
    /** The form. */
    private final Form form;

    /**
     * Create the fields.
     * 
     * @param draft The theme.
     * @param change Changes the theme.
     * @param form The form, added to.
     */
    ThemeFields(ThemeDraft draft, ThemePage.Change change, Form form)
    {
        super();
        this.draft = draft;
        this.change = change;
        this.form = form;
    }

    /**
     * Add a whole number.
     * 
     * @param label The label.
     * @param path The path of the value.
     * @param number What the number is.
     * @param value The value of a file without it.
     */
    void addWhole(String label, String path, FormNumber number, int value)
    {
        form.addNumber(label,
                       number,
                       () -> draft.getNumber(path, value),
                       written -> change.set(path, Integer.valueOf((int) Math.round(written))));
    }

    /**
     * Add a real number.
     * 
     * @param label The label.
     * @param path The path of the value.
     * @param number What the number is.
     */
    void addReal(String label, String path, FormNumber number)
    {
        form.addNumber(label,
                       number,
                       () -> draft.getNumber(path, 0.0),
                       written -> change.set(path, ThemeDraft.copyNumber(written)));
    }

    /**
     * Add a picture to choose.
     * 
     * @param path The path of its name.
     * @param names The names.
     * @param taken Takes the index of the one chosen.
     */
    void addPicture(String path, List<String> names, IntConsumer taken)
    {
        form.addChoice("Picture",
                       "A picture of the folder of the theme: put a new one there, with its author in provenance.json",
                       names,
                       () -> names.indexOf(draft.getText(path, "")),
                       taken);
    }

    /**
     * Add a picture to choose, its name alone changed.
     * 
     * @param path The path of its name.
     * @param names The names.
     */
    void addPicture(String path, List<String> names)
    {
        addPicture(path, names, index -> change.set(path, names.get(index)));
    }

    /**
     * Add colours.
     * 
     * @param label The label.
     * @param path The path of their list.
     */
    void addColors(String label, String path)
    {
        final JPanel row = new JPanel(new GridLayout(0, 3, 2, 2));
        for (int i = 0; i < draft.getSize(path); i++)
        {
            final String one = path + '/' + i;
            row.add(createColor(label + ' ' + (i + 1), one).getComponent());
        }
        form.addRow(label, "From the lightest", row, "");
    }

    /**
     * Create the button of a colour.
     * 
     * @param name What it is.
     * @param path Its path.
     * @return The button, shown again with the form.
     */
    ColorButton createColor(String name, String path)
    {
        final ColorButton button = new ColorButton(name,
                                                   () -> draft.getColor(path),
                                                   true,
                                                   (color, held) -> change.set(path, ColorDigits.format(color), held));
        form.onRefresh(button::refresh);
        return button;
    }

    /**
     * Add a colour.
     * 
     * @param label The label.
     * @param path Its path.
     */
    void addColor(String label, String path)
    {
        form.addRow(label, "", createColor(label, path).getComponent(), "");
    }

    /**
     * Add the place of a layer.
     * 
     * @param path The path of the layer.
     */
    void addPlace(String path)
    {
        final String anchor = ThemePath.of(path, ThemePath.PLACE, ThemePath.ANCHOR);
        form.addChoice("Hangs from",
                       "The line the layer is placed from",
                       ANCHOR_NAMES,
                       () -> ANCHORS.indexOf(draft.getText(anchor, ThemePlace.TOP)),
                       index -> change.set(anchor, ANCHORS.get(index)));
        addWhole("Down by",
                 ThemePath.of(path, ThemePath.PLACE, ThemePath.OFFSET),
                 FormNumber.whole(-MOST, MOST, PIXELS, "Below 0 for up"),
                 0);
        addWhole("Height",
                 ThemePath.of(path, ThemePath.PLACE, ThemePath.LINES),
                 FormNumber.whole(0, MOST, PIXELS, "0 for down to the bottom of the view"),
                 0);
    }

    /**
     * Add the scroll of a layer.
     * 
     * @param path The path of the scroll.
     */
    void addScroll(String path)
    {
        form.addNumber("Moves with the camera",
                       FormNumber.whole(0, MOST_CAMERA, PERCENT, "0 for a layer that stays, 100 to go as the tiles do"),
                       () -> getSpeed(path) * WHOLE,
                       value -> change.set(ThemePath.of(path, ThemePath.TERMS),
                                           SceneParts.createTerms((int) Math.round(value))));
        addWhole("Comes again after",
                 ThemePath.of(path, ThemePath.WRAP),
                 FormNumber.whole(0, MOST_WRAP, PIXELS, "The width of the picture, 0 for never"),
                 0);
        addWhole(SHIFTED, path + "/origin", FormNumber.whole(-MOST, MOST, PIXELS, "From the left"), 0);
    }

    /**
     * Get the part of the camera a scroll follows.
     * 
     * @param path The path of the scroll.
     * @return The part, 1 as the tiles do.
     */
    double getSpeed(String path)
    {
        double speed = 0.0;
        for (int i = 0; i < draft.getSize(ThemePath.of(path, ThemePath.TERMS)); i++)
        {
            final String term = ThemePath.of(path, ThemePath.TERMS, Integer.valueOf(i));
            speed += draft.getNumber(term + "/num", 0.0) / draft.getNumber(term + "/den", 1.0);
        }
        return speed;
    }
}
