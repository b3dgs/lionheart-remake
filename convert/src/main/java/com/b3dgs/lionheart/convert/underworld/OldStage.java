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
package com.b3dgs.lionheart.convert.underworld;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Element;

import com.b3dgs.lionheart.convert.OldXml;

/**
 * A stage file of the old remake: its tide, its places and its objects (docs/remake/underworld.md, "Units"). The places
 * are in tiles, y from the bottom.
 * 
 * @param tide The tide.
 * @param checkpoints The checkpoints in the order of the file: the start first, the exit with a next stage.
 * @param entities The objects, in the order of the file.
 */
record OldStage(Tide tide, List<Checkpoint> checkpoints, List<Entity> entities)
{
    /** Attribute of the x. */
    private static final String ATTRIBUTE_X = "tx";
    /** Attribute of the y. */
    private static final String ATTRIBUTE_Y = "ty";

    /**
     * Create the stage.
     * 
     * @param tide The tide.
     * @param checkpoints The checkpoints.
     * @param entities The objects.
     */
    OldStage
    {
        checkpoints = List.copyOf(checkpoints);
        entities = List.copyOf(entities);
    }

    /**
     * Read a stage file.
     * 
     * @param file The file.
     * @return The stage.
     * @throws IOException If the file cannot be read or has no water.
     */
    static OldStage read(Path file) throws IOException
    {
        final Element root = OldXml.read(file);
        final List<Element> waters = OldXml.getAll(root, "foreground");
        if (waters.isEmpty())
        {
            throw new IOException(file + ": no water");
        }
        final Element water = waters.get(0);
        final Tide tide = new Tide((int) OldXml.getNumber(water, "waterDepth"),
                                   (int) OldXml.getNumber(water, "waterOffset"),
                                   OldXml.getNumber(water, "waterDepthSpeed"),
                                   (int) OldXml.getNumber(water, "raise"));
        final List<Checkpoint> checkpoints = new ArrayList<>();
        for (final Element element : OldXml.getAll(root, "checkpoint"))
        {
            checkpoints.add(new Checkpoint(OldXml.getNumber(element, ATTRIBUTE_X),
                                           OldXml.getNumber(element, ATTRIBUTE_Y),
                                           element.hasAttribute("next")));
        }
        final List<Entity> entities = new ArrayList<>();
        for (final Element element : OldXml.getAll(root, "entity"))
        {
            entities.add(readEntity(element));
        }
        return new OldStage(tide, checkpoints, entities);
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
            patrol = new Patrol((int) OldXml.getNumber(child, "amplitude"),
                                (int) OldXml.getNumber(child, "offset"),
                                OldXml.getNumber(child, "sh"));
        }
        boolean follow = true;
        for (final Element child : OldXml.getAll(element, "spider"))
        {
            follow = Boolean.parseBoolean(child.getAttribute("follow"));
        }
        return new Entity(file.substring(file.lastIndexOf('/') + 1, file.lastIndexOf('.')),
                          OldXml.getNumber(element, ATTRIBUTE_X),
                          OldXml.getNumber(element, ATTRIBUTE_Y),
                          patrol,
                          follow);
    }

    /**
     * The moving water (docs/remake/underworld.md, "Tide"): level = cos(a) x depth + depth + offset + raise.
     * 
     * @param depth The height of the wave around its middle, pixels.
     * @param offset The lowest level without raise, pixels from the bottom of the map.
     * @param speed The advance of a, radians by step.
     * @param raise The level added little by little at the start, pixels.
     */
    record Tide(int depth, int offset, double speed, int raise)
    {
    }

    /**
     * A checkpoint: the feet of the hero.
     * 
     * @param tx The x of his middle, tiles.
     * @param ty The y, tiles from the bottom.
     * @param next {@code true} if it leads to another stage: the exit.
     */
    record Checkpoint(double tx, double ty, boolean next)
    {
    }

    /**
     * An object.
     * 
     * @param kind The name of its file, {@code SeaUrchin} for example.
     * @param tx The x, tiles.
     * @param ty The y, tiles from the bottom.
     * @param patrol The walk it is given, {@code null} for the one of its kind.
     * @param follow {@code true} if an urchin without walk hunts the hero.
     */
    record Entity(String kind, double tx, double ty, Patrol patrol, boolean follow)
    {
    }

    /**
     * A walk from the place of an object and back.
     * 
     * @param amplitude The length of the walk, pixels.
     * @param offset The start of the walk, pixels to the right of the place.
     * @param speed The speed, in walk speeds of the old hero (2 pixels per step), negative to the left.
     */
    record Patrol(int amplitude, int offset, double speed)
    {
    }
}
