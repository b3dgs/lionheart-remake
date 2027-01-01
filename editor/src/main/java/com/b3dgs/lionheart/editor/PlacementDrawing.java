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
package com.b3dgs.lionheart.editor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.editor.LevelDrawing;
import com.b3dgs.lionengine.editor.LevelPen;
import com.b3dgs.lionengine.editor.LevelShown;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
import com.b3dgs.lionheart.core.Scale;

/**
 * The drawing of the placements of a stage over the view of its level in the editor (engine ADR-0445, ADR-0449): for
 * each record of the placement file of the stage beside the level ({@link LevelStage}), the default frame of its actor
 * type ({@link ActorFrame}, its pivot at the start, engine ADR-0450) under the rest, the area that decides its
 * creation, the point where its object starts (the top left of the area) with the name of its actor type file, a line
 * to its attached record, and the path of a linear platform (type {@value PlatformRegistry#PATH_PLATFORM}: one
 * waypoint per three parameters from the second, offsets in pixels, y downwards). The placement is read again only
 * when the resources change, which the window does when the level changes. A level without a stage beside it, or a
 * stage without a placement file, draws nothing; a type without type file or sheet draws its data only; a stage or a
 * placement file that cannot be read is shown over the view by the window, with its message.
 */
final class PlacementDrawing implements LevelDrawing
{
    /** Color of the creation areas: grey, half transparent. */
    static final int AREA = 0x80C0C0C0;
    /** Color of the start points and their names: yellow. */
    static final int START = 0xFFFFD000;
    /** Color of the links to the attached records: cyan. */
    static final int LINK = 0xFF40E0FF;
    /** Color of the paths of the platforms: green. */
    static final int PATH = 0xFF40FF60;
    /** Radius of a start point, meters. */
    static final double START_RADIUS = 0.125;
    /** Half of an area. */
    private static final double HALF = 0.5;
    /** Parameters of a waypoint of a linear platform. */
    private static final int WAYPOINT = 3;
    /** Suffix of the name of an actor type file, not shown. */
    private static final String TYPE_SUFFIX = "-type.json";

    /** The resources the placement was read with, {@code null} before the first drawing. */
    private Resources read;
    /** The key of the level the placement was read for. */
    private ResourceKey readLevel;
    /** The records of the placement, empty without one. */
    private List<Placed> records = List.of();
    /** The name of each actor type of the stage, by enemy index. */
    private final Map<Integer, String> names = new HashMap<>();
    /** The default frame of each actor type of the stage that has one, by enemy index. */
    private final Map<Integer, ActorFrame> frames = new HashMap<>();

    /**
     * Create the drawing.
     */
    PlacementDrawing()
    {
        super();
    }

    @Override
    public void draw(LevelShown shown, LevelPen pen)
    {
        if (shown.resources() != read || !shown.key().equals(readLevel))
        {
            records = List.of();
            names.clear();
            frames.clear();
            read = shown.resources();
            readLevel = shown.key();
            load(shown.resources(), shown.key());
        }
        final Map<Integer, Placed> byNumber = new HashMap<>();
        for (final Placed placed : records)
        {
            byNumber.put(Integer.valueOf(placed.getRecord()), placed);
        }
        for (final Placed placed : records)
        {
            drawRecord(pen, placed, byNumber.get(Integer.valueOf(placed.getAttached())));
        }
    }

    /**
     * Get the records drawn.
     * 
     * @return The records of the placement read last, empty without one.
     */
    List<Placed> getRecords()
    {
        return records;
    }

    /**
     * Read the placement of the stage of a level.
     * 
     * @param resources The resources, as edited.
     * @param level The key of the level file.
     * @throws DefinitionException If the stage file, the placement file, an actor type file or its sheet is not valid:
     *             the window shows the message over the view, and the level draws nothing until it changes.
     * @throws ResourceException If the stage file, the placement file, an actor type file or its sheet cannot be
     *             read.
     */
    private void load(Resources resources, ResourceKey level)
    {
        final LevelStage stage = LevelStage.find(resources, level);
        if (stage != null && resources.exists(stage.placement()))
        {
            records = PlacementFile.load(resources, stage.placement()).records();
            stage.file().actors().forEach((index, type) ->
            {
                names.put(index, getName(type));
                final ActorFrame frame = ActorFrame.load(resources, type);
                if (frame != null)
                {
                    frames.put(index, frame);
                }
            });
        }
    }

    /**
     * Get the name shown of an actor type file.
     * 
     * @param type The key of the actor type file.
     * @return Its file name, without the suffix {@value #TYPE_SUFFIX}.
     */
    static String getName(ResourceKey type)
    {
        final String path = type.path();
        final String name = path.substring(path.lastIndexOf('/') + 1);
        return name.endsWith(TYPE_SUFFIX) ? name.substring(0, name.length() - TYPE_SUFFIX.length()) : name;
    }

    /**
     * Draw a record: the default frame of its type, its area, its start, its name, its link and its path.
     * 
     * @param pen The pen.
     * @param placed The record.
     * @param attached The record attached to it, {@code null} for none.
     */
    private void drawRecord(LevelPen pen, Placed placed, Placed attached)
    {
        final ActorFrame frame = placed.getType() == Placed.NO_TYPE ? null
                                                                    : frames.get(Integer.valueOf(placed.getEnemy()));
        if (frame != null)
        {
            pen.sprite(frame.sprite(), frame.frame(), placed.getX(), placed.getTop(), ActorFrame.MIRROR);
        }
        pen.setColor(AREA);
        pen.rectangle(placed.getX(), placed.getY(), placed.getWidth(), placed.getHeight());
        final double x = placed.getX();
        final double y = placed.getTop();
        if (attached != null)
        {
            pen.setColor(LINK);
            pen.line(x, y, attached.getX(), attached.getTop());
        }
        if (placed.getType() == PlatformRegistry.PATH_PLATFORM)
        {
            drawPath(pen, placed, x + placed.getWidth() * HALF, y - placed.getHeight() * HALF);
        }
        if (placed.getType() != Placed.NO_TYPE)
        {
            pen.setColor(START);
            pen.circle(x, y, START_RADIUS);
            pen.text(names.getOrDefault(Integer.valueOf(placed.getEnemy()), "#" + placed.getRecord()), x, y);
        }
    }

    /**
     * Draw the path of a linear platform: its waypoints from its start.
     * 
     * @param pen The pen.
     * @param placed The record of the platform.
     * @param startX The start, meters.
     * @param startY The start, meters, y upwards.
     */
    private static void drawPath(LevelPen pen, Placed placed, double startX, double startY)
    {
        pen.setColor(PATH);
        double x = startX;
        double y = startY;
        final int waypoints = Math.max(0, placed.getParamCount() - 1) / WAYPOINT;
        for (int i = 0; i < waypoints; i++)
        {
            final int first = 2 + i * WAYPOINT;
            final double nextX = x + Scale.toMeters(placed.getParam(first));
            final double nextY = y - Scale.toMeters(placed.getParam(first + 1));
            pen.line(x, y, nextX, nextY);
            x = nextX;
            y = nextY;
        }
    }
}
