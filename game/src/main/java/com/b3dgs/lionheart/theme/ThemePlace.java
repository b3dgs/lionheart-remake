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
package com.b3dgs.lionheart.theme;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The vertical place of a layer, in lines of the picture of the original (docs/reference/formats/copper.md, "Layers,
 * from top to bottom" and "Parallax of the ride"). The anchors: {@code top} (line 0), {@code horizon} ({@code
 * bergePos}), {@code ride-u} ({@code bergePos + 64}), {@code ride-h} ({@code mapH x 16 - cameraY}),
 * {@code ride-foreground} ({@code (h - 64) x 120 / 100 - 45}).
 * 
 * <pre>
 * "place": {"anchor": "horizon", "offset": 0, "lines": 64}
 * "place": {"anchor": "top", "offset": 0, "end": "horizon", "align": "bottom"}
 * "place": {"anchor": "horizon", "offset": 0, "stack": "up"}
 * </pre>
 * 
 * @param anchor The anchor of the first line.
 * @param offset The lines from the anchor to the first line.
 * @param lines The number of lines, 0 for none given: to the end anchor or the bottom of the view.
 * @param end The anchor of the line after the last one, {@code null} for none.
 * @param bottom {@code true} if the bottom of the picture is on the last line ({@code align} {@code bottom}), its top
 *            on the first line when the lines are more than its rows.
 * @param up {@code true} if the bands are stacked upward from the first line ({@code stack} {@code up}).
 */
public record ThemePlace(String anchor, int offset, int lines, String end, boolean bottom, boolean up)
{
    /** Anchor of the top line of the view: the line 0 of the original, above it in a taller view. */
    public static final String TOP = "top";
    /** Anchor of the horizon. */
    public static final String HORIZON = "horizon";
    /** Anchor of the treetops of the ride, 64 lines below the horizon. */
    public static final String RIDE_U = "ride-u";
    /** Anchor of the bottom of the map in the ride. */
    public static final String RIDE_H = "ride-h";
    /** Anchor of the foreground of the ride. */
    public static final String RIDE_FOREGROUND = "ride-foreground";
    /** Member of the end. */
    private static final String MEMBER_END = "end";
    /** Member of the alignment. */
    private static final String ALIGN = "align";
    /** Alignment of the bottom. */
    private static final String ALIGN_BOTTOM = "bottom";
    /** Member of the stack. */
    private static final String STACK = "stack";
    /** Member of the lines. */
    private static final String MEMBER_LINES = "lines";

    /**
     * Read the place of a layer.
     * 
     * @param place The member of the layer.
     * @return The place.
     * @throws com.b3dgs.lionengine.DefinitionException If the member is refused.
     */
    public static ThemePlace read(JsonValue place)
    {
        final JsonObject object = ThemeJson.object(place);
        final String align = ThemeJson.optionalText(object, ALIGN);
        if (align != null && !ALIGN_BOTTOM.equals(align) && !TOP.equals(align))
        {
            throw ThemeJson.refuse(object.get(ALIGN), "Unknown alignment: " + align);
        }
        final String stack = ThemeJson.optionalText(object, STACK);
        if (stack != null && !"up".equals(stack))
        {
            throw ThemeJson.refuse(object.get(STACK), "Unknown stack: " + stack);
        }
        final int lines = ThemeJson.integer(object, MEMBER_LINES, 0);
        if (lines < 0)
        {
            throw ThemeJson.refuse(object.get(MEMBER_LINES), "The lines must not be negative");
        }
        final String anchor = anchor(object, "anchor");
        final String end = object.has(MEMBER_END) ? anchor(object, MEMBER_END) : null;
        return new ThemePlace(anchor,
                              ThemeJson.integer(object, "offset", 0),
                              lines,
                              end,
                              ALIGN_BOTTOM.equals(align),
                              stack != null);
    }

    /**
     * Read an anchor.
     * 
     * @param object The place.
     * @param name The name of the member.
     * @return The anchor.
     * @throws com.b3dgs.lionengine.DefinitionException If the anchor is unknown.
     */
    private static String anchor(JsonObject object, String name)
    {
        final String anchor = ThemeJson.text(object, name);
        final boolean picture = TOP.equals(anchor) || HORIZON.equals(anchor);
        final boolean ride = RIDE_U.equals(anchor) || RIDE_H.equals(anchor) || RIDE_FOREGROUND.equals(anchor);
        if (!picture && !ride)
        {
            throw ThemeJson.refuse(object.get(name), "Unknown anchor: " + anchor);
        }
        return anchor;
    }
}
