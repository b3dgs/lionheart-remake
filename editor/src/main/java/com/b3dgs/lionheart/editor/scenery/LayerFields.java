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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;
import com.b3dgs.lionengine.editor.swing.color.ColorDigits;
import com.b3dgs.lionheart.core.Scale;

/**
 * The fields of a layer.
 */
final class LayerFields
{
    /** The parts of a pixel in the speed of a band. */
    private static final double FRACTION = 65536.0;
    /** The fastest wind, pixels in a second. */
    private static final double MOST_WIND = 500.0;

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
    LayerFields(ThemeDraft draft, ThemePictures pictures, ThemePage.Change change, Form form)
    {
        super();
        this.draft = draft;
        this.pictures = pictures;
        this.change = change;
        this.form = form;
        fields = new ThemeFields(draft, change, form);
    }

    /**
     * Add the fields of a layer.
     * 
     * @param path Its path.
     */
    void add(String path)
    {
        if (draft.get(path + '/' + SceneItem.IMAGE) == null)
        {
            fields.addColor("Colour", path + '/' + CopperSteps.COLOR);
        }
        else
        {
            final List<String> names = pictures.getNames();
            fields.addPicture(path + '/' + SceneItem.IMAGE, names, index -> setPicture(path, names.get(index)));
        }
        fields.addPlace(path);
        if (draft.get(ThemePath.of(path, ThemePath.SCROLL)) != null)
        {
            fields.addScroll(ThemePath.of(path, ThemePath.SCROLL));
        }
        addBands(ThemePath.of(path, ThemePath.BANDS));
        if (draft.getSize(ThemePath.of(path, ThemePath.COLORS)) > 0)
        {
            fields.addColors(ThemeFields.COLORS, ThemePath.of(path, ThemePath.COLORS));
            form.addNote("In the original themes the lists of the page Colours change them again under their line.");
        }
    }

    /**
     * Change the picture of a layer: its colours are those of the new picture.
     * 
     * @param path The path of the layer.
     * @param name The name of the picture.
     */
    private void setPicture(String path, String name)
    {
        final Map<String, Object> layer = draft.getObject(path);
        layer.put(SceneItem.IMAGE, name);
        if (layer.containsKey(ThemePath.COLORS))
        {
            final List<Object> colors = new ArrayList<>();
            final int most = (1 << (int) draft.getNumber(path + "/planes", 1.0)) - 1;
            pictures.getColors(name, most).forEach(color -> colors.add(ColorDigits.format(color.intValue())));
            layer.remove("keys");
            if (colors.isEmpty())
            {
                layer.remove(ThemePath.COLORS);
                layer.remove("written");
            }
            else
            {
                layer.put(ThemePath.COLORS, colors);
            }
        }
        change.set(path, layer);
    }

    /**
     * Add the bands of the clouds.
     * 
     * @param path The path of the bands.
     */
    private void addBands(String path)
    {
        final int count = draft.getSize(path);
        for (int i = 0; i < count; i++)
        {
            final String band = path + '/' + i;
            final String speed = ThemePath.of(band, ThemePath.SPEED);
            final String name = "Band " + (i + 1);
            form.addNumber(name + ", speed",
                           new FormNumber(0.0, MOST_WIND, 1.0, "px/s", "How fast the wind takes this band of clouds"),
                           () -> Math.round(draft.getNumber(speed, 0.0) / FRACTION * Scale.RATE),
                           value -> change.set(speed,
                                               Integer.valueOf((int) Math.round(value / Scale.RATE * FRACTION))));
            fields.addWhole(name + ", height",
                            ThemePath.of(band, ThemePath.LINES),
                            FormNumber.whole(1, ThemeFields.MOST, ThemeFields.PIXELS, ""),
                            1);
        }
        if (count > 0)
        {
            form.addButton(EditorIcon.ADD, "Add a band", "A copy of the last one", () -> addBand(path));
            if (count > 1)
            {
                form.addButton(EditorIcon.REMOVE,
                               "Remove the last band",
                               "The first band is the nearest to the horizon",
                               () -> change.set(path + '/' + (count - 1), null));
            }
        }
    }

    /**
     * Add a band of clouds: a copy of the last one.
     * 
     * @param path The path of the bands.
     */
    private void addBand(String path)
    {
        final List<Object> bands = draft.getList(path);
        bands.add(bands.get(bands.size() - 1));
        change.set(path, bands);
    }
}
