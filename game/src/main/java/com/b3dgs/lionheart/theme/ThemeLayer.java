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

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * A layer of the background (docs/reference/formats/copper.md, "Layers, from top to bottom", "Second playfield" and
 * "Parallax of the ride"): a picture of the theme folder, or a plain colour, placed by its anchor, moved by its scroll
 * or by its bands of clouds. Its pixel of index {@code k} shows the colour register {@code 8 + k} of the second
 * playfield. The colours of the registers are those of the list of the background; some layers write their own colours
 * first, {@code written} lines before their first line (copper.md, "Second playfield: colours and planes"), then the
 * list goes on changing them.
 * 
 * <pre>
 * {"name": "mountains", "image": "1-1-mountains.png", "order": 1, "playfield": 2, "planes": 3,
 *  "colors": ["fea", "ec7", "d97", "a76", "655", "435", "325"], "written": 0,
 *  "place": {"anchor": "horizon", "offset": 0, "lines": 64},
 *  "scroll": {"terms": [{"num": 1, "den": 4}], "wrap": 160, "origin": 8}}
 * </pre>
 * 
 * @param name The name of the layer.
 * @param image The name of the picture in the theme folder, {@code null} for a plain colour.
 * @param color The plain colour, {@code 0xRRGGBB}, -1 for a picture.
 * @param order The order of drawing, from the farthest.
 * @param playfield The playfield: 2 the second one (the background), 1 the one of the tiles, 0 sprites.
 * @param planes The number of planes of the picture.
 * @param place The vertical place.
 * @param bands The bands of clouds, stacked from the first line, empty for none.
 * @param scroll The horizontal place, {@code null} for the bands or a plain colour.
 * @param colors The colours of the indexes 1 and up of the picture, {@code 0xRRGGBB}, {@code null} if not given: the
 *            picture is then drawn as it is, without the list of the background.
 * @param written The lines before the first line where the layer writes its colours in the registers, -1 if it does
 *            not.
 * @param frames The number of pictures side by side in the picture, 0 for none.
 * @param follow The horizontal place of a sprite from the hero, in pixels.
 * @param keys The colours of the indexes 1 and up in the picture file, {@code 0xRRGGBB}, {@code null} for
 *            {@code colors}: given when two indexes of {@code colors} share a colour (the wood of the ride), so that
 *            each pixel finds its index.
 * @param rise The speed on y beside the one of its anchor, {@link ThemeRise#NONE} by default.
 */
public record ThemeLayer(String name,
                         String image,
                         int color,
                         int order,
                         int playfield,
                         int planes,
                         ThemePlace place,
                         List<ThemeBand> bands,
                         ThemeScroll scroll,
                         int[] colors,
                         int written,
                         int frames,
                         int follow,
                         int[] keys,
                         ThemeRise rise)
{
    /** Name of the member of the colours. */
    private static final String MEMBER_COLORS = "colors";
    /** Name of the member of the colours of the indexes in the picture file. */
    private static final String MEMBER_KEYS = "keys";

    /** Name of the member of the speed on y. */
    private static final String MEMBER_RISE = "rise";

    /** Playfield of the background (docs/reference/formats/copper.md, "Second playfield: colours and planes"). */
    public static final int BACKGROUND = 2;
    /** Member of the plain colour. */
    private static final String MEMBER_COLOR = "color";
    /** Member of the bands. */
    private static final String MEMBER_BANDS = "bands";
    /** Member of the scroll. */
    private static final String MEMBER_SCROLL = "scroll";

    /**
     * Read a layer.
     * 
     * @param layer The layer.
     * @return The layer.
     * @throws com.b3dgs.lionengine.DefinitionException If the layer is refused.
     */
    public static ThemeLayer read(JsonValue layer)
    {
        final JsonObject object = ThemeJson.object(layer);
        final String image = ThemeJson.optionalText(object, "image");
        final int color = object.has(MEMBER_COLOR) ? ThemeJson.color(object, MEMBER_COLOR) : -1;
        if (image == null == (color < 0))
        {
            throw ThemeJson.refuse(layer, "A layer has an image or a colour");
        }
        final List<ThemeBand> bands;
        if (object.has(MEMBER_BANDS))
        {
            final JsonArray array = ThemeJson.array(object, MEMBER_BANDS);
            final ThemeBand[] read = new ThemeBand[array.size()];
            for (int i = 0; i < read.length; i++)
            {
                read[i] = ThemeBand.read(array.get(i));
            }
            bands = List.of(read);
        }
        else
        {
            bands = List.of();
        }
        final ThemeScroll scroll = object.has(MEMBER_SCROLL) ? ThemeScroll.read(object.get(MEMBER_SCROLL)) : null;
        if (image != null && bands.isEmpty() && scroll == null)
        {
            throw ThemeJson.refuse(layer, "A picture has a scroll or bands");
        }
        return new ThemeLayer(ThemeJson.text(object, "name"),
                              image,
                              color,
                              ThemeJson.integer(object, "order"),
                              ThemeJson.integer(object, "playfield"),
                              ThemeJson.integer(object, "planes"),
                              ThemePlace.read(ThemeJson.member(object, "place")),
                              bands,
                              scroll,
                              optionalColors(object, MEMBER_COLORS),
                              ThemeJson.integer(object, "written", -1),
                              ThemeJson.integer(object, "frames", 0),
                              ThemeJson.integer(object, "follow", 0),
                              optionalColors(object, MEMBER_KEYS),
                              object.has(MEMBER_RISE) ? ThemeRise.read(object.get(MEMBER_RISE)) : ThemeRise.NONE);
    }

    /**
     * Get the number of colours of the playfield of the layer: 3 for 2 planes, 7 for 3 planes.
     * 
     * @return The number of colour registers the layer uses after its colour 0.
     */
    public int getColorCount()
    {
        return (1 << planes) - 1;
    }

    /**
     * Read colours that a layer may give.
     * 
     * @param object The layer.
     * @param member The member of the colours.
     * @return The colours, {@code 0xRRGGBB}, {@code null} if not given.
     * @throws com.b3dgs.lionengine.DefinitionException If a colour is refused.
     */
    private static int[] optionalColors(JsonObject object, String member)
    {
        return object.has(member) ? ThemeJson.colors(object, member) : null;
    }

    /**
     * Get the colours by which a pixel of the picture finds its index: {@code keys}, else {@code colors}.
     * 
     * @return The colours of the indexes 1 and up in the picture file, {@code null} if the layer has no colours.
     */
    @Override
    public int[] keys()
    {
        return keys == null ? colors : keys;
    }

    /**
     * Tell if a layer has the place, the movement and the order of another one: with the same picture, only their
     * colours differ.
     * 
     * @param other The other layer.
     * @return {@code true} if they are drawn at the same place at every step.
     */
    public boolean isPlacedAs(ThemeLayer other)
    {
        return Arrays.equals(placement(), other.placement());
    }

    /**
     * Get the components that place the picture and move it.
     * 
     * @return The components.
     */
    private Object[] placement()
    {
        return new Object[]
        {
            Integer.valueOf(order),
            Integer.valueOf(playfield),
            place,
            bands,
            scroll,
            Integer.valueOf(frames),
            Integer.valueOf(follow),
            rise
        };
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof ThemeLayer other && Arrays.deepEquals(components(), other.components());
    }

    @Override
    public int hashCode()
    {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString()
    {
        return "ThemeLayer[name=" + name + ", image=" + image + ", color=" + color + ", order=" + order
               + ", playfield=" + playfield + ", planes=" + planes + ", place=" + place + ", bands=" + bands
               + ", scroll=" + scroll + ", colors=" + Arrays.toString(colors) + ", written=" + written + ", frames="
               + frames + ", follow=" + follow + ", keys=" + Arrays.toString(keys) + ", rise=" + rise + "]";
    }

    /**
     * Get the components, compared and hashed with the content of their arrays.
     * 
     * @return The components.
     */
    private Object[] components()
    {
        return new Object[]
        {
            name,
            image,
            Integer.valueOf(color),
            Integer.valueOf(order),
            Integer.valueOf(playfield),
            Integer.valueOf(planes),
            place,
            bands,
            scroll,
            colors,
            Integer.valueOf(written),
            Integer.valueOf(frames),
            Integer.valueOf(follow),
            keys,
            rise
        };
    }
}
