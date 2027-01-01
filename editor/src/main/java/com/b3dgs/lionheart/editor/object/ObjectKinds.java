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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonReader;

/**
 * The types of objects of the game, read from {@value #FILE} beside this class: written by hand from the tables of
 * docs/reference/specs and docs/remake. A type that is not in it is shown with numbered parameters.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class ObjectKinds
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The file of the types. */
    public static final String FILE = "kinds.json";
    /** The format of the file. */
    public static final String FORMAT = "lionheart.editor-kinds";
    /** The version of the file. */
    private static final int VERSION = 1;
    /** Member: the name. */
    private static final String NAME = "name";
    /** Member: the tool tip. */
    private static final String TIP = "tip";

    /**
     * Read the types.
     * 
     * @return The types.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is not valid.
     */
    public static ObjectKinds load()
    {
        try (InputStream input = ObjectKinds.class.getResourceAsStream(FILE))
        {
            final Configuration root = new Configuration(new JsonReader().read(input.readAllBytes(), FILE).asObject());
            root.checkFormat(FORMAT, VERSION);
            final Map<Integer, ObjectKind> kinds = new TreeMap<>();
            final JsonArray array = root.getArray("kinds");
            for (int i = 0; i < array.size(); i++)
            {
                final ObjectKind kind = read(new Configuration(array.get(i).asObject()));
                kinds.put(Integer.valueOf(kind.type()), kind);
            }
            root.checkAllRead();
            return new ObjectKinds(kinds);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Read a type.
     * 
     * @param read Its object.
     * @return The type.
     */
    private static ObjectKind read(Configuration read)
    {
        final List<ObjectFlag> flags = new ArrayList<>();
        final JsonArray array = read.getArray("flags", null);
        for (int i = 0; array != null && i < array.size(); i++)
        {
            final Configuration flag = new Configuration(array.get(i).asObject());
            flags.add(new ObjectFlag(flag.getInt("bit"), flag.getString(NAME), flag.getString(TIP)));
            flag.checkAllRead();
        }
        final ObjectGroup group = ObjectGroup.valueOf(read.getString("group").toUpperCase(Locale.ROOT));
        final ObjectKind kind = new ObjectKind(read.getInt("type"),
                                               new ObjectKind.Text(read.getString(NAME),
                                                                   group,
                                                                   read.getString("about")),
                                               new ObjectParameters(readParameters(read, "parameters"),
                                                                    readParameters(read, "repeated")),
                                               flags,
                                               ObjectShape.valueOf(read.getString("shape", "none")
                                                                       .toUpperCase(Locale.ROOT)),
                                               read.getInt("handle", 0));
        read.checkAllRead();
        return kind;
    }

    /**
     * Read parameters.
     * 
     * @param read The object of the type.
     * @param member The member that holds them.
     * @return The parameters, empty without the member.
     */
    private static List<ObjectParameter> readParameters(Configuration read, String member)
    {
        final List<ObjectParameter> parameters = new ArrayList<>();
        final JsonArray array = read.getArray(member, null);
        for (int i = 0; array != null && i < array.size(); i++)
        {
            parameters.add(readParameter(new Configuration(array.get(i).asObject())));
        }
        return parameters;
    }

    /**
     * Read a parameter.
     * 
     * @param read Its object.
     * @return The parameter.
     */
    private static ObjectParameter readParameter(Configuration read)
    {
        final ObjectUnit unit = ObjectUnit.valueOf(read.getString("unit").toUpperCase(Locale.ROOT));
        final List<String> choices = new ArrayList<>();
        final JsonArray array = read.getArray("choices", null);
        for (int i = 0; array != null && i < array.size(); i++)
        {
            choices.add(array.get(i).asString());
        }
        final boolean positive = unit == ObjectUnit.STEPS || unit == ObjectUnit.COUNT;
        final int first = choices.isEmpty() ? 0 : read.getInt("first", 0);
        final int lowest = choices.isEmpty() && !positive ? ObjectParameter.LOWEST : first;
        final int highest = choices.isEmpty() ? ObjectParameter.HIGHEST : first + choices.size() - 1;
        final ObjectParameter parameter = new ObjectParameter(read.getString(NAME),
                                                              read.getString(TIP),
                                                              unit,
                                                              read.getInt("initial"),
                                                              read.getInt("min", lowest),
                                                              read.getInt("max", highest),
                                                              choices);
        read.checkAllRead();
        return parameter;
    }

    /** The types, by number. */
    private final Map<Integer, ObjectKind> kinds;

    /**
     * Create the types.
     * 
     * @param kinds The types, by number.
     */
    private ObjectKinds(Map<Integer, ObjectKind> kinds)
    {
        super();
        this.kinds = kinds;
    }

    /**
     * Get a type.
     * 
     * @param type Its number.
     * @return The type, one without description when the file has none.
     */
    public ObjectKind get(int type)
    {
        final ObjectKind kind = kinds.get(Integer.valueOf(type));
        return kind == null ? ObjectKind.of(type) : kind;
    }

    /**
     * Get the types.
     * 
     * @return The types described, by number.
     */
    public List<ObjectKind> getAll()
    {
        return List.copyOf(kinds.values());
    }
}
