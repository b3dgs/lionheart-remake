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
package com.b3dgs.lionheart.actor;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.graphics.AnimationLoop;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Scale;

/**
 * What the logic of an actor reads of its sprite sheet ({@code lionengine.sheet}, converted from the original): the
 * size of a cell and the animations, without the picture. The logic advances an animation itself, one step per call
 * ({@link ActorAnimation}), as the original does (docs/reference/specs/objects.md, "Animation"); the drawing reads the
 * same sheet through the engine.
 * 
 * <p>
 * Units: the size of a cell in meters, through {@link Scale}; the durations of the frames as written, in seconds. An
 * animation may have the offsets of the original ({@link ActorOffsets}), read from the offsets file beside the sheet
 * ({@link #withOffsets(JsonValue)}): the engine does not read them.
 * 
 * @param key The key of the sheet file.
 * @param cellWidth The width of a cell, meters.
 * @param cellHeight The height of a cell, meters.
 * @param animations The animations by name, in the order of the file, unmodifiable.
 * @param offsets The offsets by name of animation, only for the animations that have some, unmodifiable.
 */
public record ActorSheet(ResourceKey key,
                         double cellWidth,
                         double cellHeight,
                         Map<String, Animation> animations,
                         Map<String, ActorOffsets> offsets)
{
    /** Member of the animations. */
    private static final String MEMBER_ANIMATIONS = "animations";
    /** Member of the offsets of the frames. */
    private static final String MEMBER_OFFSETS = "offsets";
    /** Member of the frames of an animation. */
    private static final String FRAMES = "frames";
    /** Member of the duration of each frame. */
    private static final String DURATIONS = "frameDurations";
    /** Member of the duration of all frames. */
    private static final String DURATION = "frameDuration";
    /** Member of the loop. */
    private static final String LOOP = "loop";
    /** Format of an offsets file. */
    public static final String OFFSETS_FORMAT = DataFiles.PREFIX + MEMBER_OFFSETS;
    /** Newest version of the format of an offsets file. */
    public static final int OFFSETS_VERSION = 1;
    /** Mark of an offsets file, before the extension of the sheet file. */
    public static final String OFFSETS_MARK = "-offsets";

    /** Members of the root of an offsets file. */
    private static final Schema ROOT_SCHEMA = new Schema();
    /** Animations with offsets, by name. */
    private static final Parameter<JsonValue> ANIMATIONS_NODE = ROOT_SCHEMA.value(MEMBER_ANIMATIONS)
                                                                      .description("Offsets by name of animation.")
                                                                      .required();
    /** Members of an animation of an offsets file. */
    private static final Schema SCHEMA = new Schema();
    /** Horizontal offset of the chunk. */
    private static final Parameter<Integer> OFFSET_X = SCHEMA.integer("offsetX")
                                                             .description("Offset of the chunk, pixels, right.")
                                                             .defaultValue(Integer.valueOf(0));
    /** Vertical offset of the chunk. */
    private static final Parameter<Integer> OFFSET_Y = SCHEMA.integer("offsetY")
                                                             .description("Offset of the chunk, pixels, down.")
                                                             .defaultValue(Integer.valueOf(0));
    /** Offset of each frame. */
    private static final Parameter<JsonValue> OFFSETS_NODE = SCHEMA.value(MEMBER_OFFSETS)
                                                              .description("Offset [x, y] of each frame, pixels.")
                                                              .optional();

    static
    {
        ROOT_SCHEMA.close();
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param key The key of the sheet file.
     * @param cellWidth The width of a cell, meters.
     * @param cellHeight The height of a cell, meters.
     * @param animations The animations by name, in the order of the file.
     * @param offsets The offsets by name of animation.
     */
    public ActorSheet
    {
        animations = Collections.unmodifiableMap(new LinkedHashMap<>(animations));
        offsets = Map.copyOf(offsets);
    }

    /**
     * Keep the values of a sheet without offsets.
     * 
     * @param key The key of the sheet file.
     * @param cellWidth The width of a cell, meters.
     * @param cellHeight The height of a cell, meters.
     * @param animations The animations by name, in the order of the file.
     */
    public ActorSheet(ResourceKey key, double cellWidth, double cellHeight, Map<String, Animation> animations)
    {
        this(key, cellWidth, cellHeight, animations, Map.of());
    }

    /**
     * Load the animations of a sheet file, or of its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the sheet file.
     * @return The sheet.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is not a sheet file.
     */
    public static ActorSheet load(Resources resources, ResourceKey key)
    {
        final ActorSheet sheet = read(key, DataFiles.read(resources, key));
        final ResourceKey offsets = getOffsetsKey(key);
        return resources.exists(offsets) ? sheet.withOffsets(DataFiles.read(resources, offsets)) : sheet;
    }

    /**
     * Read the animations of the root of a sheet file.
     * 
     * @param key The key of the sheet file.
     * @param root The root of the document.
     * @return The sheet.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is not a sheet file.
     */
    public static ActorSheet read(ResourceKey key, JsonValue root)
    {
        final Configuration configuration = new Configuration(root.asObject());
        configuration.checkFormat(SheetLoader.FORMAT, SheetLoader.VERSION);
        final double width = Scale.toMeters(configuration.getInt("cellWidth"));
        final double height = Scale.toMeters(configuration.getInt("cellHeight"));
        final Map<String, Animation> animations = new LinkedHashMap<>();
        final JsonObject object = root.asObject();
        if (object.has(MEMBER_ANIMATIONS))
        {
            final JsonObject list = object.get(MEMBER_ANIMATIONS).asObject();
            for (int i = 0; i < list.size(); i++)
            {
                final JsonObject animation = list.getValue(i).asObject();
                animations.put(list.getKey(i), readAnimation(animation));
            }
        }
        return new ActorSheet(key, width, height, animations, Map.of());
    }

    /**
     * Read an animation.
     * 
     * @param animation The animation.
     * @return The animation read.
     */
    private static Animation readAnimation(JsonObject animation)
    {
        final JsonArray frames = animation.get(FRAMES).asArray();
        final int[] cells = new int[frames.size()];
        final double[] durations = new double[frames.size()];
        final JsonArray each = animation.has(DURATIONS) ? animation.get(DURATIONS).asArray() : null;
        final double all = animation.has(DURATION) ? animation.get(DURATION).asDouble() : Scale.STEP_SECONDS;
        for (int i = 0; i < cells.length; i++)
        {
            cells[i] = frames.get(i).asInt();
            if (each != null && i < each.size())
            {
                durations[i] = each.get(i).asDouble();
            }
            else
            {
                durations[i] = all;
            }
        }
        return new Animation(cells, durations, readLoop(animation));
    }

    /**
     * Read the offsets of an animation.
     * 
     * @param animation The animation.
     * @return The offsets, 0 where none is written.
     * @throws com.b3dgs.lionengine.DefinitionException If a member is unknown, or of a wrong kind.
     */
    private static ActorOffsets readOffsets(JsonValue animation)
    {
        final Configuration configuration = new Configuration(animation.asObject());
        final int chunkX = OFFSET_X.readInt(configuration);
        final int chunkY = OFFSET_Y.readInt(configuration);
        final JsonArray frames = OFFSETS_NODE.isPresent(configuration)
                                                                     ? OFFSETS_NODE.read(configuration).asArray()
                                                                     : null;
        final int count = frames != null ? frames.size() : 0;
        final int[] framesX = new int[count];
        final int[] framesY = new int[count];
        for (int i = 0; i < count; i++)
        {
            final JsonArray pair = frames.get(i).asArray();
            framesX[i] = pair.get(0).asInt();
            framesY[i] = pair.get(1).asInt();
        }
        configuration.checkAllRead();
        return new ActorOffsets(chunkX, chunkY, framesX, framesY);
    }

    /**
     * Get the same sheet with the offsets of its animations, read from an offsets file
     * ({@link #getOffsetsKey(ResourceKey)}): a document of the format {@value #OFFSETS_FORMAT}, whose
     * {@code animations} are the names of the animations with their {@code offsetX}, {@code offsetY} and
     * {@code offsets}.
     * 
     * @param root The root of the offsets file.
     * @return The sheet with its offsets.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public ActorSheet withOffsets(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, OFFSETS_FORMAT, OFFSETS_VERSION);
        final JsonObject list = ANIMATIONS_NODE.read(configuration).asObject();
        final Map<String, ActorOffsets> read = new LinkedHashMap<>();
        for (int i = 0; i < list.size(); i++)
        {
            read.put(list.getKey(i), readOffsets(list.getValue(i)));
        }
        configuration.checkAllRead();
        return new ActorSheet(key, cellWidth, cellHeight, animations, read);
    }

    /**
     * Get the key of the offsets file of a sheet: the same folder and name, {@value #OFFSETS_MARK} before the
     * extension.
     * 
     * @param key The key of the sheet file.
     * @return The key of its offsets file.
     */
    public static ResourceKey getOffsetsKey(ResourceKey key)
    {
        final String path = key.path();
        final int dot = path.lastIndexOf('.');
        return new ResourceKey(dot > path.lastIndexOf('/') + 1 ? path.substring(0, dot) + OFFSETS_MARK
                                                                 + path.substring(dot) : path + OFFSETS_MARK);
    }

    /**
     * Read the loop of an animation.
     * 
     * @param animation The animation.
     * @return The loop, {@link AnimationLoop#ONCE} if none.
     */
    private static AnimationLoop readLoop(JsonObject animation)
    {
        AnimationLoop found = AnimationLoop.ONCE;
        if (animation.has(LOOP))
        {
            final String name = animation.get(LOOP).asString();
            for (final AnimationLoop loop : AnimationLoop.values())
            {
                if (loop.getName().equals(name))
                {
                    found = loop;
                }
            }
        }
        return found;
    }

    /**
     * Get an animation.
     * 
     * @param name The name of the animation.
     * @return The animation, {@code null} if the sheet has none of this name.
     */
    public Animation getAnimation(String name)
    {
        return animations.get(name);
    }

    /**
     * Get the offsets of an animation.
     * 
     * @param name The name of the animation.
     * @return The offsets, {@link ActorOffsets#NONE} if it has none.
     */
    public ActorOffsets getOffsets(String name)
    {
        return offsets.getOrDefault(name, ActorOffsets.NONE);
    }
}
