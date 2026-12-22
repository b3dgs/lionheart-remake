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
package com.b3dgs.lionheart.stage;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.edit.EditDocument;
import com.b3dgs.lionengine.edit.EditFormat;
import com.b3dgs.lionengine.edit.Operation;
import com.b3dgs.lionengine.edit.OperationGroup;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * A differences file, {@code worlds/<world>/levels/<stage>/hard.json}, written by the level converter
 * (docs/levels.md, "Hard levels"): what a difficulty changes in the level of its stage and in the placement of it, as
 * two lists of operations of a JSON Patch (RFC 6902), {@code add}, {@code remove} and {@code replace} only, applied by
 * the edit documents of the engine.
 * 
 * <pre>
 * {"format": "lionheart.differences", "version": 1,
 *  "level": [{"op": "replace", "path": "/layers/0/rows/11", "value": "204 204 . 12"}],
 *  "placement": [{"op": "remove", "path": "/objects/3"}]}
 * </pre>
 * 
 * @param level The operations on the level file, in order, empty for none, unmodifiable.
 * @param placement The operations on the placement file, in order, empty for none, unmodifiable.
 */
public record DifferencesFile(List<Operation> level, List<Operation> placement)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "differences";
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Operation that adds a member or an element. */
    private static final String ADD = "add";
    /** Operation that removes a member or an element. */
    private static final String REMOVE = "remove";
    /** Operation that replaces a value. */
    private static final String REPLACE = "replace";

    /** Members of an operation. */
    private static final Schema OPERATION = new Schema();
    /** Name of the operation. */
    private static final Parameter<String> OP_MEMBER = OPERATION.choice("op", ADD, REMOVE, REPLACE)
                                                                .description("What the operation does.")
                                                                .required();
    /** Place of the operation. */
    private static final Parameter<String> PATH_MEMBER = OPERATION.text("path")
                                                                  .description("Place it changes, a JSON Pointer.")
                                                                  .minLength(1)
                                                                  .required();
    /** Value of the operation. */
    private static final Parameter<JsonValue> VALUE_MEMBER = OPERATION.value("value")
                                                                      .description("Value added or put in place.")
                                                                      .optional();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Operations on the level. */
    private static final Parameter<List<Configuration>> LEVEL_MEMBER = SCHEMA.object("level", OPERATION)
                                                                             .description("Changes to the level file.")
                                                                             .list()
                                                                             .required();
    /** Operations on the placement. */
    private static final Parameter<List<Configuration>> PLACEMENT_MEMBER = SCHEMA.object("placement", OPERATION)
                                                                                 .description(
                                                                                     "Changes to the placement file.")
                                                                                 .list()
                                                                                 .required();

    static
    {
        OPERATION.close();
        SCHEMA.close();
    }

    /**
     * Keep the operations.
     * 
     * @param level The operations on the level file, in order.
     * @param placement The operations on the placement file, in order.
     */
    public DifferencesFile
    {
        level = List.copyOf(level);
        placement = List.copyOf(placement);
    }

    /**
     * Get the schema of the root of the file, for the editor.
     * 
     * @return The closed schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Load a differences file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The differences.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws DefinitionException If the file is refused, with its name and the field.
     */
    public static DifferencesFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a differences file. The places are not checked here but when the operations are applied.
     * 
     * @param root The root of the document.
     * @return The differences.
     * @throws DefinitionException If the document is refused, with its source and the field.
     */
    public static DifferencesFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final DifferencesFile differences = new DifferencesFile(readOperations(LEVEL_MEMBER.read(configuration)),
                                                                readOperations(PLACEMENT_MEMBER.read(configuration)));
        configuration.checkAllRead();
        return differences;
    }

    /**
     * Read a list of operations.
     * 
     * @param list The objects of the operations.
     * @return The operations.
     */
    private static List<Operation> readOperations(List<Configuration> list)
    {
        final List<Operation> operations = new ArrayList<>(list.size());
        for (final Configuration configuration : list)
        {
            operations.add(readOperation(configuration));
        }
        return operations;
    }

    /**
     * Read an operation.
     * 
     * @param configuration The object of the operation.
     * @return The operation.
     * @throws DefinitionException If a value is missing or given to an operation that takes none, or if the place
     *             is not a JSON Pointer.
     */
    private static Operation readOperation(Configuration configuration)
    {
        final String op = OP_MEMBER.read(configuration);
        if (REMOVE.equals(op) == VALUE_MEMBER.isPresent(configuration))
        {
            throw configuration.createError(VALUE_MEMBER.getName(), "a value is for add and replace, which need one");
        }
        final String path = PATH_MEMBER.read(configuration);
        try
        {
            return switch (op)
            {
                case ADD -> Operation.add(path, VALUE_MEMBER.read(configuration));
                case REPLACE -> Operation.replace(path, VALUE_MEMBER.read(configuration));
                default -> Operation.remove(path);
            };
        }
        catch (final IllegalArgumentException exception)
        {
            final DefinitionException refused = configuration.createError(PATH_MEMBER.getName(),
                                                                          "not a JSON Pointer: " + path);
            refused.initCause(exception);
            throw refused;
        }
    }

    /**
     * Apply the operations of the level to a level file.
     * 
     * @param resources The resources of the game.
     * @param key The key of the level file.
     * @return The root of the level changed, its source the key.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the level file cannot be read.
     * @throws DefinitionException If an operation names a place the level does not have.
     */
    public JsonValue applyToLevel(Resources resources, ResourceKey key)
    {
        return apply(resources, key, LevelReader.FORMAT, level);
    }

    /**
     * Apply the operations of the placement to a placement file, or to its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the placement file.
     * @return The root of the placement changed, its source the key read.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the placement file cannot be read.
     * @throws DefinitionException If an operation names a place the placement does not have.
     */
    public JsonValue applyToPlacement(Resources resources, ResourceKey key)
    {
        return apply(resources, DataFiles.resolve(resources, key), PlacementFile.FORMAT, placement);
    }

    /**
     * Apply operations to a file. The document changed is not checked here: the reader of its format does it.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @param format The format of the file.
     * @param operations The operations.
     * @return The root of the document changed.
     */
    private static JsonValue apply(Resources resources, ResourceKey key, String format, List<Operation> operations)
    {
        final EditDocument document = EditDocument.open(resources.readBytes(key, DataFiles.MAX_BYTES),
                                                        key,
                                                        new EditFormat(format, null, (root, served, changed) ->
                                                        {
                                                            // Checked by the reader of the format
                                                        }),
                                                        resources);
        if (!operations.isEmpty())
        {
            document.apply(new OperationGroup(operations));
        }
        return document.getRoot();
    }
}
