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
package com.b3dgs.lionheart.convert.arena;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;

import com.b3dgs.lionheart.convert.underworld.OldXml;

/**
 * The waves of the battle of the old remake: its stage file ({@code stage/battle/stage1.xml} of the branch {@code
 * old}), kept as it is beside this class as {@value #FILE}.
 * 
 * @param x The x of the start of the hero, tiles.
 * @param y The y of the feet of the hero at the start, tiles from the bottom.
 * @param waves The waves, in the order of the file.
 */
record OldWaves(double x, double y, List<Wave> waves)
{
    /** Name of the copy of the stage file. */
    static final String FILE = "battle.xml";
    /** Attribute of the x. */
    private static final String ATTRIBUTE_X = "tx";
    /** Attribute of the y. */
    private static final String ATTRIBUTE_Y = "ty";

    /**
     * Keep the waves.
     * 
     * @param x The x of the start of the hero.
     * @param y The y of the feet of the hero at the start.
     * @param waves The waves.
     */
    OldWaves
    {
        waves = List.copyOf(waves);
    }

    /**
     * Read the copy of the stage file.
     * 
     * @return The waves.
     * @throws IOException If it cannot be read, or has no start.
     */
    static OldWaves load() throws IOException
    {
        try (InputStream input = OldWaves.class.getResourceAsStream(FILE))
        {
            if (input == null)
            {
                throw new IOException("No file " + FILE);
            }
            return read(OldXml.read(input, FILE));
        }
    }

    /**
     * Read a stage file.
     * 
     * @param root Its root.
     * @return The waves.
     * @throws IOException If it has no start.
     */
    private static OldWaves read(Element root) throws IOException
    {
        final List<Element> checkpoints = OldXml.getAll(root, "checkpoint");
        if (checkpoints.isEmpty())
        {
            throw new IOException(FILE + ": no start");
        }
        final List<Wave> waves = new ArrayList<>();
        for (final Element spawn : OldXml.getAll(root, "spawn"))
        {
            final List<Entity> entities = new ArrayList<>();
            for (final Element entity : OldXml.getAll(spawn, "entity"))
            {
                entities.add(readEntity(entity));
            }
            waves.add(new Wave((int) OldXml.getNumber(spawn, "delay"), entities));
        }
        final Element start = checkpoints.get(0);
        return new OldWaves(OldXml.getNumber(start, ATTRIBUTE_X), OldXml.getNumber(start, ATTRIBUTE_Y), waves);
    }

    /**
     * Read an object.
     * 
     * @param element Its element.
     * @return The object.
     */
    private static Entity readEntity(Element element)
    {
        final String file = element.getAttribute("file");
        double sh = 0.0;
        double sv = 0.0;
        for (final Element patrol : OldXml.getAll(element, "patrol"))
        {
            sh = OldXml.getNumber(patrol, "sh");
            sv = OldXml.getNumber(patrol, "sv");
        }
        return new Entity(file.substring(file.lastIndexOf('/') + 1, file.lastIndexOf('.')),
                          OldXml.getNumber(element, ATTRIBUTE_X),
                          OldXml.getNumber(element, ATTRIBUTE_Y),
                          sh,
                          sv);
    }

    /**
     * A wave: the objects created together.
     * 
     * @param delay The time since the start, milliseconds.
     * @param entities The objects.
     */
    record Wave(int delay, List<Entity> entities)
    {
        /**
         * Keep the objects.
         * 
         * @param delay The time since the start.
         * @param entities The objects.
         */
        Wave
        {
            entities = List.copyOf(entities);
        }
    }

    /**
     * An object.
     * 
     * @param kind The name of its file, {@code Bee} for example.
     * @param tx The x, tiles.
     * @param ty The y, tiles from the bottom.
     * @param sh Its speed to the right, in walk speeds of the old hero (2 pixels per step), 0 for none.
     * @param sv Its speed upwards, the same.
     */
    record Entity(String kind, double tx, double ty, double sh, double sv)
    {
    }
}
