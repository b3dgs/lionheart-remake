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

import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;
import com.b3dgs.lionheart.theme.ThemeSpeeds;

/**
 * The fields of the ground in perspective.
 */
final class GroundFields
{
    /** The step of the bend. */
    private static final double STEP = 0.1;

    /** The theme. */
    private final ThemeDraft draft;
    /** The pictures. */
    private final ThemePictures pictures;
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
     * @param pictures The pictures.
     * @param change Changes the theme.
     * @param form The form, added to.
     */
    GroundFields(ThemeDraft draft, ThemePictures pictures, ThemePage.Change change, Form form)
    {
        super();
        this.draft = draft;
        this.pictures = pictures;
        this.change = change;
        this.form = form;
        fields = new ThemeFields(draft, change, form);
    }

    /**
     * Add the fields of the ground in perspective.
     * 
     * @param path Its path.
     */
    void add(String path)
    {
        fields.addPicture(path + '/' + SceneItem.IMAGE, pictures.getNames());
        fields.addWhole("Under the horizon by",
                        ThemePath.of(path, ThemePath.PLACE, ThemePath.OFFSET),
                        FormNumber.whole(-ThemeFields.MOST, ThemeFields.MOST, ThemeFields.PIXELS, ""),
                        0);
        addSpeed(path, "Far lines move by", ThemePath.FAR, 0);
        addSpeed(path, "Near lines move by", ThemePath.NEAR, draft.getSize(ThemePath.of(path, ThemePath.PERIODS)) - 1);
        form.addNumber("Bend",
                       new FormNumber(ThemeSpeeds.MIN_STRETCH,
                                      ThemeSpeeds.MAX_STRETCH,
                                      STEP,
                                      "",
                                      "1 for a flat ground, more for a ground that bends up to the horizon"),
                       () -> draft.getNumber(ThemePath.of(path, ThemePath.SPEEDS, ThemePath.STRETCH), 1.0),
                       value -> setSpeed(path, ThemePath.STRETCH, value));
        if (draft.getSize(ThemePath.of(path, ThemePath.COLORS)) > 0)
        {
            fields.addColors(ThemeFields.COLORS, ThemePath.of(path, ThemePath.COLORS));
        }
    }

    /**
     * Add a speed of the ground.
     * 
     * @param path The path of the ground.
     * @param label The label.
     * @param name The name of the speed.
     * @param line The line that has it in a ground of listed periods.
     */
    private void addSpeed(String path, String label, String name, int line)
    {
        form.addNumber(label,
                       FormNumber.whole(1,
                                        (int) (ThemeSpeeds.MAX_SPEED * ThemeFields.WHOLE),
                                        ThemeFields.PERCENT,
                                        "100 to go as the tiles do"),
                       () -> Math.round(getSpeeds(path, name, line) * ThemeFields.WHOLE),
                       value -> setSpeed(path, name, value / ThemeFields.WHOLE));
    }

    /**
     * Get a speed of the ground.
     * 
     * @param path The path of the ground.
     * @param name The name of the speed.
     * @param line The line that has it in a ground of listed periods.
     * @return The speed, 1 as the tiles do.
     */
    private double getSpeeds(String path, String name, int line)
    {
        final double listed = draft.getNumber(ThemePath.of(path, ThemePath.PERIODS, Integer.valueOf(Math.max(0, line))),
                                              0.0)
                              * fields.getSpeed(ThemePath.of(path, ThemePath.SCROLL))
                              / draft.getNumber(ThemePath.of(path, ThemePath.DIVISOR), 1.0);
        return draft.getNumber(ThemePath.of(path, ThemePath.SPEEDS, name), listed);
    }

    /**
     * Change a speed of the ground: a ground of listed periods takes the three numbers in their place.
     * 
     * @param path The path of the ground.
     * @param name The name of the speed.
     * @param value The speed.
     */
    private void setSpeed(String path, String name, double value)
    {
        final Map<String, Object> ground = draft.getObject(path);
        final Map<String, Object> speeds = draft.getObject(ThemePath.of(path, ThemePath.SPEEDS));
        if (speeds.isEmpty())
        {
            final int last = draft.getSize(ThemePath.of(path, ThemePath.PERIODS)) - 1;
            speeds.put(ThemePath.FAR, Double.valueOf(getSpeeds(path, ThemePath.FAR, 0)));
            speeds.put(ThemePath.NEAR, Double.valueOf(getSpeeds(path, ThemePath.NEAR, last)));
            speeds.put(ThemePath.STRETCH, Integer.valueOf(1));
            ground.remove(ThemePath.PERIODS);
        }
        speeds.put(name, ThemeDraft.copyNumber(value));
        ground.put(ThemePath.SPEEDS, speeds);
        change.set(path, ground);
    }
}
