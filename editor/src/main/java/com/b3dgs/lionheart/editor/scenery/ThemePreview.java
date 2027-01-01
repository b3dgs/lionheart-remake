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
package com.b3dgs.lionheart.editor.scenery;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.editor.ViewScene;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.PictureHook;
import com.b3dgs.lionheart.view.PictureOptions;
import com.b3dgs.lionheart.view.PictureSetup;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The live view of a theme: the picture of a stage in it, drawn by the code of the game, without the objects. The
 * place of the camera is the one of the {@link ThemeLook}, so that it stays when the theme changes.
 */
// CHECKSTYLE OFF: ClassFanOutComplexity|ClassDataAbstractionCoupling
public final class ThemePreview implements ViewScene
// CHECKSTYLE ON: ClassFanOutComplexity|ClassDataAbstractionCoupling
{
    /** The stage that shows a theme no stage is named as. */
    static final ResourceKey DEFAULT = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** End of the name of a theme file. */
    private static final String JSON = ".json";
    /** Folder of the themes of a world. */
    private static final String THEMES = "/theme/";
    /** Pixels the camera goes along the map in a second. */
    private static final double SPEED = 60.0;

    /** The theme. */
    private final ThemeParts parts;
    /** The folder of its pictures. */
    private final String folder;
    /** The key of its file. */
    private final ResourceKey theme;
    /** Where to look. */
    private final ThemeLook look;
    /** The resources. */
    private final Resources resources;
    /** The textures. */
    private final TextureStore textures;
    /** The size of the view. */
    private final ViewSize size;
    /** What is shown. */
    private Shown shown;
    /** The stage asked for, shown or refused. */
    private ResourceKey asked;
    /** The way of the camera, 1 to the right. */
    private double way = 1.0;

    /**
     * Create the view.
     * 
     * @param key The key of the theme file.
     * @param parts The theme.
     * @param resources The resources.
     * @param textures The textures.
     * @param size The size of the view.
     */
    public ThemePreview(ResourceKey key, ThemeParts parts, Resources resources, TextureStore textures, ViewSize size)
    {
        super();
        theme = key;
        this.parts = parts;
        folder = key.path().substring(0, key.path().lastIndexOf('/') + 1);
        look = ThemeLook.of(key);
        this.resources = resources;
        this.textures = textures;
        this.size = size;
        asked = getStage();
        shown = open(asked);
    }

    /**
     * Get the stage to show.
     * 
     * @return The key of its file.
     */
    private ResourceKey getStage()
    {
        final ResourceKey usual = look.getUsual() == null ? find(resources, theme) : look.getUsual();
        return look.getStage() == null ? usual : look.getStage();
    }

    /**
     * Find the stage of a theme by its name, {@code d-1} for {@code d-1-dusk}.
     * 
     * @param resources The resources.
     * @param theme The key of the theme file.
     * @return The key of the stage file, the one of the first stage if none has its name.
     */
    static ResourceKey find(Resources resources, ResourceKey theme)
    {
        final ResourceKey found = findNamed(resources, theme);
        return found == null ? DEFAULT : found;
    }

    /**
     * Find the stage that has the name of a theme.
     * 
     * @param resources The resources.
     * @param theme The key of the theme file.
     * @return The key of the stage file, {@code null} for none.
     */
    static ResourceKey findNamed(Resources resources, ResourceKey theme)
    {
        final String path = theme.path();
        final int at = path.lastIndexOf(THEMES);
        ResourceKey found = null;
        if (at > 0)
        {
            String name = path.substring(at + THEMES.length()).replace(JSON, "");
            while (found == null && !name.isEmpty())
            {
                final ResourceKey key = new ResourceKey(path.substring(0, at) + "/levels/" + name + "/stage.json");
                found = resources.exists(key) ? key : null;
                name = name.substring(0, Math.max(0, name.lastIndexOf('-')));
            }
        }
        return found;
    }

    /**
     * Show the stage asked for, or keep the one shown if it cannot be opened.
     */
    private void change()
    {
        asked = getStage();
        try
        {
            final Shown next = open(asked);
            shown.close();
            shown = next;
        }
        catch (final DefinitionException | ResourceException exception)
        {
            System.getLogger(ThemePreview.class.getName())
                  .log(System.Logger.Level.WARNING, "Stage not shown: " + asked, exception);
        }
    }

    /**
     * Open a stage in the theme.
     * 
     * @param key The key of the stage file.
     * @return What is shown.
     */
    private Shown open(ResourceKey key)
    {
        final StageFile file = StageFile.load(resources, key);
        final Level level = new LevelLoader(resources).load(file.level());
        final ImageCache images = new ImageCache(resources, textures);
        final SheetGroup sheets = new SheetGroup(images);
        final LevelMaps maps = LevelMaps.create(level, sheets, resources);
        final TileMap map = maps.getLayers().getMaps().get(0);
        final int width = map.getWidth() * map.getTileWidth();
        final int height = map.getHeight() * map.getTileHeight();
        final PlayerView view = new PlayerView(0, size);
        final StageCamera camera = new StageCamera(width, height);
        int line = 0;
        ResourceKey tileset = null;
        for (final LevelLayer layer : level.layers())
        {
            if (tileset == null && layer instanceof final TileLayer tiles)
            {
                tileset = tiles.tileset();
            }
            if (layer instanceof final ObjectLayer objects && !objects.entries().isEmpty())
            {
                final LevelEntry start = objects.entries().get(0);
                line = height - (int) Math.round(start.y() * map.getTileHeight());
                camera.startAtHero((int) Math.round(start.x() * map.getTileWidth()), line);
            }
        }
        if (look.getAcross() < 0.0)
        {
            look.setPlace(camera.getScreenX() / (double) getWidth(width),
                          1.0 - camera.getScreenY() / (double) getHeight(height));
        }
        final int[] registers = PictureSetup.getTileRegisters(resources, tileset);
        final StagePicture picture = new StagePicture(new PictureSetup(parts,
                                                                       folder,
                                                                       map,
                                                                       registers,
                                                                       StageCamera.HERO_CENTER),
                                                      view,
                                                      camera,
                                                      size.height(),
                                                      images,
                                                      textures,
                                                      PictureOptions.DEFAULT);
        return new Shown(view, camera, picture, sheets, width, height);
    }

    /**
     * Get the columns the camera can go.
     * 
     * @param width The width of the map, pixels.
     * @return The columns, one at least.
     */
    private static int getWidth(int width)
    {
        return Math.max(1, width - StageCamera.RIGHT);
    }

    /**
     * Get the lines the camera can go.
     * 
     * @param height The height of the map, pixels.
     * @return The lines, one at least.
     */
    private static int getHeight(int height)
    {
        return Math.max(1, height - StageCamera.BOTTOM);
    }

    @Override
    public void update(double stepSeconds)
    {
        if (!asked.equals(getStage()))
        {
            change();
        }
        if (look.isMoving())
        {
            final double x = look.getAcross() + way * SPEED * stepSeconds / getWidth(shown.width);
            if (x <= 0.0 || x >= 1.0)
            {
                way = x <= 0.0 ? 1.0 : -1.0;
            }
            look.setPlace(x, look.getHeight());
        }
        shown.picture.step();
    }

    @Override
    public void render(CommandBuffer buffer, double alpha)
    {
        shown.camera.start((int) Math.round(look.getAcross() * getWidth(shown.width)),
                           (int) Math.round((1.0 - look.getHeight()) * getHeight(shown.height)));
        shown.camera.snap(shown.view, parts.hasTwoPlayfields() ? StageCamera.MARGIN_TWO : StageCamera.MARGIN_ONE);
        shown.view.getView()
                  .render(buffer,
                          1.0,
                          (commands, frame) -> shown.picture.render(commands, frame, PictureHook.NONE));
    }

    @Override
    public void close()
    {
        shown.close();
    }

    /**
     * A stage shown.
     * 
     * @param view The view.
     * @param camera The camera.
     * @param picture The picture.
     * @param sheets The sheets of the map.
     * @param width The width of the map, pixels.
     * @param height The height of the map, pixels.
     */
    private record Shown(PlayerView view,
                         StageCamera camera,
                         StagePicture picture,
                         SheetGroup sheets,
                         int width,
                         int height)
    {
        /**
         * Release the pictures.
         */
        void close()
        {
            picture.close();
            sheets.release();
        }
    }
}
