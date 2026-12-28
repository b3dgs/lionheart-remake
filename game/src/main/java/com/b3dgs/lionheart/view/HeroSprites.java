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
package com.b3dgs.lionheart.view;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.b3dgs.lionengine.graphics.AtlasLoader;
import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.ColorTransform;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageAtlas;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.IndexMap;
import com.b3dgs.lionengine.graphics.LinePalette;
import com.b3dgs.lionengine.graphics.RasterPalette;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Draws the hero and his sword trail from {@code hero/hero.json}, {@code hero/hero-hang.json} and
 * {@code hero/hero-trail.json}: the picture the
 * moves chose ({@code Hero.getPicture()}), in the colours of the sword level (the templates {@code sword-1} to {@code
 * sword-4} of the sheets, hero-fight.md "Sword levels"), and of the clothes of his player ({@link HeroColors}),
 * mirrored when he looks left. {@code hero/frames.json} gives the sheet and
 * the cells of each picture and the shift of a mirrored one. It changes nothing of the play; call
 * {@link #close()} at the end of the scene.
 * 
 * <p>
 * The hero is a sprite of the original, not part of the playfield of the tiles: he keeps his colours above the water
 * and takes them changed by the fade of the water under it, line by line ({@link #createWater(TextureStore, int, int)}
 * and {@link SpriteWater}).
 * </p>
 */
public final class HeroSprites implements AutoCloseable
{
    /** Key of the sheet of the hero. */
    public static final ResourceKey SHEET = new ResourceKey("hero/hero.json");
    /** Key of the sheet of the hero where he hangs or climbs. */
    public static final ResourceKey HANG = new ResourceKey("hero/hero-hang.json");
    /** Key of the sheet of the sword trail. */
    public static final ResourceKey TRAIL = new ResourceKey("hero/hero-trail.json");
    /** Prefix of the templates of the sword levels. */
    public static final String SWORD = "sword-";
    /** Number of sword levels, each a template (hero-fight.md, "Sword levels"). */
    public static final int SWORDS = 4;
    /** Key of the atlas of the pictures of the sheets, packed from them (docs/game.md, "The sheets of the hero"). */
    private static final ResourceKey ATLAS = new ResourceKey("atlas/hero.json");
    /** The sheets, in the order of the sprites of a look. */
    private static final List<ResourceKey> SHEETS = List.of(SHEET, HANG, TRAIL);
    /** Index of the body on the ground in the sprites of a look. */
    private static final int GROUND_SPRITE = 0;
    /** Index of the body that hangs. */
    private static final int HANG_SPRITE = 1;
    /** Index of the trail. */
    private static final int TRAIL_SPRITE = 2;
    /** No trail. */
    public static final int NO_TRAIL = -1;

    /** The table of the pictures. */
    private final HeroFrames frames;
    /** The sprites of each look, a player then a sword level from 1: one per sheet of {@link #SHEETS}. */
    private final Sprite[] sprites;
    /** The images baked, one per sprite, released at the end. */
    private final Image[] baked;
    /** The colours of every picture, all different, {@code 0xRRGGBB}. */
    private final int[] colors;
    /** The index map of each baked image by its colours. */
    private final IndexMap[] indexMaps;

    /**
     * Load the sheets and bake the colours of each sword level for one player.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public HeroSprites(Resources resources, ImageCache cache, SheetGroup group)
    {
        this(resources, cache, group, 1);
    }

    /**
     * Load the sheets and bake the colours of each sword level for each player, in his clothes ({@link HeroColors}).
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @param players The number of players.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public HeroSprites(Resources resources, ImageCache cache, SheetGroup group, int players)
    {
        super();

        final int looks = SWORDS * players;
        sprites = new Sprite[looks * SHEETS.size()];
        baked = new Image[sprites.length];
        indexMaps = new IndexMap[baked.length];
        final HeroColors clothes = HeroColors.load(resources);

        frames = HeroFrames.load(resources);
        final List<SpriteSheet> sheets = loadSheets(resources, cache, group);
        for (int i = 0; i < baked.length; i++)
        {
            final SpriteSheet sheet = sheets.get(i % SHEETS.size());
            final int look = i / SHEETS.size();
            baked[i] = bake(cache,
                            sheet.getImage(),
                            sheet.getTemplate(SWORD + (look % SWORDS + 1)),
                            clothes.getClothes(look / SWORDS));
            sprites[i] = new Sprite(sheet, baked[i]);
        }
        colors = getColors(baked);
        final RasterPalette sources = SpriteWater.getPalette(colors, 0);
        for (int i = 0; i < baked.length; i++)
        {
            indexMaps[i] = cache.bakeIndexMap(baked[i], sources);
        }
    }

    /**
     * Load the sheets that are missing, their pictures packed in one without the empty borders of their cells: every
     * picture baked from them is as small. The sheets hold the pictures, so the atlas is released at once.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @return The sheets, in the order of {@link #SHEETS}.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    private static List<SpriteSheet> loadSheets(Resources resources, ImageCache cache, SheetGroup group)
    {
        if (!SHEETS.stream().allMatch(group::has))
        {
            final ImageAtlas atlas = new AtlasLoader(resources).load(cache, ATLAS);
            final SheetLoader loader = new SheetLoader(resources);
            for (final ResourceKey key : SHEETS)
            {
                if (!group.has(key))
                {
                    loader.load(group, key);
                }
            }
            atlas.release();
        }
        return SHEETS.stream().map(group::get).toList();
    }

    /**
     * Bake a picture in the colours of a sword level and of the clothes of a player, which have none in common.
     * 
     * @param cache The images of the scene.
     * @param image The picture.
     * @param sword The change of the colours of the sword.
     * @param clothes The change of the colours of the clothes.
     * @return The image, released by the caller.
     */
    private static Image bake(ImageCache cache, Image image, ColorMapping sword, ColorMapping clothes)
    {
        ColorMapping both = sword;
        for (int i = 0; i < clothes.size(); i++)
        {
            both = both.with(clothes.getKey(i), clothes.getTarget(i));
        }
        return cache.bake(image, ColorTransform.NONE.withMapping(both));
    }

    /**
     * Get the colours of pictures.
     * 
     * @param images The pictures.
     * @return The colours of their pixels that are not transparent, all different, in ascending order,
     *         {@code 0xRRGGBB}.
     */
    private static int[] getColors(Image... images)
    {
        final Set<Integer> found = new TreeSet<>();
        for (final Image image : images)
        {
            for (final int pixel : image.copyToBuffer().copyPixels())
            {
                if (pixel >>> StagePicture.ALPHA != 0)
                {
                    found.add(Integer.valueOf(pixel & StagePicture.RGB));
                }
            }
        }
        return found.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Create the colours of the hero in the water of a view.
     * 
     * @param textures The texture store of the renderer.
     * @param fade The fade of the water, a word ({@link com.b3dgs.lionheart.theme.ThemeWater#fade()}).
     * @param lines The height of the logical frame.
     * @return The colours, closed by the caller.
     */
    public SpriteWater createWater(TextureStore textures, int fade, int lines)
    {
        return SpriteWater.create(textures, colors, fade, lines);
    }

    /**
     * Get the colours of every picture of the hero and of his trail.
     * 
     * @return The colours, all different, in ascending order, {@code 0xRRGGBB}.
     */
    public int[] getColors()
    {
        return colors.clone();
    }

    /**
     * Draw the hero.
     * 
     * @param commands The buffer of the view.
     * @param pivotX The place of the pivot of the picture in the view: two pixels right of the middle of his body.
     * @param feetY The line of his feet in the view, plus the sinking.
     * @param picture The number of the picture ({@link HeroFrames}).
     * @param right {@code true} looking right, {@code false} mirrored.
     * @param sword The sword level, 1 to {@value #SWORDS}.
     * @param trail The picture of the trail, {@link #NO_TRAIL} for none.
     * @param layer The layer of the commands.
     */
    public void render(CommandBuffer commands,
                       double pivotX,
                       double feetY,
                       int picture,
                       boolean right,
                       int sword,
                       int trail,
                       int layer)
    {
        render(commands, 0, pivotX, feetY, picture, right, sword, trail, layer, null);
    }

    /**
     * Draw the hero of a player with the colours of the lines of a view.
     * 
     * @param commands The buffer of the view.
     * @param player The index of the player, whose clothes he has.
     * @param pivotX The place of the pivot of the picture in the view: two pixels right of the middle of his body.
     * @param feetY The line of his feet in the view, plus the sinking.
     * @param picture The number of the picture ({@link HeroFrames}).
     * @param right {@code true} looking right, {@code false} mirrored.
     * @param sword The sword level, 1 to {@value #SWORDS}.
     * @param trail The picture of the trail, {@link #NO_TRAIL} for none.
     * @param layer The layer of the commands.
     * @param water The colours of the water of the view ({@link #createWater(TextureStore, int, int)}), {@code null}
     *            to draw the pictures as they are.
     */
    public void render(CommandBuffer commands,
                       int player,
                       double pivotX,
                       double feetY,
                       int picture,
                       boolean right,
                       int sword,
                       int trail,
                       int layer,
                       SpriteWater water)
    {
        final int look = (player * SWORDS + Math.clamp(sword, 1, SWORDS) - 1) * SHEETS.size();
        final LinePalette palette = water == null ? null : water.getPalette();
        final HeroFrames.Picture shown = frames.get(picture);
        final double x = (double) Math.round(right ? pivotX : pivotX + shown.mirror());
        final double y = (double) Math.round(feetY);
        final int body = look + (shown.hanging() ? HANG_SPRITE : GROUND_SPRITE);
        sprites[body].setRaster(palette == null ? null : indexMaps[body], palette);
        draw(commands, sprites[body], shown.cell(), right, x, y, layer);
        if (trail != NO_TRAIL)
        {
            final int stroke = look + TRAIL_SPRITE;
            sprites[stroke].setRaster(palette == null ? null : indexMaps[stroke], palette);
            draw(commands, sprites[stroke], frames.get(trail).trailCell(), right, x, y, layer);
        }
    }

    /**
     * Draw a cell of a sheet at the pivot.
     * 
     * @param commands The buffer.
     * @param sprite The sprite of the sheet.
     * @param cell The cell, nothing drawn for {@link HeroFrames#NO_CELL}.
     * @param right {@code true} looking right.
     * @param x The pivot, horizontal.
     * @param y The pivot, vertical.
     * @param layer The layer.
     */
    private static void draw(CommandBuffer commands,
                             Sprite sprite,
                             int cell,
                             boolean right,
                             double x,
                             double y,
                             int layer)
    {
        if (cell < 0 || cell >= sprite.getFrameCount())
        {
            return;
        }
        sprite.setFrame(cell);
        sprite.setScale(right ? 1.0 : -1.0, 1.0);
        sprite.setLayer(layer);
        sprite.render(commands, x, y);
    }

    @Override
    public void close()
    {
        for (final IndexMap map : indexMaps)
        {
            if (map != null && !map.isReleased())
            {
                map.release();
            }
        }
        Arrays.fill(indexMaps, null);
        for (final Image image : baked)
        {
            if (image != null && !image.isReleased())
            {
                image.release();
            }
        }
    }
}
