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
package com.b3dgs.lionheart.cinematic;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FilterParameter;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.OriginalScreen;

/**
 * The drawing of the shots of a cinematic in the frame: the screen of the original, 320 pixels wide, its raster line
 * {@link OriginalScreen#FRAME_TOP} on the first line of a frame of 240 lines, centred in the frame, with the columns at
 * its sides where the pictures of the shot go on ({@link Shot#getMargin()}), black around (decision 0003). Each picture
 * is drawn with the index of each pixel ({@link PictureTable#indexOf(int)}) and the colours of the shot, line by line.
 * 
 * <p>
 * The dynamic effects of the remake ({@link Effect}) are drawn by a renderer that has them ({@link EffectFilter}):
 * each effect runs on the screen drawn so far, and what the shot draws after it goes one layer above. A shot without
 * effects, or a drawing without such a renderer, is drawn on the layer {@link #LAYER} alone, as the original.
 * </p>
 */
public final class CinematicDrawing implements AutoCloseable
{
    /** Layer of the drawing, a choice of the remake. */
    public static final int LAYER = 70;
    /** Width of the screen of the original (specs/cinematics.md 3). */
    public static final int WIDTH = 320;
    /** Height of the frame of the original screen (decision 0003). */
    public static final int HEIGHT = 240;
    /** Font of the large texts. */
    private static final ResourceKey LARGE = new ResourceKey("panel/fonts/font-large.fnt");
    /** Font of the small texts. */
    private static final ResourceKey SMALL = new ResourceKey("panel/fonts/font-loading.fnt");
    /** Shift of the alpha of a colour. */
    private static final int ALPHA = 24;
    /** Most alpha. */
    private static final int OPAQUE = 0xFF;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

    /** The images of the pictures. */
    private final ImageCache cache;
    /** The textures. */
    private final TextureStore textures;
    /** The pictures. */
    private final PictureTable table;
    /** The group of the fonts. */
    private final SheetGroup group;
    /** The large font. */
    private final BitmapFont largeFont;
    /** The small font. */
    private final BitmapFont smallFont;
    /** The style of the texts. */
    private final TextStyle textStyle = new TextStyle();
    /** The lines of the frame. */
    private final int lines;
    /** The colours of each line. */
    private final int[] colors;
    /** The line palette of the colours. */
    private final int palette;
    /** The line palettes of the plain colours, by colour. */
    private final Map<Integer, Integer> flats = new HashMap<>();
    /** The textures of the pictures, by name. */
    private final Map<String, PictureTextures> pictures = new HashMap<>();
    /** The renderer that draws the effects, {@code null} for none. */
    private final RenderBackend renderer;

    /**
     * Create the drawing, with the renderer of the dynamic effects.
     * 
     * @param resources The resources.
     * @param textures The textures of the renderer.
     * @param table The pictures.
     * @param frameHeight The lines of the frame.
     * @param renderer The renderer that draws the effects of the shots, on which they are registered
     *            ({@link EffectFilter#register(RenderBackend)}); {@code null} to draw none.
     */
    public CinematicDrawing(Resources resources,
                            TextureStore textures,
                            PictureTable table,
                            int frameHeight,
                            RenderBackend renderer)
    {
        super();

        this.textures = textures;
        this.renderer = renderer;
        this.table = table;
        lines = frameHeight;
        cache = new ImageCache(resources, textures);
        group = new SheetGroup(cache);
        final FontLoader fonts = new FontLoader(resources);
        largeFont = fonts.load(group, LARGE);
        smallFont = fonts.load(group, SMALL);
        colors = new int[Palettes.COLORS * lines];
        palette = textures.createLinePalette(Palettes.COLORS, lines, colors);
    }

    /**
     * Get the textures of a picture, created the first time.
     * 
     * @param name The name of the picture.
     * @return The textures.
     */
    private PictureTextures get(String name)
    {
        return pictures.computeIfAbsent(name, key -> new PictureTextures(table.get(key), cache, textures));
    }

    /**
     * Get the line palette of a plain colour, created the first time.
     * 
     * @param rgb The colour, 0xRRGGBB.
     * @return The line palette, of one colour.
     */
    private int getFlat(int rgb)
    {
        return flats.computeIfAbsent(Integer.valueOf(rgb), key ->
        {
            final int[] flat = new int[lines];
            Arrays.fill(flat, key.intValue());
            return Integer.valueOf(textures.createLinePalette(1, lines, flat));
        }).intValue();
    }

    /**
     * Draw a shot.
     * 
     * @param frame The frame.
     * @param shot The shot.
     * @param strings The texts of the player.
     * @param frameWidth The width of the frame.
     */
    public void render(CommandBuffer frame, Shot shot, StringTable strings, int frameWidth)
    {
        final int origin = (lines - HEIGHT) / 2 + shot.getTop() - OriginalScreen.FRAME_TOP;
        final int top = Math.max(0, origin);
        final int bottom = Math.min(lines, origin + shot.getLines());
        if (shot.getLines() > 0 && bottom > top)
        {
            for (int line = 0; line < lines; line++)
            {
                for (int c = 0; c < Palettes.COLORS; c++)
                {
                    colors[line * Palettes.COLORS + c] = Palettes.toRgb(shot.getColor(line - origin, c));
                }
            }
            textures.update(palette);
            final int left = (frameWidth - WIDTH) / 2;
            final int margin = Math.clamp(left, 0, shot.getMargin());
            frame.setViewport(new Viewport(left - margin, top, WIDTH + 2 * margin, bottom - top));
            final int dy = origin - top;
            final double clock = shot.getStep() * Scale.STEP_SECONDS;
            int layer = LAYER;
            for (final Item item : shot.getItems())
            {
                if (item instanceof final Draw draw)
                {
                    draw(frame, draw, margin, dy, layer);
                }
                else if (item instanceof final Text text)
                {
                    write(frame, text, strings, margin, dy, layer);
                }
                else if (item instanceof final Effect effect && isDrawn(effect))
                {
                    set(effect, left + effect.x(), origin + effect.y(), clock);
                    frame.effect(layer, effect.filter().getFilter());
                    layer++;
                }
            }
            frame.resetViewport();
        }
    }

    /**
     * Tell if an effect is drawn: by a renderer that has it, when it has some strength.
     * 
     * @param effect The effect.
     * @return {@code true} if drawn.
     */
    private boolean isDrawn(Effect effect)
    {
        return renderer != null && effect.strength() > 0.0 && renderer.isSupported(effect.filter().getFilter());
    }

    /**
     * Give the renderer the values of an effect.
     * 
     * @param effect The effect.
     * @param x The horizontal place of the effect in the frame.
     * @param y The vertical place of the effect in the frame.
     * @param clock The time, seconds.
     */
    private void set(Effect effect, double x, double y, double clock)
    {
        final OutputFilter filter = effect.filter().getFilter();
        set(filter, EffectFilter.ORIGIN_X, x);
        set(filter, EffectFilter.ORIGIN_Y, y);
        set(filter, EffectFilter.CLOCK, clock);
        set(filter, EffectFilter.STRENGTH, effect.strength());
        final List<FilterParameter> extras = effect.filter().getExtras();
        for (int i = 0; i < extras.size(); i++)
        {
            set(filter, extras.get(i), effect.values().get(i).doubleValue());
        }
    }

    /**
     * Give the renderer the value of a parameter of an effect, kept in the range of the parameter.
     * 
     * @param filter The effect.
     * @param parameter The parameter.
     * @param value The value.
     */
    private void set(OutputFilter filter, FilterParameter parameter, double value)
    {
        final double kept = Math.clamp(value, parameter.minimum(), parameter.maximum());
        renderer.setParameter(filter, parameter.name(), (float) kept);
    }

    /**
     * Draw a picture.
     * 
     * @param frame The frame.
     * @param draw The picture.
     * @param dx The column of the viewport where the screen starts.
     * @param dy The line of the frame of the screen minus that of the viewport.
     * @param layer The layer.
     */
    private void draw(CommandBuffer frame, Draw draw, int dx, int dy, int layer)
    {
        if (draw.sw() <= 0 || draw.sh() <= 0 || draw.width() <= 0 || draw.height() <= 0)
        {
            return;
        }
        final PictureTextures picture = get(draw.name());
        final int sx = draw.frame() % picture.getColumns() * picture.getWidth() + draw.sx();
        final int sy = draw.frame() / picture.getColumns() * picture.getHeight() + draw.sy();
        final float scaleX = (float) (draw.width() / (double) draw.sw());
        final float scaleY = (float) (draw.height() / (double) draw.sh());
        final float x = draw.mirror() ? (float) (dx + draw.x() + draw.width()) : (float) (dx + draw.x());
        frame.add(draw.zero() ? picture.getZeroTexture() : picture.getTexture(), sx, sy, draw.sw(), draw.sh())
             .pivot(0, 0)
             .position(x, (float) ((double) draw.y() + dy))
             .scale(draw.mirror() ? -scaleX : scaleX, scaleY)
             .layer(layer);
        if (draw.flat() == Draw.PICTURE)
        {
            frame.raster(picture.getIndexMap(draw.plane()), palette);
        }
        else
        {
            frame.raster(picture.getShapeMap(), getFlat(draw.flat())).alpha(draw.alpha());
        }
    }

    /**
     * Draw a text, line by line.
     * 
     * @param frame The frame.
     * @param text The text.
     * @param strings The texts of the player.
     * @param dx The column of the viewport where the screen starts.
     * @param dy The line of the frame of the screen minus that of the viewport.
     * @param layer The layer.
     */
    private void write(CommandBuffer frame, Text text, StringTable strings, int dx, int dy, int layer)
    {
        if (text.key().isEmpty() || !text.literal() && !strings.has(text.key()))
        {
            return;
        }
        final BitmapFont font = text.large() ? largeFont : smallFont;
        final int alpha = (int) Math.round((double) text.alpha() * OPAQUE);
        textStyle.layer(layer).tint(alpha << ALPHA | text.color() & RGB);
        final String[] rows = (text.literal() ? text.key() : strings.get(text.key())).split("\n");
        for (int i = 0; i < rows.length; i++)
        {
            font.draw(frame, rows[i], (double) text.x() + dx, (double) text.y() + i * text.line() + dy, textStyle);
        }
    }

    @Override
    public void close()
    {
        for (final PictureTextures picture : pictures.values())
        {
            picture.close();
        }
        pictures.clear();
        for (final Integer flat : flats.values())
        {
            textures.release(flat.intValue());
        }
        flats.clear();
        textures.release(palette);
        group.release();
    }
}
