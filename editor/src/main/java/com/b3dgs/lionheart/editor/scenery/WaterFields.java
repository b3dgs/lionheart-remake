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

import java.util.List;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;

/**
 * The fields of the moon, of the water and of the horizon.
 */
final class WaterFields
{
    /** The shift of the lowest waves. */
    private static final int WAVES = 6;
    /** The pixels under the surface that lose the hero, in the original. */
    private static final int MARGIN = 64;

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
    WaterFields(ThemeDraft draft, ThemePictures pictures, ThemePage.Change change, Form form)
    {
        super();
        this.draft = draft;
        this.pictures = pictures;
        this.change = change;
        this.form = form;
        fields = new ThemeFields(draft, change, form);
    }

    /**
     * Add the fields of the light.
     * 
     * @param path Its path.
     */
    void addLight(String path)
    {
        fields.addPicture(path + '/' + SceneItem.IMAGE, pictures.getLights());
        fields.addWhole("From the left",
                        path + "/x",
                        FormNumber.whole(-ThemeFields.MOST, ThemeFields.MOST, ThemeFields.PIXELS, ""),
                        0);
        fields.addWhole("From the top",
                        path + '/' + CopperSteps.LINE,
                        FormNumber.whole(-ThemeFields.MOST, ThemeFields.MOST, ThemeFields.PIXELS, ""),
                        0);
        form.addNote("Its colours are those of the sky, taken lower.");
    }

    /**
     * Add the fields of the water.
     * 
     * @param path Its path.
     */
    void addWater(String path)
    {
        form.addNumber("Over the bottom of the map",
                       FormNumber.whole(-ThemeFields.MOST,
                                        ThemeFields.MOST,
                                        ThemeFields.PIXELS,
                                        "The height of the surface at rest"),
                       () -> -draft.getNumber(path + '/' + CopperSteps.LINE, 0.0),
                       value -> change.set(path + '/' + CopperSteps.LINE, Integer.valueOf((int) -Math.round(value))));
        if (draft.get(path + "/tide") == null)
        {
            final List<String> waves = IntStream.rangeClosed(0, WAVES)
                                                    .mapToObj(shift -> (1 << WAVES - shift) + " px")
                                                    .toList();
            form.addChoice("Waves up to",
                           "How high the surface goes up and down",
                           waves,
                           () -> (int) draft.getNumber(ThemePath.of(path, ThemePath.SHIFT), 0.0),
                           index -> change.set(ThemePath.of(path, ThemePath.SHIFT), Integer.valueOf(index)));
        }
        fields.addColor("Colour under it", path + '/' + CopperSteps.COLOR);
        fields.addColors("Surface", path + "/surface");
        fields.addWhole("Waves change every",
                 path + "/steps",
                 FormNumber.whole(1, 100, "steps", "50 steps in a second"),
                 1);
        addFlag("Wobbles what is under it", path + "/wobble", "The lines under the surface move from side to side");
        addFlag("Covers the background", path + "/cover", "The background disappears under the surface, as a lava");
        fields.addWhole("Lost deeper than",
                 path + "/margin",
                 FormNumber.whole(0,
                                  ThemeFields.MOST,
                                  ThemeFields.PIXELS,
                                  "How deep the hero can go before he is lost"),
                 MARGIN);
    }

    /**
     * Add a box to tick.
     * 
     * @param label The label.
     * @param path The path of the value.
     * @param tip The tool tip.
     */
    private void addFlag(String label, String path, String tip)
    {
        form.addCheck(label, tip, () -> Boolean.TRUE.equals(draft.get(path)), value -> change.set(path, value));
    }

    /**
     * Add the fields of the horizon.
     * 
     * @param path Its path.
     */
    void addHorizon(String path)
    {
        form.addNote("The line the layers stand on. It goes up and down with the camera.");
        if (draft.get(ThemePath.of(path, ThemePath.DIVISOR)) != null)
        {
            fields.addWhole("Follows the camera by 1 /",
                     ThemePath.of(path, ThemePath.DIVISOR),
                     FormNumber.whole(1, MARGIN, "", "1 as the tiles do, 4 in the original"),
                     1);
        }
        fields.addWhole(ThemeFields.SHIFTED,
                        ThemePath.of(path, ThemePath.OFFSET),
                        FormNumber.whole(-ThemeFields.MOST, ThemeFields.MOST, ThemeFields.PIXELS, "Over 0 for down"),
                        0);
        fields.addWhole("Lowest line",
                        path + "/max",
                        FormNumber.whole(0, ThemeFields.MOST, ThemeFields.PIXELS, "From the top of the view"),
                        0);
    }
}
