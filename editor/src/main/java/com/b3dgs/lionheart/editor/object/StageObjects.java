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
package com.b3dgs.lionheart.editor.object;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSheet;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The objects a stage can place, by their index in the stage.
 */
final class StageObjects
{
    /**
     * Read the objects of a stage.
     * 
     * @param resources The resources.
     * @param stage The stage file.
     * @param kinds The types.
     * @param pictures The pictures.
     * @return The objects; an entry whose type file is missing is left out.
     * @throws com.b3dgs.lionengine.DefinitionException If a type file is not valid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a type file cannot be read.
     */
    static StageObjects load(Resources resources, StageFile stage, ObjectKinds kinds, SheetPictures pictures)
    {
        final Map<Integer, ActorTypeFile> files = new TreeMap<>();
        final Map<Integer, Integer> counts = new HashMap<>();
        stage.actors().forEach((enemy, key) ->
        {
            if (resources.exists(key))
            {
                final ActorTypeFile file = ActorTypeFile.load(resources, key);
                files.put(enemy, file);
                counts.merge(Integer.valueOf(file.type()), Integer.valueOf(1), Integer::sum);
            }
        });
        final Map<Integer, Integer> numbers = new HashMap<>();
        final Map<Integer, StageObject> objects = new TreeMap<>();
        files.forEach((enemy, file) ->
        {
            final Integer type = Integer.valueOf(file.type());
            final ObjectKind kind = kinds.get(file.type());
            final int number = numbers.merge(type, Integer.valueOf(1), Integer::sum).intValue();
            final boolean several = counts.get(type).intValue() > 1;
            final String name = several ? kind.text().name() + ' ' + number : kind.text().name();
            final ResourceKey key = stage.actors().get(enemy);
            final ActorSheet sheet = resources.exists(file.sheet()) ? ActorSheet.load(resources, file.sheet()) : null;
            objects.put(enemy,
                        new StageObject(enemy.intValue(),
                                        kind,
                                        name,
                                        pictures.getFrame(key),
                                        pictures.getOfType(key),
                                        sheet == null ? 1.0 : sheet.cellWidth(),
                                        sheet == null ? 1.0 : sheet.cellHeight()));
        });
        return new StageObjects(objects);
    }

    /** The objects, by index. */
    private final Map<Integer, StageObject> objects;

    /**
     * Create the objects.
     * 
     * @param objects The objects, by index.
     */
    StageObjects(Map<Integer, StageObject> objects)
    {
        super();
        this.objects = objects;
    }

    /**
     * Get an object.
     * 
     * @param enemy Its index in the stage.
     * @return The object, {@code null} if the stage has none of this index.
     */
    StageObject get(int enemy)
    {
        return objects.get(Integer.valueOf(enemy));
    }

    /**
     * Get the objects.
     * 
     * @return The objects, by index.
     */
    List<StageObject> getAll()
    {
        return new ArrayList<>(objects.values());
    }
}
