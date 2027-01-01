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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import com.b3dgs.lionengine.edit.OperationGroup;
import com.b3dgs.lionengine.editor.Problem;
import com.b3dgs.lionengine.editor.ProjectPaths;
import com.b3dgs.lionengine.editor.Workspace;
import com.b3dgs.lionengine.editor.swing.GameToolContext;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.editor.LevelStage;

/**
 * The objects placed in a level, as edited: the records of the placement file of its stage, read again at each change,
 * and the changes of this file through the tab of the level. The file is written, empty, at the first object of a
 * stage without one. A file with an override is the override.
 */
final class StagePlacement
{
    /** The tab. */
    private final GameToolContext context;
    /** The types. */
    private final ObjectKinds kinds;
    /** The pictures. */
    private final SheetPictures pictures;
    /** The stage, {@code null} without one. */
    private LevelStage stage;
    /** The objects of the stage. */
    private StageObjects objects = new StageObjects(java.util.Map.of());
    /** The records. */
    private List<Placed> records = List.of();

    /**
     * Create the placement of a level.
     * 
     * @param context The tab.
     * @param kinds The types.
     */
    StagePlacement(GameToolContext context, ObjectKinds kinds)
    {
        super();
        this.context = context;
        this.kinds = kinds;
        pictures = new SheetPictures(getResources());
    }

    /**
     * Read the stage and its records again.
     * 
     * @throws com.b3dgs.lionengine.DefinitionException If a file is not valid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    void read()
    {
        final Resources resources = getResources();
        stage = LevelStage.find(resources, context.getWorkspace().getKey(context.getFile()));
        if (stage == null)
        {
            objects = new StageObjects(java.util.Map.of());
            records = List.of();
        }
        else
        {
            objects = StageObjects.load(resources, stage.file(), kinds, pictures);
            final ResourceKey key = getKey();
            if (resources.exists(key))
            {
                context.open(getFile(key));
                records = PlacementFile.load(getResources(), stage.placement()).records();
            }
            else
            {
                records = List.of();
            }
        }
    }

    /**
     * Get the resources of the level, as edited.
     * 
     * @return The resources.
     */
    private Resources getResources()
    {
        return context.getWorkspace().getEditedResources(context.getFile());
    }

    /**
     * Get the placement file, or its override.
     * 
     * @return The key.
     */
    private ResourceKey getKey()
    {
        return DataFiles.resolve(getResources(), stage.placement());
    }

    /**
     * Get the file of a resource.
     * 
     * @param key The key.
     * @return The file.
     */
    private File getFile(ResourceKey key)
    {
        final Workspace workspace = context.getWorkspace();
        return new File(ProjectPaths.getResourceFolder(context.getFile(), workspace.getKey(context.getFile())),
                        key.path());
    }

    /**
     * Change the placement.
     * 
     * @param group The change.
     * @return {@code true} if it was accepted.
     */
    boolean apply(OperationGroup group)
    {
        return context.apply(getFile(getKey()), group);
    }

    /**
     * Write an empty placement file when the stage has none.
     * 
     * @return {@code true} if the stage has a placement file.
     */
    boolean create()
    {
        boolean created = stage != null && context.getLevel() != null;
        if (created && !getResources().exists(getKey()))
        {
            final Level level = context.getLevel();
            try
            {
                Files.write(getFile(stage.placement()).toPath(),
                            PlacementEdits.createFile(level.width(), level.height()));
                context.getWorkspace().refresh();
                context.open(getFile(stage.placement()));
            }
            catch (final IOException exception)
            {
                created = false;
                context.tell("Placement not written: " + Problem.describe(exception));
            }
        }
        return created;
    }

    /**
     * Get the stage.
     * 
     * @return The stage, {@code null} for a level no stage plays.
     */
    LevelStage getStage()
    {
        return stage;
    }

    /**
     * Get the objects of the stage.
     * 
     * @return The objects.
     */
    StageObjects getObjects()
    {
        return objects;
    }

    /**
     * Get the records.
     * 
     * @return The records, in the order of the file.
     */
    List<Placed> getRecords()
    {
        return records;
    }

    /**
     * Get a record.
     * 
     * @param number Its number.
     * @return The record, {@code null} for none.
     */
    Placed find(int number)
    {
        for (final Placed placed : records)
        {
            if (placed.getRecord() == number)
            {
                return placed;
            }
        }
        return null;
    }

    /**
     * Get the changes of the records.
     * 
     * @return What creates them.
     */
    PlacementEdits getEdits()
    {
        return new PlacementEdits(records);
    }

    /**
     * Get the object of a record.
     * 
     * @param placed The record.
     * @return The object, {@code null} if the stage has none.
     */
    StageObject getObject(Placed placed)
    {
        return placed.getType() == Placed.NO_TYPE ? null : objects.get(placed.getEnemy());
    }

    /**
     * Get the type of a record.
     * 
     * @param placed The record.
     * @return The type.
     */
    ObjectKind getKind(Placed placed)
    {
        return kinds.get(placed.getType());
    }

    /**
     * Get the name of a record.
     * 
     * @param placed The record.
     * @return The name of its object and its number.
     */
    String getName(Placed placed)
    {
        final StageObject object = getObject(placed);
        return (object == null ? getKind(placed).text().name() : object.name()) + " #" + placed.getRecord();
    }

    /**
     * Find the record at a place: the smallest area there.
     * 
     * @param x The horizontal place, tiles.
     * @param y The vertical place, tiles.
     * @param tolerance The distance allowed around an area, tiles.
     * @return The record, {@code null} for none.
     */
    Placed find(double x, double y, double tolerance)
    {
        Placed found = null;
        double least = Double.MAX_VALUE;
        for (final Placed placed : records)
        {
            final boolean inside = placed.hasObject()
                                   && isIn(x, placed.getX() - tolerance, placed.getWidth() + 2.0 * tolerance)
                                   && isIn(y, placed.getY() - tolerance, placed.getHeight() + 2.0 * tolerance);
            final double size = placed.getWidth() * placed.getHeight();
            if (inside && size < least)
            {
                least = size;
                found = placed;
            }
        }
        return found;
    }

    /**
     * Tell whether a place is in a range.
     * 
     * @param value The place.
     * @param from The start of the range.
     * @param length Its length.
     * @return {@code true} if it is.
     */
    private static boolean isIn(double value, double from, double length)
    {
        return value >= from && value <= from + length;
    }
}
