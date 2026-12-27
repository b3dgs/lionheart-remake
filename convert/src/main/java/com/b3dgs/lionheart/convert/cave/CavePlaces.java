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
package com.b3dgs.lionheart.convert.cave;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;

import com.b3dgs.lionheart.convert.OldXml;

/**
 * The places of the third cave in the old remake: its stage file ({@value #SOURCE} of the branch {@code old}), kept as
 * it is next to this class as {@value #FILE} ({@code original/provenance.json}). Places are in tiles, y from the bottom
 * of the map.
 * 
 * @param checkpoints The checkpoints, in the order of the file: the first one is the start of the hero.
 * @param entities The objects, in the order of the file.
 */
record CavePlaces(List<Checkpoint> checkpoints, List<Entity> entities)
{
    /** Name of the copy of the stage file. */
    static final String FILE = "stage2.xml";
    /** Name of the stage file in the old remake. */
    static final String SOURCE = "stage/story/veteran/stage2.xml";
    /** Attribute of the x. */
    private static final String ATTRIBUTE_X = "tx";
    /** Attribute of the y. */
    private static final String ATTRIBUTE_Y = "ty";

    /**
     * Create the places.
     * 
     * @param checkpoints The checkpoints.
     * @param entities The objects.
     */
    CavePlaces
    {
        checkpoints = List.copyOf(checkpoints);
        entities = List.copyOf(entities);
    }

    /**
     * Load the places from the class path.
     * 
     * @return The places.
     * @throws IOException If the file cannot be read.
     */
    static CavePlaces load() throws IOException
    {
        try (InputStream input = CavePlaces.class.getResourceAsStream(FILE))
        {
            if (input == null)
            {
                throw new IOException("No resource " + FILE);
            }
            return read(input);
        }
    }

    /**
     * Read a stage file of the old remake.
     * 
     * @param input The stage file.
     * @return The places.
     * @throws IOException If the file cannot be read.
     * @throws IllegalArgumentException If a number is missing.
     */
    static CavePlaces read(InputStream input) throws IOException
    {
        final Element root = OldXml.read(input, FILE);
        final List<Checkpoint> checkpoints = new ArrayList<>();
        for (final Element element : OldXml.getAll(root, "checkpoint"))
        {
            checkpoints.add(new Checkpoint(getNumber(element, ATTRIBUTE_X),
                                           getNumber(element, ATTRIBUTE_Y),
                                           element.hasAttribute("next")));
        }
        final List<Entity> entities = new ArrayList<>();
        for (final Element element : OldXml.getAll(root, "entity"))
        {
            entities.add(readEntity(element));
        }
        return new CavePlaces(checkpoints, entities);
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
        Patrol patrol = null;
        for (final Element child : OldXml.getAll(element, "patrol"))
        {
            patrol = new Patrol((int) getNumber(child, "amplitude"),
                                (int) getNumber(child, "offset"),
                                getNumber(child, "sh"));
        }
        boolean follow = true;
        for (final Element child : OldXml.getAll(element, "spider"))
        {
            follow = Boolean.parseBoolean(child.getAttribute("follow"));
        }
        return new Entity(file.substring(file.lastIndexOf('/') + 1, file.lastIndexOf('.')),
                          getNumber(element, ATTRIBUTE_X),
                          getNumber(element, ATTRIBUTE_Y),
                          patrol,
                          follow);
    }

    /**
     * Get a number of an element, which must be there: unlike the other stage files, this one gives all of them.
     * 
     * @param element The element.
     * @param name The attribute.
     * @return The number.
     * @throws IllegalArgumentException If it is missing or no number.
     */
    private static double getNumber(Element element, String name)
    {
        if (!element.hasAttribute(name))
        {
            throw new IllegalArgumentException(FILE + ": " + element.getTagName() + " without " + name);
        }
        return OldXml.getNumber(element, name);
    }

    /**
     * A checkpoint: the feet of the hero, his middle on the left of the tile.
     * 
     * @param tx The x, tiles.
     * @param ty The y, tiles from the bottom.
     * @param next {@code true} if it leads to another stage: the exit.
     */
    record Checkpoint(double tx, double ty, boolean next)
    {
    }

    /**
     * An object.
     * 
     * @param kind The name of its file, {@code Spider1} for example.
     * @param tx The x, tiles.
     * @param ty The y, tiles from the bottom.
     * @param patrol The walk it is given, {@code null} for none.
     * @param follow {@code true} if a spider without walk hunts the hero.
     */
    record Entity(String kind, double tx, double ty, Patrol patrol, boolean follow)
    {
    }

    /**
     * The walk of a spider, to the left of its place and back.
     * 
     * @param amplitude The length of the walk, pixels.
     * @param offset The start of the walk, pixels to the right of the place.
     * @param speed The speed, in walk speeds of the old hero (2 pixels per step), negative to the left.
     */
    record Patrol(int amplitude, int offset, double speed)
    {
    }
}
