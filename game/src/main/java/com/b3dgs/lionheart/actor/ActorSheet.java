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
 * Units: the size of a cell in meters, through {@link Scale}; the durations of the frames as written, in seconds.
 * 
 * @param key The key of the sheet file.
 * @param cellWidth The width of a cell, meters.
 * @param cellHeight The height of a cell, meters.
 * @param animations The animations by name, in the order of the file, unmodifiable.
 */
public record ActorSheet(ResourceKey key, double cellWidth, double cellHeight, Map<String, Animation> animations)
{
    /** Member of the animations. */
    private static final String MEMBER_ANIMATIONS = "animations";
    /** Member of the frames of an animation. */
    private static final String FRAMES = "frames";
    /** Member of the duration of each frame. */
    private static final String DURATIONS = "frameDurations";
    /** Member of the duration of all frames. */
    private static final String DURATION = "frameDuration";
    /** Member of the loop. */
    private static final String LOOP = "loop";

    /**
     * Keep the values.
     * 
     * @param key The key of the sheet file.
     * @param cellWidth The width of a cell, meters.
     * @param cellHeight The height of a cell, meters.
     * @param animations The animations by name, in the order of the file.
     */
    public ActorSheet
    {
        animations = Collections.unmodifiableMap(new LinkedHashMap<>(animations));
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
        return read(key, DataFiles.read(resources, key));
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
                animations.put(list.getKey(i), readAnimation(list.getValue(i).asObject()));
            }
        }
        return new ActorSheet(key, width, height, animations);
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
}
