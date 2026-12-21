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

import com.b3dgs.lionengine.composition.ViewFrame;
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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Draws the actors of a play in the order of objects.md ("Draw order"), each the cell of its sheet that its animation
 * shows, its top left corner at its place moved by the offset of its frame, as a silhouette of one colour while it
 * flashes (requirement V6): the colour register of its world ({@link #getFlashRegister(ResourceKey)}). An actor with
 * a clip line ({@link Actor#getClip()}) shows only the lines of its picture above it. It changes nothing of the play;
 * call {@link #close()} at the end of the scene.
 * 
 * <p>
 * The objects are part of the playfield of the tiles in the original (camera-display.md, "Layers, from front to
 * back"): each pixel of a sheet is drawn with the register of its colour in the palette the tiles were drawn with, and
 * takes the colour of that register on its line of the screen, from the line palette of the tiles
 * ({@link StagePicture#getForegroundPalette()}): the gradation of the sky by bands, and under the surface the colours
 * of the water. A colour of no register is drawn as it is.
 * </p>
 * 
 * <p>
 * The silhouette of a flash takes the colour register of its world as the original sets it (objects.md, "Colour of
 * the hit flash"), with the colour of that register where the object is drawn: on its line of the line palette of the
 * tiles, else in the registers of the tiles, and for an object of the set of a boss part in the colours its boss
 * writes. The owner's recordings show it: pale pink EB9 in 1_e (colour 1 written by boss 1, video frames 997 to 1016),
 * pale grey-green 8B8 in 2_1 (colour 17, frames 1136 to 1142), grey-green 8A9 in 7_2 (colour 2, frames 5103 to 5127).
 * </p>
 * 
 * <p>
 * After the switch to a boss part, the objects of its set are drawn in the colours of its boss instead, as the body
 * ({@link BossColours}): the boss writes the registers 0 to 7 every frame, and the objects of the set of the boss use
 * these registers (docs/reference/specs/bosses.md, "Hardware"). An actor whose type file has {@value #BEHIND_TILES}
 * is drawn behind the tiles, after the body of the boss.
 * </p>
 * 
 * <p>
 * A set of objects can serve two stages of other colours ({@code 5_x}: the ride 5_1 and the airship 5_e; {@code 2_x}:
 * 2_1 and 2_2, docs/reference/formats/obj.md, "Colours of the pictures"). Its sheets have the colours of the first
 * stage, and a template named after each other stage ({@code 5-e}). The registers of a pixel are found among the
 * colours of the tileset of the map drawn, so a sheet that has the template named after that tileset is drawn in the
 * colours of the template, the boss colours applied after it: the airship (tileset 5-e) takes the template
 * {@code 5-e}, its registers then the colours of 5_e; 2-2 draws the tiles of 2-1, so its sheets keep the colours of
 * 2_1 and its registers give them the colours of 2_2.
 * </p>
 */
public final class ActorSprites implements AutoCloseable
{
    /** Colour register of the flash in the worlds of 3 planes (1, 4, 5) and of an unknown world. */
    static final int FLASH_THREE_PLANES = 1;
    /** Colour register of the flash in the worlds of 4 planes (3, 6, 7, 8). */
    static final int FLASH_FOUR_PLANES = 2;
    /** Colour register of the flash in the world of 6 planes (2). */
    static final int FLASH_SIX_PLANES = 17;
    /** Folder of a world in the key of a tileset. */
    private static final String WORLD = "worlds/world-";
    /** Colour register of the flash by world, from world 1 (objects.md, "Colour of the hit flash"). */
    private static final int[] FLASH_REGISTERS =
    {
        FLASH_THREE_PLANES,
        FLASH_SIX_PLANES,
        FLASH_FOUR_PLANES,
        FLASH_THREE_PLANES,
        FLASH_THREE_PLANES,
        FLASH_FOUR_PLANES,
        FLASH_FOUR_PLANES,
        FLASH_FOUR_PLANES
    };
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;
    /**
     * Name of the value of the type file of an actor drawn behind the tiles, on the layer of the body of the boss
     * ({@link StagePicture#LAYER_BACKGROUND}), {@code false} by default: the explosions of the death of boss 1 sink
     * with its body behind the ground (owner, 2026-12-21, a choice of the remake: the original draws them in front).
     */
    public static final String BEHIND_TILES = "behindTiles";

    /** The actors. */
    private final Actors actors;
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
    /** The colour register of the flash of the world. */
    private final int flashRegister;
    /** The images baked, released at the end. */
    private final List<Image> baked = new ArrayList<>();
    /** The actors to draw, grown when needed. */
    private long[] drawn = new long[0];
    /** The texture store of the renderer. */
    private final TextureStore textures;
    /** The registers the tiles were drawn with, {@code 0xRRGGBB}. */
    private final int[] registers;
    /** The index map of the registers of each sheet, created at its first drawing. */
    private final Map<ResourceKey, Integer> indexMaps = new HashMap<>();
    /** The colours of the boss of this frame. */
    private final int[] bossColours = new int[BossBody.COLOURS];
    /** The sprite of each sheet in each set of colours of the boss. */
    private final Map<ResourceKey, Map<List<Integer>, Sprite>> bossSprites = new HashMap<>();
    /** The kinds of the set of the boss part, empty until the switch. */
    private final Set<ActorKind> bossKinds = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The set of the boss part read into {@link #bossKinds}, {@code null} for none. */
    private ActorSet bossSet;
    /** The colours 1 to 7 of the sheets of the boss part, {@code null} when its boss is not drawn. */
    private int[] bossKeys;
    /** The name of the template of the colours of the tileset of the map drawn, {@code 5-e} for example. */
    private final String stageColours;

    /**
     * Load the sheets of the kinds of the stage.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @param actors The actors of the play.
     * @param roles The roles of the stage whose sheets are loaded at once.
     * @param textures The texture store of the renderer.
     * @param registers The registers the tiles were drawn with, {@code 0xRRGGBB}
     *            ({@link PictureSetup#tileRegisters()}).
     * @param tileset The tileset of the map drawn, whose name without extension is the template of the colours of
     *            {@code registers} ({@link #getColours(ResourceKey)}).
     * @throws com.b3dgs.lionengine.resources.ResourceException If a sheet cannot be read.
     */
    public ActorSprites(Resources resources,
                        ImageCache cache,
                        SheetGroup group,
                        Actors actors,
                        List<String> roles,
                        TextureStore textures,
                        int[] registers,
                        ResourceKey tileset)
    {
        super();

        this.actors = actors;
        stageColours = getColours(tileset);
        flashRegister = getFlashRegister(tileset);
        this.textures = textures;
        this.registers = registers.clone();
        this.cache = cache;
        this.group = group;
        loader = new SheetLoader(resources);
        final ActorSet set = actors.getSet();
        for (final ActorKind kind : set.getEnemies().values())
        {
            getSprite(kind.getSheet().key());
        }
        for (final String role : roles)
        {
            final ActorKind kind = set.getRole(role);
            if (kind != null)
            {
                getSprite(kind.getSheet().key());
            }
        }
    }

    /**
     * Get the name of the template of the colours of a tileset: the name of its file without folder and extension, the
     * name of the theme of its palette ({@link PictureSetup#getTileRegisters(Resources, ResourceKey)}).
     * 
     * @param tileset The tileset, {@code worlds/world-5/tilesets/5-e.json} for example.
     * @return The name, {@code 5-e} for example.
     */
    public static String getColours(ResourceKey tileset)
    {
        final String path = tileset.path();
        final String name = path.substring(path.lastIndexOf('/') + 1);
        final int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    /**
     * Get the colour register of the hit flash of the world of a tileset (objects.md, "Colour of the hit flash"): 1 in
     * the worlds of 3 planes (1, 4, 5), 2 in those of 4 planes (3, 6, 7, 8), 17 in world 2 (6 planes); 1 for a tileset
     * out of the worlds of the original.
     * 
     * @param tileset The tileset, {@code worlds/world-7/tilesets/7-2.json} for example.
     * @return The colour register, 0 to {@value com.b3dgs.lionheart.theme.ThemeColor#REGISTER_COUNT} - 1.
     */
    public static int getFlashRegister(ResourceKey tileset)
    {
        final String path = tileset.path();
        final int start = path.indexOf(WORLD);
        final int from = start + WORLD.length();
        int world = 0;
        if (start >= 0 && from < path.length() && Character.isDigit(path.charAt(from)))
        {
            world = Character.digit(path.charAt(from), Character.MAX_RADIX);
        }
        final boolean single = from + 1 >= path.length() || !Character.isDigit(path.charAt(from + 1));
        if (world >= 1 && world <= FLASH_REGISTERS.length && single)
        {
            return FLASH_REGISTERS[world - 1];
        }
        return FLASH_THREE_PLANES;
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
    public static int getFlashColour(int register, int[] registers, int[] bossColours)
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
    public static byte[] getFlashSlots(int[] pixels, int register)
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
    public static ColorMapping getStageMapping(SpriteSheet sheet, String colours)
    {
        return sheet.hasTemplate(colours) ? sheet.getTemplate(colours) : ColorMapping.NONE;
    }

    /**
     * Get the mapping of a mapping then another: each colour takes the colour the second mapping gives to the colour
     * the first one gives it.
     * 
     * @param first The first mapping.
     * @param second The second mapping.
     * @return The mapping, each key once.
     */
    public static ColorMapping compose(ColorMapping first, ColorMapping second)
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
     * Get the sprite of a sheet, loaded the first time in the colours of the tileset, with its silhouette.
     * 
     * @param key The key of the sheet.
     * @return The sprite.
     */
    private Sprite getSprite(ResourceKey key)
    {
        Sprite sprite = sprites.get(key);
        if (sprite == null)
        {
            final SpriteSheet sheet = group.has(key) ? group.get(key) : loader.load(group, key);
            final ColorMapping mapping = getStageMapping(sheet, stageColours);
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
     * Get the silhouette of a sheet in a colour, baked the first time.
     * 
     * @param key The key of the sheet.
     * @param colour The colour, {@code 0xRRGGBB}.
     * @return The sprite.
     */
    private Sprite getFlash(ResourceKey key, int colour)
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
     * Get the index map of the silhouette of a sheet, created the first time: each pixel of the register of the flash.
     * A silhouette drawn with the line palette is never of a boss part, so a sheet has one silhouette here.
     * 
     * @param key The key of the sheet.
     * @param image The picture of the silhouette.
     * @return The handle of the index map, {@value Copper#FOREGROUND_COLORS} colours.
     */
    private int getFlashMap(ResourceKey key, Image image)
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
    private int getIndexMap(ResourceKey key, Image image)
    {
        final Integer known = indexMaps.get(key);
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
                                                   getSlots(pixels, registers));
        indexMaps.put(key, Integer.valueOf(handle));
        return handle;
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
    public static byte[] getSlots(int[] pixels, int[] registers)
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
     * Draw the actors seen in a view, with the colours of the registers of their lines.
     * 
     * @param commands The buffer of the view.
     * @param frame The frame of the view.
     * @param view The view of the player.
     * @param layer The layer of the commands.
     * @param palette The line palette of the tiles of the view ({@link StagePicture#getForegroundPalette()}),
     *            {@link CommandBuffer#NO_RASTER} to draw the sheets as they are.
     */
    public void render(CommandBuffer commands, ViewFrame frame, PlayerView view, int layer, int palette)
    {
        if (drawn.length < actors.getCount())
        {
            drawn = new long[actors.getCount() * 2];
        }
        final int count = actors.copyDrawn(drawn);
        final double alpha = frame.getAlpha();
        updateBoss();
        for (int i = 0; i < count; i++)
        {
            final long id = drawn[i];
            final Actor actor = actors.get(id);
            final int cell = actor.getAnimation().getFrame();
            final ActorKind kind = actor.getKind();
            if (cell >= 0 && kind != null)
            {
                renderActor(commands, view, alpha, id, cell, layer, palette);
            }
        }
    }

    /**
     * Draw an actor seen in a view.
     * 
     * @param commands The buffer of the view.
     * @param view The view of the player.
     * @param alpha The part of a step elapsed since the last step.
     * @param id The actor.
     * @param cell The cell of its sheet.
     * @param layer The layer of the commands.
     * @param palette The line palette of the tiles of the view, {@link CommandBuffer#NO_RASTER} for none.
     */
    private void renderActor(CommandBuffer commands,
                             PlayerView view,
                             double alpha,
                             long id,
                             int cell,
                             int layer,
                             int palette)
    {
        final Actor actor = actors.get(id);
        final ResourceKey key = actor.getKind().getSheet().key();
        final boolean boss = isBossColoured(actor.getKind());
        final boolean flash = actor.isFlashShown();
        final Sprite shown;
        if (flash)
        {
            shown = getFlash(key, getFlashColour(flashRegister, registers, boss ? bossColours : null));
        }
        else
        {
            shown = boss ? getBossSprite(key) : getSprite(key);
        }
        if (cell >= shown.getFrameCount())
        {
            return;
        }
        final int before = commands.size();
        final int shownLayer = getLayer(actor.getKind(), layer);
        final Transformable place = actors.getTransformable(id);
        final double x = view.getScreenX(place, alpha) + view.getGuardLeft() + Scale.toPixels(actor.getOffsetX());
        final double y = view.getScreenY(place, alpha) - Scale.toPixels(actor.getOffsetY());
        final long left = Math.round(x);
        final long top = Math.round(y);
        final double clip = actor.getClip();
        if (Double.isInfinite(clip))
        {
            shown.setFrame(cell);
            shown.setLayer(shownLayer);
            shown.render(commands, (double) left, (double) top);
        }
        else
        {
            final long line = Math.round(view.getScreenY(clip, alpha));
            final SpriteSheet sheet = group.get(key);
            final int rows = getShownRows(top, line, sheet.getCellHeight(cell));
            renderClipped(commands, shown, sheet, cell, shownLayer, left, top, rows);
        }
        if (palette != CommandBuffer.NO_RASTER && !boss && commands.size() == before + 1)
        {
            final int map = flash ? getFlashMap(key, shown.getImage()) : getIndexMap(key, shown.getImage());
            commands.raster(map, palette);
        }
    }

    /**
     * Get the layer of the picture of an actor: the layer of the body of the boss behind the tiles
     * ({@link StagePicture#LAYER_BACKGROUND}) when its type file has {@value #BEHIND_TILES}, else the layer of the
     * objects.
     * 
     * @param kind The kind of the actor.
     * @param layer The layer of the objects.
     * @return The layer of its picture.
     */
    static int getLayer(ActorKind kind, int layer)
    {
        return kind.getBoolean(BEHIND_TILES, false) ? StagePicture.LAYER_BACKGROUND : layer;
    }

    /**
     * Read the colours of the boss of this frame, if the switch to the boss part is done, its boss has a body and it
     * writes its colours in this frame ({@link BossBody#hasColours()}).
     */
    private void updateBoss()
    {
        final BossPart part = BossPart.get(actors);
        final ActorSet set = part.getSet();
        if (set != bossSet)
        {
            bossSet = set;
            bossKinds.clear();
            if (set != null)
            {
                bossKinds.addAll(set.getEnemies().values());
            }
        }
        bossKeys = null;
        final long id = part.getBoss();
        if (set != null && actors.exists(id) && actors.get(id).getBehaviour() instanceof final BossBody body)
        {
            final int[] keys = actors.get(id).getKind().getInts(BossBody.PALETTE);
            if (keys.length > 0 && body.hasColours())
            {
                body.getColours(bossColours);
                bossKeys = keys;
            }
        }
    }

    /**
     * Tell if an actor of a kind is drawn in the colours of the boss of this frame.
     * 
     * @param kind The kind of the actor.
     * @return {@code true} for a kind of the set of the boss part while its boss is drawn.
     */
    private boolean isBossColoured(ActorKind kind)
    {
        return bossKeys != null && bossKinds.contains(kind);
    }

    /**
     * Get the sprite of a sheet in the colours of the tileset then of the boss of this frame, baked the first time.
     * 
     * @param key The key of the sheet.
     * @return The sprite.
     */
    private Sprite getBossSprite(ResourceKey key)
    {
        getSprite(key);
        final Map<List<Integer>, Sprite> coloured = bossSprites.computeIfAbsent(key, k -> new HashMap<>());
        final List<Integer> colours = Arrays.stream(bossColours).boxed().toList();
        return coloured.computeIfAbsent(colours, c ->
        {
            final SpriteSheet sheet = group.get(key);
            final ColorMapping mapping = compose(getStageMapping(sheet, stageColours),
                                                 BossColours.getMapping(bossKeys, bossColours));
            final Image image = cache.bake(sheet.getImage(), ColorTransform.NONE.withMapping(mapping));
            baked.add(image);
            return new Sprite(sheet, image);
        });
    }

    /**
     * Get the number of lines of a picture shown above a clip line.
     * 
     * @param top The top of the picture, pixels from the top of the view.
     * @param line The clip line, pixels from the top of the view: the first line not shown.
     * @param height The height of the picture, pixels.
     * @return The lines shown from its top, 0 to its height.
     */
    static int getShownRows(long top, long line, int height)
    {
        return (int) Math.clamp(line - top, 0L, height);
    }

    /**
     * Draw the top lines of a cell of a sheet, its top left corner at a place: the sheets of the actors have their
     * pivot at the top left corner of a cell, the place of the original.
     * 
     * @param commands The buffer of the view.
     * @param shown The sprite of the sheet, its picture or its silhouette.
     * @param sheet The sheet.
     * @param cell The cell.
     * @param layer The layer of the commands.
     * @param left The left, pixels.
     * @param top The top, pixels.
     * @param rows The lines shown from the top of the cell.
     */
    private static void renderClipped(CommandBuffer commands,
                                      Sprite shown,
                                      SpriteSheet sheet,
                                      int cell,
                                      int layer,
                                      long left,
                                      long top,
                                      int rows)
    {
        if (rows == sheet.getCellHeight(cell))
        {
            shown.setFrame(cell);
            shown.setLayer(layer);
            shown.render(commands, (double) left, (double) top);
        }
        else if (rows > 0)
        {
            final Image image = shown.getImage();
            commands.add(image.getTexture(),
                         image.getTextureX() + sheet.getCellX(cell),
                         image.getTextureY() + sheet.getCellY(cell),
                         sheet.getCellWidth(cell),
                         rows)
                    .pivot(0.0F, 0.0F)
                    .position((float) left, (float) top)
                    .layer(layer);
        }
    }

    @Override
    public void close()
    {
        for (final Integer handle : indexMaps.values())
        {
            textures.release(handle.intValue());
        }
        indexMaps.clear();
        for (final Integer handle : flashMaps.values())
        {
            textures.release(handle.intValue());
        }
        flashMaps.clear();
        flashes.clear();
        bossSprites.clear();
        for (final Image image : baked)
        {
            if (!image.isReleased())
            {
                image.release();
            }
        }
        baked.clear();
    }
}
