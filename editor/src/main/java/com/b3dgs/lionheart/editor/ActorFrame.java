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

import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.editor.ObjectSprite;
import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSheet;
import com.b3dgs.lionheart.actor.ActorTypeFile;

/**
 * The default frame of an actor type, the one the editor draws a placed record with (docs/game.md, "Objects drawn in
 * the editor"): the first frame of the animation {@value #IDLE} if its sheet has one, else of the first of
 * {@link #FITTING} it has, else the first frame of the sheet, its cell 0, through the first animation that shows it
 * (the pen of the engine draws the frames of an animation), else the first frame of its first animation. A sheet
 * without animation has no default frame.
 *
 * <p>
 * The frame is never mirrored ({@link #MIRROR}): a record of a placement has no facing, the first way of a type that
 * moves is one of its parameters, read by its behaviour, and the game draws no actor mirrored (the original has a
 * picture for each way).
 *
 * @param sprite The sheet and the animation.
 * @param frame The index of the frame in the animation, from 0.
 */
public record ActorFrame(ObjectSprite sprite, int frame)
{
    /** The animation shown first. */
    static final String IDLE = "idle";
    /** The animations shown without {@value #IDLE}, the first the sheet has. */
    static final List<String> FITTING = List.of("stand", "move", "walk", "fly");
    /** The first cell of a sheet. */
    static final int FIRST_CELL = 0;
    /** The frame is drawn as in the sheet. */
    public static final boolean MIRROR = false;

    /**
     * Get the default frame of a sheet.
     *
     * @param sheet The sheet.
     * @return The default frame, {@code null} for a sheet without animation.
     */
    public static ActorFrame choose(ActorSheet sheet)
    {
        final Map<String, Animation> animations = sheet.animations();
        String name = animations.containsKey(IDLE) ? IDLE : null;
        for (int i = 0; name == null && i < FITTING.size(); i++)
        {
            if (animations.containsKey(FITTING.get(i)))
            {
                name = FITTING.get(i);
            }
        }
        int frame = 0;
        if (name == null)
        {
            final Map.Entry<String, Integer> first = getFirstCell(animations);
            if (first != null)
            {
                name = first.getKey();
                frame = first.getValue().intValue();
            }
        }
        return name != null ? new ActorFrame(new ObjectSprite(sheet.key(), name), frame) : null;
    }

    /**
     * Get the first frame of a sheet: its cell {@value #FIRST_CELL} in the first animation that shows it, else the
     * first frame of its first animation.
     * 
     * @param animations The animations of the sheet, in the order of the file.
     * @return The name of the animation and the index of the frame in it, {@code null} without animation.
     */
    private static Map.Entry<String, Integer> getFirstCell(Map<String, Animation> animations)
    {
        for (final Map.Entry<String, Animation> entry : animations.entrySet())
        {
            final Animation animation = entry.getValue();
            for (int i = 0; i < animation.getFrameCount(); i++)
            {
                if (animation.getFrame(i) == FIRST_CELL)
                {
                    return Map.entry(entry.getKey(), Integer.valueOf(i));
                }
            }
        }
        return animations.isEmpty() ? null : Map.entry(animations.keySet().iterator().next(), Integer.valueOf(0));
    }

    /**
     * Get the default frame of an actor type.
     *
     * @param resources The resources, as edited.
     * @param type The key of the actor type file.
     * @return The default frame of its sheet, {@code null} without type file, sheet file or animation.
     * @throws DefinitionException If the type file or the sheet file is not valid.
     * @throws ResourceException If the type file or the sheet file cannot be read.
     */
    public static ActorFrame load(Resources resources, ResourceKey type)
    {
        if (!resources.exists(type))
        {
            return null;
        }
        final ResourceKey sheet = ActorTypeFile.load(resources, type).sheet();
        return resources.exists(sheet) ? choose(ActorSheet.load(resources, sheet)) : null;
    }
}
