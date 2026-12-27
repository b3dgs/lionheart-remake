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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.ColorTransform;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * The sheets of the actors of a stage, as they are drawn: in the colours of the tileset of the map drawn, as the
 * silhouettes of a flash and in the colours of a boss, with the index maps of their registers, each made the first time
 * it is wanted and released with {@link #takeReleases()} (see {@link ActorSprites} for the colours).
 */
final class ActorSheets
{
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

    /** The sprite of each sheet in each set of colours of the boss. */
    private final Map<ResourceKey, Map<List<Integer>, Sprite>> bossSprites = new HashMap<>();
    /** The sprite last asked of each sheet of the boss part, with its colours. */
    private final Map<ResourceKey, Coloured> lastBoss = new HashMap<>();
    /** The images of the scene. */
    private final ImageCache cache;
    /** The sheets of the scene. */
    private final SheetGroup group;
    /** Reads the sheets. */
    private final SheetLoader loader;
    /** The sprite of each sheet. */
    private final Map<ResourceKey, Sprite> sprites = new HashMap<>();
    /** The silhouette of each sheet in each colour, {@code 0xRRGGBB}. */
    private final Map<ResourceKey, Map<Integer, Sprite>> flashes = new HashMap<>();
    /** The index map of the silhouette of each sheet, every pixel of the register of the flash. */
    private final Map<ResourceKey, Integer> flashMaps = new HashMap<>();
    /** The colour register of the flash. */
    private final int flashRegister;
    /** The images baked, released at the end. */
    private final List<Image> baked = new ArrayList<>();
    /** The texture store of the renderer. */
    private final TextureStore textures;
    /** The registers the tiles were drawn with, {@code 0xRRGGBB}. */
    private final int[] registers;
    /** The theme of the map drawn. */
    private final ThemeParts parts;
    /** The new colour of the registers that the theme shows in another colour on the objects, none for most themes. */
    private final ColorMapping objectColours;
    /** The index map of the registers of each sheet, created at its first drawing. */
    private final Map<ResourceKey, Integer> indexMaps = new HashMap<>();
    /** The slots of the register of the pulse of each sheet drawn in the colours of a boss, empty for none. */
    private final Map<ResourceKey, byte[]> pulseSlots = new HashMap<>();
    /** The index map of the register of the pulse of each picture in the colours of a boss that has some. */
    private final Map<Image, Integer> pulseMaps = new IdentityHashMap<>();
    /** The name of the template of the colours of the tileset of the map drawn, {@code 5-e} for example. */
    private final String stageColours;

    /**
     * Create the sheets, none loaded.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the stage.
     * @param textures The texture store of the renderer.
     * @param setup The picture of the map drawn.
     * @param tileset The tileset of the map drawn.
     */
    ActorSheets(Resources resources,
                ImageCache cache,
                SheetGroup group,
                TextureStore textures,
                PictureSetup setup,
                ResourceKey tileset)
    {
        super();

        stageColours = getColours(tileset);
        flashRegister = setup.parts().flash();
        this.textures = textures;
        registers = setup.tileRegisters().clone();
        parts = setup.parts();
        objectColours = getObjectMapping(registers, parts.palette(), parts.objects());
        this.cache = cache;
        this.group = group;
        loader = new SheetLoader(resources);
    }

    /**
     * Make the next missing piece of a sheet: the sheet itself, its picture in the colours of the stage, or its index
     * map. Each is one texture or index map given to the renderer at most.
     * 
     * @param key The key of the sheet.
     * @return {@code true} if a piece was made, {@code false} if the sheet is whole.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the sheet cannot be read.
     */
    boolean make(ResourceKey key)
    {
        final boolean made;
        if (!group.has(key))
        {
            loader.load(group, key);
            made = true;
        }
        else if (!sprites.containsKey(key))
        {
            getSprite(key);
            made = true;
        }
        else if (!indexMaps.containsKey(key))
        {
            getIndexMap(key, getSprite(key).getImage());
            made = true;
        }
        else
        {
            made = false;
        }
        return made;
    }

    /**
     * Get the sprite of a sheet, loaded the first time in the colours of the tileset, with its silhouette.
     * 
     * @param key The key of the sheet.
     * @return The sprite.
     */
    Sprite getSprite(ResourceKey key)
    {
        Sprite sprite = sprites.get(key);
        if (sprite == null)
        {
            final SpriteSheet sheet = group.has(key) ? group.get(key) : loader.load(group, key);
            final ColorMapping mapping = SheetTint.compose(sheet,
                                                           compose(getStageMapping(sheet, stageColours), objectColours),
                                                           parts.groups().enemies());
            if (mapping.isIdentity())
            {
                sprite = new Sprite(sheet);
            }
            else
            {
                final Image image = cache.bake(sheet.getImage(), ColorTransform.NONE.withMapping(mapping));
                baked.add(image);
                sprite = new Sprite(sheet, image);
            }
            sprites.put(key, sprite);
        }
        return sprite;
    }

    /**
     * Get the silhouette of the flash of a sheet: in the colour of the register of the flash, as the object is drawn.
     * 
     * @param key The key of the sheet.
     * @param bossColours The colours of the boss of this step, 12-bit words, {@code null} when the object does not
     *            take them.
     * @return The sprite.
     */
    Sprite getFlash(ResourceKey key, int[] bossColours)
    {
        final int colour = getFlashColour(flashRegister, registers, bossColours);
        return getSilhouette(key, parts.groups().enemies().apply(colour));
    }

    /**
     * Get the silhouette of a sheet in a colour, baked the first time.
     * 
     * @param key The key of the sheet.
     * @param colour The colour, {@code 0xRRGGBB}.
     * @return The sprite.
     */
    private Sprite getSilhouette(ResourceKey key, int colour)
    {
        getSprite(key);
        final Map<Integer, Sprite> coloured = flashes.computeIfAbsent(key, k -> new HashMap<>());
        return coloured.computeIfAbsent(Integer.valueOf(colour), c ->
        {
            final SpriteSheet sheet = group.get(key);
            final Image flash = cache.bake(sheet.getImage(), ColorTransform.NONE.withMask(colour, 1.0));
            baked.add(flash);
            return new Sprite(sheet, flash);
        });
    }

    /**
     * Get the sprite of a sheet in the colours of the tileset then of the boss of this frame, baked the first time.
     * 
     * @param key The key of the sheet.
     * @param bossKeys The colours 1 to 7 of the sheets of the boss part.
     * @param bossColours The colours of the boss of this frame.
     * @return The sprite.
     */
    Sprite getBossSprite(ResourceKey key, int[] bossKeys, int[] bossColours)
    {
        getSprite(key);
        final Coloured known = lastBoss.get(key);
        if (known != null && Arrays.equals(known.colours(), bossColours))
        {
            return known.sprite();
        }
        final Sprite sprite = findBossSprite(key, bossKeys, bossColours);
        lastBoss.put(key, new Coloured(bossColours.clone(), sprite));
        return sprite;
    }

    /**
     * Find the sprite of a sheet of the boss part in the colours of a frame, baked the first time.
     * 
     * @param key The key of the sheet.
     * @param bossKeys The colours 1 to 7 of the sheets of the boss part.
     * @param bossColours The colours of the boss of this frame.
     * @return The sprite.
     */
    private Sprite findBossSprite(ResourceKey key, int[] bossKeys, int[] bossColours)
    {
        final Map<List<Integer>, Sprite> coloured = bossSprites.computeIfAbsent(key, k -> new HashMap<>());
        final List<Integer> colours = Arrays.stream(bossColours).boxed().toList();
        return coloured.computeIfAbsent(colours, c ->
        {
            final SpriteSheet sheet = group.get(key);
            final ColorMapping mapping = SheetTint.compose(sheet,
                                                           compose(getStageMapping(sheet, stageColours),
                                                                   BossColours.getMapping(bossKeys, bossColours)),
                                                           parts.groups().enemies());
            final Image image = cache.bake(sheet.getImage(), ColorTransform.NONE.withMapping(mapping));
            baked.add(image);
            return new Sprite(sheet, image);
        });
    }

    /**
     * Get the sheet of a key, already loaded.
     * 
     * @param key The key of the sheet.
     * @return The sheet.
     */
    SpriteSheet getSheet(ResourceKey key)
    {
        return group.get(key);
    }

    /**
     * Get the index map of the silhouette of a sheet, created the first time: each pixel of the register of the flash.
     * A silhouette drawn with the line palette is never of a boss part, so a sheet has one silhouette here.
     * 
     * @param key The key of the sheet.
     * @param image The picture of the silhouette.
     * @return The handle of the index map, {@value Copper#FOREGROUND_COLORS} colours.
     */
    int getFlashMap(ResourceKey key, Image image)
    {
        final Integer known = flashMaps.get(key);
        if (known != null)
        {
            return known.intValue();
        }
        final int[] pixels = image.copyToBuffer().copyPixels();
        final int handle = textures.createIndexMap(image.getTextureX(),
                                                   image.getTextureY(),
                                                   image.getWidth(),
                                                   image.getHeight(),
                                                   Copper.FOREGROUND_COLORS,
                                                   getFlashSlots(pixels, flashRegister));
        flashMaps.put(key, Integer.valueOf(handle));
        return handle;
    }

    /**
     * Get the index map of the registers of a sheet, created the first time.
     * 
     * @param key The key of the sheet.
     * @param image The picture of the sheet.
     * @return The handle of the index map, {@value Copper#FOREGROUND_COLORS} colours.
     */
    int getIndexMap(ResourceKey key, Image image)
    {
        final Integer known = indexMaps.get(key);
        if (known != null)
        {
            return known.intValue();
        }
        final int[] pixels = getTilesetPixels(key);
        final int handle = textures.createIndexMap(image.getTextureX(),
                                                   image.getTextureY(),
                                                   image.getWidth(),
                                                   image.getHeight(),
                                                   Copper.FOREGROUND_COLORS,
                                                   getSlots(pixels, registers, parts.palette(), parts.objects()));
        indexMaps.put(key, Integer.valueOf(handle));
        return handle;
    }

    /**
     * Get the index map of a picture in the colours of a boss, created the first time: the pixels of the register of
     * the pulse of the theme, which the original writes every frame over the colour of the boss (camera-display.md,
     * "Order", {@code ShowColors}). The other ones are drawn as they are.
     * 
     * @param key The key of the sheet.
     * @param image The picture of the sheet in the colours of the boss.
     * @return The handle of the index map, {@value Copper#FOREGROUND_COLORS} colours, {@link CommandBuffer#NO_RASTER}
     *         for a theme without pulse or a sheet without such a pixel.
     */
    int getPulseMap(ResourceKey key, Image image)
    {
        if (parts.pulse() == null || pulseSlots.computeIfAbsent(key, this::createPulseSlots).length == 0)
        {
            return CommandBuffer.NO_RASTER;
        }
        final byte[] slots = pulseSlots.get(key);
        return pulseMaps.computeIfAbsent(image,
                                         i -> Integer.valueOf(textures.createIndexMap(i.getTextureX(),
                                                                                      i.getTextureY(),
                                                                                      i.getWidth(),
                                                                                      i.getHeight(),
                                                                                      Copper.FOREGROUND_COLORS,
                                                                                      slots)))
                        .intValue();
    }

    /**
     * Get the slots of the pixels of a sheet that have the register of the pulse of the theme.
     * 
     * @param key The key of the sheet.
     * @return The slots, by row, none for the other pixels; empty if the sheet has no such pixel.
     */
    private byte[] createPulseSlots(ResourceKey key)
    {
        final byte[] slots = getSlots(getTilesetPixels(key), registers, parts.palette(), parts.objects());
        final int register = parts.pulse().register();
        boolean found = false;
        for (int i = 0; i < slots.length; i++)
        {
            if (slots[i] == register)
            {
                found = true;
            }
            else
            {
                slots[i] = 0;
            }
        }
        return found ? slots : new byte[0];
    }

    /**
     * Get the pixels of a sheet in the colours of the tileset, before those of the objects alone.
     * 
     * @param key The key of the sheet.
     * @return The pixels, ARGB.
     */
    private int[] getTilesetPixels(ResourceKey key)
    {
        final SpriteSheet sheet = group.get(key);
        final int[] pixels = sheet.getImage().copyToBuffer().copyPixels();
        final ColorMapping mapping = getStageMapping(sheet, stageColours);
        if (!mapping.isIdentity())
        {
            for (int i = 0; i < pixels.length; i++)
            {
                pixels[i] = mapping.apply(pixels[i]);
            }
        }
        return pixels;
    }

    /**
     * Get the sheets loaded.
     * 
     * @return The keys of the sheets.
     */
    Set<ResourceKey> getLoaded()
    {
        return Collections.unmodifiableSet(sprites.keySet());
    }

    /**
     * Take the releases of what the drawing holds, one handle each: it is closed once all are run. The sheets stay in
     * their group.
     * 
     * @return The releases, to run on the runtime thread.
     */
    List<Runnable> takeReleases()
    {
        final List<Runnable> releases = new ArrayList<>();
        for (final Integer handle : indexMaps.values())
        {
            releases.add(() -> textures.release(handle.intValue()));
        }
        indexMaps.clear();
        for (final Integer handle : flashMaps.values())
        {
            releases.add(() -> textures.release(handle.intValue()));
        }
        flashMaps.clear();
        for (final Integer handle : pulseMaps.values())
        {
            releases.add(() -> textures.release(handle.intValue()));
        }
        pulseMaps.clear();
        flashes.clear();
        bossSprites.clear();
        lastBoss.clear();
        for (final Image image : baked)
        {
            if (!image.isReleased())
            {
                releases.add(image::release);
            }
        }
        baked.clear();
        return releases;
    }

    /**
     * Get the name of the template of the colours of a tileset: the name of its file without folder and extension, the
     * name of the theme of its palette ({@link PictureSetup#getTileRegisters(Resources, ResourceKey)}).
     * 
     * @param tileset The tileset, {@code worlds/world-5/tilesets/5-e.json} for example.
     * @return The name, {@code 5-e} for example.
     */
    static String getColours(ResourceKey tileset)
    {
        final String path = tileset.path();
        final String name = path.substring(path.lastIndexOf('/') + 1);
        final int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    /**
     * Get the colour of the silhouette of a flash: the colour register of the flash in the colours the boss writes for
     * an object of its set, else in the registers of the tiles.
     * 
     * @param register The colour register of the flash.
     * @param registers The registers of the tiles, {@code 0xRRGGBB}.
     * @param bossColours The colours of the boss of this step, 12-bit words, {@code null} when the object does not
     *            take them.
     * @return The colour, {@code 0xRRGGBB}.
     */
    static int getFlashColour(int register, int[] registers, int[] bossColours)
    {
        if (bossColours != null && register < bossColours.length)
        {
            return BossColours.toArgb(bossColours[register]) & RGB;
        }
        return register < registers.length ? registers[register] & RGB : RGB;
    }

    /**
     * Get the slots of the silhouette of a flash: the register of the flash for each pixel that is not transparent, so
     * it takes the colour of that register on its line ({@link #getSlots(int[], int[])}).
     * 
     * @param pixels The pixels, ARGB.
     * @param register The colour register of the flash.
     * @return The slots, by row.
     */
    static byte[] getFlashSlots(int[] pixels, int register)
    {
        final byte[] slots = new byte[pixels.length];
        final byte slot = (byte) Math.clamp(register, 0, Copper.FOREGROUND_COLORS);
        for (int i = 0; i < pixels.length; i++)
        {
            if (pixels[i] >>> StagePicture.ALPHA != 0)
            {
                slots[i] = slot;
            }
        }
        return slots;
    }

    /**
     * Get the mapping of the colours of a sheet drawn over a tileset: its template of the tileset, none if it has none.
     * 
     * @param sheet The sheet.
     * @param colours The name of the template of the tileset ({@link #getColours(ResourceKey)}).
     * @return The mapping, {@link ColorMapping#NONE} for the colours of the sheet.
     */
    static ColorMapping getStageMapping(SpriteSheet sheet, String colours)
    {
        return sheet.hasTemplate(colours) ? sheet.getTemplate(colours) : ColorMapping.NONE;
    }

    /**
     * Get the mapping of the registers that a theme shows in another colour on the objects than on the tiles.
     * 
     * @param registers The registers the tiles were drawn with, {@code 0xRRGGBB}.
     * @param palette The registers of the theme, {@code 0xRRGGBB}.
     * @param objects The registers of the theme for the objects, {@code 0xRRGGBB}.
     * @return The mapping of the colour of each such register, as the tileset has it, to its colour on the objects;
     *         {@link ColorMapping#NONE} when the objects have the colours of the tiles.
     */
    static ColorMapping getObjectMapping(int[] registers, int[] palette, int[] objects)
    {
        ColorMapping mapping = ColorMapping.NONE;
        for (int i = 0; i < registers.length; i++)
        {
            if (objects[i] != palette[i] && PictureSlots.lowest(registers, registers[i]) == i)
            {
                mapping = mapping.with(ThemeColor.OPAQUE | registers[i], ThemeColor.OPAQUE | objects[i]);
            }
        }
        return mapping;
    }

    /**
     * Get the slots of the pixels of a sheet whose theme shows some registers in another colour on the objects
     * ({@link #getSlots(int[], int[])}): none for the pixels of these registers, drawn as they are.
     * 
     * @param pixels The pixels in the colours of the tileset, ARGB.
     * @param registers The registers, {@code 0xRRGGBB}.
     * @param palette The registers of the theme, {@code 0xRRGGBB}.
     * @param objects The registers of the theme for the objects, {@code 0xRRGGBB}.
     * @return The slots, by row.
     */
    static byte[] getSlots(int[] pixels, int[] registers, int[] palette, int[] objects)
    {
        final byte[] slots = getSlots(pixels, registers);
        for (int i = 0; i < slots.length; i++)
        {
            if (objects[slots[i]] != palette[slots[i]])
            {
                slots[i] = 0;
            }
        }
        return slots;
    }

    /**
     * Get the mapping of a mapping then another: each colour takes the colour the second mapping gives to the colour
     * the first one gives it.
     * 
     * @param first The first mapping.
     * @param second The second mapping.
     * @return The mapping, each key once.
     */
    static ColorMapping compose(ColorMapping first, ColorMapping second)
    {
        ColorMapping mapping = ColorMapping.NONE;
        final Set<Integer> keys = new HashSet<>();
        for (int i = 0; i < first.size(); i++)
        {
            final int key = first.getKey(i);
            mapping = mapping.with(key, second.apply(first.getTarget(i)));
            keys.add(Integer.valueOf(key));
        }
        for (int i = 0; i < second.size(); i++)
        {
            final int key = second.getKey(i);
            if (keys.add(Integer.valueOf(key)))
            {
                mapping = mapping.with(key, second.getTarget(i));
            }
        }
        return mapping;
    }

    /**
     * Get the slots of the pixels of a sheet: the lowest register of their colour, 0 for a transparent pixel, a colour
     * of no register or the register 0 (drawn as it is).
     * 
     * @param pixels The pixels, ARGB.
     * @param registers The registers, {@code 0xRRGGBB}.
     * @return The slots, by row: the slot {@code r} takes the colour {@code r - 1} of the line palette of the tiles,
     *         the register {@code r}.
     */
    static byte[] getSlots(int[] pixels, int[] registers)
    {
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            if (pixels[i] >>> StagePicture.ALPHA != 0)
            {
                final int register = PictureSlots.lowest(registers, pixels[i] & StagePicture.RGB);
                slots[i] = (byte) Math.clamp(register, 0, Copper.FOREGROUND_COLORS);
            }
        }
        return slots;
    }

    /**
     * A sprite of the boss part in some colours.
     */
    private static final class Coloured
    {
        /** The colours of the boss, never changed. */
        private final int[] colours;
        /** The sprite. */
        private final Sprite sprite;

        /**
         * Create the pair.
         * 
         * @param colours The colours of the boss, never changed.
         * @param sprite The sprite.
         */
        Coloured(int[] colours, Sprite sprite)
        {
            super();
            this.colours = colours;
            this.sprite = sprite;
        }

        /**
         * Get the colours.
         * 
         * @return The colours of the boss, never changed.
         */
        int[] colours()
        {
            return colours;
        }

        /**
         * Get the sprite.
         * 
         * @return The sprite.
         */
        Sprite sprite()
        {
            return sprite;
        }
    }
}
