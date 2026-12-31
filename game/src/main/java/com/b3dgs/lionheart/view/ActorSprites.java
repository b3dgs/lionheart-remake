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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.b3dgs.lionengine.composition.view.ViewFrame;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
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
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Draws the actors of a play in the order of objects.md ("Draw order"), each the cell of its sheet that its animation
 * shows, its top left corner at its place moved by the offset of its frame, as a silhouette of one colour while it
 * flashes (requirement V6): the colour register its theme names ({@link com.b3dgs.lionheart.theme.ThemeFile#flash()}).
 * An actor with a clip line ({@link Actor#getClip()}) shows only the lines of its picture above it. It changes nothing
 * of the play; call {@link #close()} at the end of the scene.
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
 * The silhouette of a flash takes the colour register of its theme as the original sets it (objects.md, "Colour of
 * the hit flash"), with the colour of that register where the object is drawn: on its line of the line palette of the
 * tiles, else in the registers of the tiles, and for an object of the set of a boss part in the colours its boss
 * writes. The owner's recordings show it: pale pink EB9 in 1_e (colour 1 written by boss 1, video frames 997 to 1016),
 * pale grey-green 8B8 in 2_1 (colour 17, frames 1136 to 1142), grey-green 8A9 in 7_2 (colour 2, frames 5103 to 5127).
 * </p>
 * 
 * <p>
 * After the switch to a boss part, the objects of its set are drawn in the colours of its boss instead, as the body
 * ({@link BossColours}): the boss writes the registers 0 to 7 every frame, and the objects of the set of the boss use
 * these registers (docs/reference/specs/bosses.md, "Hardware"). The register of the pulse of the theme
 * ({@link com.b3dgs.lionheart.theme.ThemePulse}) alone keeps the colour of its line: the original writes it every frame
 * after the boss. An actor whose type file has {@value #BEHIND_TILES}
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
 * 
 * <p>
 * A theme can shift the colours of its registers, and show some of them in another colour on the objects than on the
 * tiles ({@link ThemeParts#objects()}, the third cave, docs/remake/third-cave.md): the
 * pixels of such a register take its colour of the objects at the loading, and no slot of the line palette
 * ({@link ActorSheets#getObjectMapping(int[], int[], int[])}).
 * </p>
 */
public final class ActorSprites implements AutoCloseable
{
    /**
     * Name of the value of the type file of an actor drawn behind the tiles, on the layer of the body of the boss
     * ({@link StagePicture#LAYER_BACKGROUND}), {@code false} by default: the explosions of the death of boss 1 sink
     * with its body behind the ground (owner, 2026-12-21, a choice of the remake: the original draws them in front).
     */
    public static final String BEHIND_TILES = "behindTiles";

    /** The opacity of the pictures out of the window of the logic. */
    private final EdgeFade edges = new EdgeFade();
    /** The sheets of the actors, as they are drawn. */
    private final ActorSheets sheets;
    /** The actors. */
    private final Actors actors;
    /** The actors to draw, grown when needed. */
    private long[] drawn = new long[0];
    /** The kinds of the boss part that do not hover, empty until the switch. */
    private Set<ActorKind> still = Set.of();
    /** The lines the actors are drawn higher than their place. */
    private int lift;
    /** The colours of the boss of this frame. */
    private final int[] bossColours = new int[BossBody.COLOURS];
    /** The kinds of the set of the boss part, empty until the switch. */
    private final Set<ActorKind> bossKinds = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The set of the boss part read into {@link #bossKinds}, {@code null} for none. */
    private ActorSet bossSet;
    /** The colours 1 to 7 of the sheets of the boss part, {@code null} when its boss is not drawn. */
    private int[] bossKeys;
    /** The colours of the boss in the view of each player, {@code null} until they are drawn. */
    private final BossPalette[] bossPalettes;
    /** The texture store of the renderer. */
    private final TextureStore textures;

    /**
     * Load the sheets of the kinds of the stage.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @param actors The actors of the play.
     * @param roles The roles of the stage whose sheets are loaded at once.
     * @param textures The texture store of the renderer.
     * @param setup The picture of the map drawn: the registers its tiles were drawn with
     *            ({@link PictureSetup#tileRegisters()}) and the register of the flash of its theme.
     * @param tileset The tileset of the map drawn, whose name without extension is the template of the colours of
     *            the registers ({@link ActorSheets#getColours(ResourceKey)}).
     * @throws com.b3dgs.lionengine.resources.ResourceException If a sheet cannot be read.
     */
    public ActorSprites(Resources resources,
                        ImageCache cache,
                        SheetGroup group,
                        Actors actors,
                        List<String> roles,
                        TextureStore textures,
                        PictureSetup setup,
                        ResourceKey tileset)
    {
        this(resources, cache, group, actors, textures, setup, tileset);

        getSheets(actors.getSet(), roles).forEach(sheets::getSprite);
    }

    /**
     * Create the drawing without a sheet: {@link #make(ResourceKey)} loads them, for the actors of a stage loaded
     * during the play of another one.
     * 
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the stage.
     * @param actors The actors of the play.
     * @param textures The texture store of the renderer.
     * @param setup The picture of the map drawn.
     * @param tileset The tileset of the map drawn.
     */
    public ActorSprites(Resources resources,
                        ImageCache cache,
                        SheetGroup group,
                        Actors actors,
                        TextureStore textures,
                        PictureSetup setup,
                        ResourceKey tileset)
    {
        super();

        this.actors = actors;
        this.textures = textures;
        bossPalettes = new BossPalette[actors.getSimulation().getPlayerCount()];
        sheets = new ActorSheets(resources, cache, group, textures, setup, tileset);
    }

    /**
     * Get the sheets of the kinds of a stage.
     * 
     * @param set The kinds.
     * @param roles The roles whose sheets are wanted, with those of every enemy.
     * @return The keys of the sheets, each once, in the order they are loaded.
     */
    public static Set<ResourceKey> getSheets(ActorSet set, Iterable<String> roles)
    {
        final Set<ResourceKey> keys = new LinkedHashSet<>();
        for (final ActorKind kind : set.getEnemies().values())
        {
            keys.add(kind.getSheet().key());
        }
        for (final String role : roles)
        {
            final ActorKind kind = set.getRole(role);
            if (kind != null)
            {
                keys.add(kind.getSheet().key());
            }
        }
        return keys;
    }

    /**
     * Make the next missing piece of a sheet: the sheet itself, its picture in the colours of the stage, or its index
     * map. Each is one texture or index map given to the renderer at most.
     * 
     * @param key The key of the sheet.
     * @return {@code true} if a piece was made, {@code false} if the sheet is whole.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the sheet cannot be read.
     */
    public boolean make(ResourceKey key)
    {
        return sheets.make(key);
    }

    /**
     * Make all that the drawing of the actors of a boss part needs, before it: the sheets of its kinds, their colours
     * of the stage, and those of the boss.
     * 
     * @param set The kinds of the boss part.
     * @param roles The roles of the kinds created by others.
     * @param views The views drawn.
     * @param lines The height of the logical frame.
     */
    public void prepare(ActorSet set, Iterable<String> roles, Iterable<PlayerView> views, int lines)
    {
        for (final ResourceKey key : getSheets(set, roles))
        {
            boolean made = true;
            while (made)
            {
                made = sheets.make(key);
            }
        }
        final int[] keys = findColours(set);
        if (keys.length > 0)
        {
            for (final ActorKind kind : set.getEnemies().values())
            {
                final ResourceKey key = kind.getSheet().key();
                final Image image = sheets.getSprite(key).getImage();
                sheets.getBossMap(key, image, keys);
                sheets.getBossFlashMap(key, image);
            }
            views.forEach(view -> makePalette(view, lines));
        }
    }

    /**
     * Find the colours of the boss of a boss part.
     * 
     * @param set The kinds of the boss part.
     * @return Its colours 1 to 7 in the sheets, empty for a boss without colours of its own.
     */
    private static int[] findColours(ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            final int[] keys = kind.getInts(BossBody.PALETTE);
            if (keys.length > 0)
            {
                return keys;
            }
        }
        return new int[0];
    }

    /**
     * Set the lines the actors are drawn higher than their place, from the next frame, those of the hover excepted
     * ({@link Hover#getStill(ActorSet)}).
     * 
     * @param lines The lines, 0 at rest.
     */
    public void setLift(int lines)
    {
        lift = lines;
    }

    /**
     * Make the line palette of the colours of the boss of a view, before it is drawn.
     * 
     * @param view The view of the player.
     * @param lines The height of the logical frame.
     */
    private void makePalette(PlayerView view, int lines)
    {
        if (bossPalettes[view.getPlayer()] == null)
        {
            bossPalettes[view.getPlayer()] = new BossPalette(textures, lines);
        }
    }

    /**
     * Read the colours the boss writes in this frame for a view, before its body and the actors are drawn.
     * 
     * @param view The view of the player.
     * @param objects The colours of the registers of the objects of the view, by line of the frame
     *            ({@link StagePicture#getObjectsTable()}).
     * @return The line palette of the colours of the boss, {@link CommandBuffer#NO_RASTER} when it writes none.
     */
    public int updateBoss(PlayerView view, int[] objects)
    {
        updateBoss();
        if (bossKeys == null)
        {
            return CommandBuffer.NO_RASTER;
        }
        final int player = view.getPlayer();
        makePalette(view, objects.length / Copper.FOREGROUND_COLORS);
        sheets.update(bossPalettes[player], bossColours, objects);
        return bossPalettes[player].getHandle();
    }

    /**
     * Draw the actors seen in a view, with the colours of the registers of their lines.
     * 
     * @param commands The buffer of the view.
     * @param frame The frame of the view.
     * @param view The view of the player.
     * @param layer The layer of the commands.
     * @param palette The line palette of the objects of the view ({@link StagePicture#getObjectsPalette()}).
     * @param bossPalette The line palette of the colours of the boss ({@link #updateBoss(PlayerView, int[])}).
     */
    public void render(CommandBuffer commands,
                       ViewFrame frame,
                       PlayerView view,
                       int layer,
                       int palette,
                       int bossPalette)
    {
        if (drawn.length < actors.getCount())
        {
            drawn = new long[actors.getCount() * 2];
        }
        final int count = actors.copyDrawn(drawn);
        final double alpha = frame.getAlpha();
        edges.place(actors.getSimulation().getWindow(view.getPlayer()), view);
        for (int i = 0; i < count; i++)
        {
            final long id = drawn[i];
            final Actor actor = actors.get(id);
            final int cell = actor.getAnimation().getFrame();
            final ActorKind kind = actor.getKind();
            if (cell >= 0 && kind != null)
            {
                renderActor(commands,
                            view,
                            alpha,
                            id,
                            cell,
                            layer,
                            isBossColoured(kind) ? bossPalette : palette);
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
     * @param palette The line palette of its colours: of the boss for an actor of its set, else of the objects.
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
        final Sprite shown = sheets.getSprite(key);
        if (cell >= shown.getFrameCount())
        {
            return;
        }
        final int before = commands.size();
        final int shownLayer = getLayer(actor.getKind(), layer);
        final Transformable place = actors.getTransformable(id);
        final double x = view.getScreenX(place, alpha) + view.getGuardLeft() + Scale.toPixels(actor.getOffsetX());
        final int lifted = still.contains(actor.getKind()) ? 0 : lift;
        final double y = view.getScreenY(place, alpha) - Scale.toPixels(actor.getOffsetY()) - lifted;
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
            final long line = Math.round(view.getScreenY(clip, alpha)) - lifted;
            final SpriteSheet sheet = sheets.getSheet(key);
            final int rows = getShownRows(top, line, sheet.getCellHeight(cell));
            renderClipped(commands, shown, sheet, cell, shownLayer, left, top, rows);
        }
        final int map = raster(commands, actor, shown.getImage(), commands.size() == before + 1, palette);
        if (commands.size() > before)
        {
            fade(commands, sheets.getSheet(key), cell, left, top);
        }
        if (Double.isInfinite(clip))
        {
            WideBeam.render(commands,
                            actor.getBehaviour(),
                            view,
                            shown,
                            sheets.getSheet(key),
                            cell,
                            left,
                            top,
                            map,
                            palette);
        }
    }

    /**
     * Give the picture just drawn its opacity: whole in the window of the logic ({@link EdgeFade}).
     * 
     * @param commands The buffer of the view.
     * @param sheet Its sheet.
     * @param cell Its cell.
     * @param left Its left, pixels.
     * @param top Its top, pixels.
     */
    private void fade(CommandBuffer commands, SpriteSheet sheet, int cell, long left, long top)
    {
        if (edges.isWide())
        {
            commands.alpha(edges.getOpacity((double) left,
                                            (double) top,
                                            sheet.getCellWidth(cell),
                                            sheet.getCellHeight(cell)));
        }
    }

    /**
     * Give the picture of an actor drawn alone the colours of its line palette.
     * 
     * @param commands The buffer of the view.
     * @param actor The actor.
     * @param image The picture of its sheet.
     * @param drawn {@code true} when its picture is the last command alone.
     * @param palette The line palette of its colours.
     * @return The index map given, {@link CommandBuffer#NO_RASTER} for none.
     */
    private int raster(CommandBuffer commands, Actor actor, Image image, boolean drawn, int palette)
    {
        if (!drawn)
        {
            return CommandBuffer.NO_RASTER;
        }
        final int map = getMap(actor, image);
        commands.raster(map, palette);
        return map;
    }

    /**
     * Get the index map of the picture of an actor: of its silhouette while it flashes.
     * 
     * @param actor The actor.
     * @param image The picture of its sheet.
     * @return The index map.
     */
    private int getMap(Actor actor, Image image)
    {
        final ResourceKey key = actor.getKind().getSheet().key();
        final int map;
        if (isBossColoured(actor.getKind()))
        {
            map = actor.isFlashShown() ? sheets.getBossFlashMap(key, image) : sheets.getBossMap(key, image, bossKeys);
        }
        else
        {
            map = actor.isFlashShown() ? sheets.getFlashMap(key, image) : sheets.getIndexMap(key, image);
        }
        return map;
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
            still = set == null ? Set.of() : Hover.getStill(set);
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
     * @param shown The sprite of the sheet.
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
            final Image origin = sheet.getImage();
            shown.getImage()
                 .draw(commands,
                       sheet.getCellX(cell) - origin.getTextureX(),
                       sheet.getCellY(cell) - origin.getTextureY(),
                       sheet.getCellWidth(cell),
                       rows)
                 .position((float) left, (float) top)
                 .layer(layer);
        }
    }

    /**
     * Get the sheets loaded.
     * 
     * @return The keys of the sheets.
     */
    public Set<ResourceKey> getLoaded()
    {
        return sheets.getLoaded();
    }

    /**
     * Take the releases of what the drawing holds, one handle each: it is closed once all are run. The sheets stay in
     * their group.
     * 
     * @return The releases, to run on the runtime thread.
     */
    public List<Runnable> takeReleases()
    {
        final List<Runnable> releases = sheets.takeReleases();
        for (int player = 0; player < bossPalettes.length; player++)
        {
            if (bossPalettes[player] != null)
            {
                releases.add(bossPalettes[player]::close);
                bossPalettes[player] = null;
            }
        }
        return releases;
    }

    @Override
    public void close()
    {
        takeReleases().forEach(Runnable::run);
    }
}
