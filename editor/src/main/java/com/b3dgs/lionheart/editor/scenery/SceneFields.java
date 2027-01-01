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

import com.b3dgs.lionengine.editor.swing.Form;

/**
 * The fields of each item of a scene, in the form of the page.
 */
final class SceneFields
{
    /** The form. */
    private final Form form;
    /** The fields of a layer. */
    private final LayerFields layer;
    /** The fields of the ground. */
    private final GroundFields ground;
    /** The fields of the ambience. */
    private final AmbienceFields ambience;
    /** The fields of the others. */
    private final WaterFields water;

    /**
     * Create the fields.
     * 
     * @param draft The theme.
     * @param pictures The pictures.
     * @param change Changes the theme.
     * @param form The form, added to.
     */
    SceneFields(ThemeDraft draft, ThemePictures pictures, ThemePage.Change change, Form form)
    {
        super();
        this.form = form;
        layer = new LayerFields(draft, pictures, change, form);
        ground = new GroundFields(draft, pictures, change, form);
        ambience = new AmbienceFields(draft, change, form);
        water = new WaterFields(draft, pictures, change, form);
    }

    /**
     * Add the fields of an item.
     * 
     * @param item The item.
     */
    void add(SceneItem item)
    {
        form.addSection(item.name());
        switch (item.kind())
        {
            case LAYER -> layer.add(item.path());
            case GROUND -> ground.add(item.path());
            case LIGHT -> water.addLight(item.path());
            case WATER -> water.addWater(item.path());
            case AMBIENCE -> ambience.add(item.path());
            default -> water.addHorizon(item.path());
        }
    }
}
