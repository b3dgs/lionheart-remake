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
package com.b3dgs.lionheart.scene;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.view.ActorSprites;
import com.b3dgs.lionheart.view.HeroSprites;
import com.b3dgs.lionheart.view.PictureChange;
import com.b3dgs.lionheart.view.PictureSetup;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.SpriteWater;
import com.b3dgs.lionheart.view.StagePicture;

/**
 * Makes what draws the maps of a play: the one of the stage, and with it all that its boss part will show, so that the
 * switch makes no texture (docs/game.md, "Load of the boss parts").
 */
final class MapDrawing
{
    /** The play. */
    private final StagePlay play;
    /** The resources of the game. */
    private final Resources resources;
    /** The images of the scene. */
    private final ImageCache cache;
    /** The sheets of the stage: its tilesets and its actors. */
    private final SheetGroup group;
    /** The texture store of the renderer. */
    private final TextureStore textures;
    /** The heroes. */
    private final HeroSprites heroes;
    /** The height of the logical frame. */
    private final int frameHeight;

    /**
     * Create the maker.
     * 
     * @param play The play.
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the stage.
     * @param textures The texture store of the renderer.
     * @param heroes The heroes.
     * @param frameHeight The height of the logical frame.
     */
    MapDrawing(StagePlay play,
               Resources resources,
               ImageCache cache,
               SheetGroup group,
               TextureStore textures,
               HeroSprites heroes,
               int frameHeight)
    {
        super();

        this.play = play;
        this.resources = resources;
        this.cache = cache;
        this.group = group;
        this.textures = textures;
        this.heroes = heroes;
        this.frameHeight = frameHeight;
    }

    /**
     * Make what the boss part of the stage will show.
     * 
     * @param actors The actors of the map of the stage, which draw also those of a boss part in the same map.
     * @param heroLine The first line of the hero, pixels.
     * @return The drawing of the map of the boss part, {@code null} without one of its own.
     */
    DrawnMap prepare(ActorSprites actors, int heroLine)
    {
        if (play.getStage().getPartMap() != null)
        {
            return create(true, heroLine);
        }
        final BossFiles files = play.getBossSwitch().getFiles();
        if (files != null)
        {
            actors.prepare(files.set(), StageFile.ROLES, getViews(), frameHeight);
        }
        return null;
    }

    /**
     * Make what draws the map of the stage, or the one of its boss part, which has no other theme.
     * 
     * @param part {@code true} for the map of the boss part, played or read ahead, or any map switched to.
     * @param heroLine The first line of the hero, pixels.
     * @return The drawing of the map.
     */
    DrawnMap create(boolean part, int heroLine)
    {
        final StageLevel stage = play.getStage();
        final PictureSetup setup;
        final ResourceKey tileset;
        final BossFiles files = part ? play.getBossSwitch().getFiles() : null;
        if (part)
        {
            final StageMap ahead = stage.getPartMap();
            tileset = PassageStage.getTileset(ahead == null ? stage.getLevel() : ahead.level());
            setup = createSetup(ahead == null ? stage.getMap() : ahead.getGround(),
                                tileset,
                                files == null ? null : files.file().theme(),
                                heroLine);
        }
        else
        {
            tileset = PassageStage.getTileset(stage.getLevel());
            setup = createSetup(stage.getMap(), tileset, null, heroLine)
                                                                        .withChange(PictureChange.load(resources,
                                                                                                       stage.getFile()
                                                                                                            .change()));
        }
        final ActorSprites actors = new ActorSprites(resources,
                                                     cache,
                                                     group,
                                                     play.getActors(),
                                                     StageFile.ROLES,
                                                     textures,
                                                     setup,
                                                     tileset);
        if (files != null)
        {
            actors.prepare(files.set(), StageFile.ROLES, getViews(), frameHeight);
        }
        final DrawnMap drawn = createViews(setup, actors);
        if (part)
        {
            drawn.pictures().forEach(StagePicture::prepareAmbience);
        }
        return drawn;
    }

    /**
     * Create what the picture of a map is drawn from.
     * 
     * @param map The map of the ground.
     * @param tileset Its tileset.
     * @param colours The theme whose colours are shown, {@code null} for those of the stage.
     * @param heroLine The first line of the hero, pixels.
     * @return The setup.
     */
    private PictureSetup createSetup(TileMap map, ResourceKey tileset, ResourceKey colours, int heroLine)
    {
        final StageLevel stage = play.getStage();
        return new PictureSetup(PictureSetup.withColours(resources, stage.getParts(), colours),
                                PassageStage.getFolder(stage.getFile().theme()),
                                map,
                                PictureSetup.getTileRegisters(resources, tileset),
                                heroLine);
    }

    /**
     * Get the views drawn.
     * 
     * @return The views.
     */
    private List<PlayerView> getViews()
    {
        final List<PlayerView> views = new ArrayList<>();
        for (int drawn = 0; drawn < play.getViews().getDrawnCount(); drawn++)
        {
            views.add(play.getViews().getDrawnView(drawn));
        }
        return views;
    }

    /**
     * Create the picture of each view.
     * 
     * @param setup What it is drawn from.
     * @param actors The actors of the map.
     * @return The drawing of the map.
     */
    private DrawnMap createViews(PictureSetup setup, ActorSprites actors)
    {
        final List<StagePicture> pictures = new ArrayList<>();
        final List<SpriteWater> waters = new ArrayList<>();
        for (int drawn = 0; drawn < play.getViews().getDrawnCount(); drawn++)
        {
            final PlayerView view = play.getViews().getDrawnView(drawn);
            pictures.add(new StagePicture(setup,
                                          view,
                                          play.getCamera(play.getViews().getDrawnIndex(drawn)),
                                          frameHeight,
                                          cache,
                                          textures,
                                          view.getPictureOptions(),
                                          WaterLine.get(play.getActors())));
            waters.add(setup.parts().water() == null ? null : createWater(setup.parts().water().fade()));
        }
        return new DrawnMap(actors, pictures, waters);
    }

    /**
     * Create the colours of the heroes in the water of a theme.
     * 
     * @param fade The change of the colours under the surface.
     * @return The colours, one line palette given to the renderer.
     */
    SpriteWater createWater(int fade)
    {
        return heroes.createWater(textures, fade, frameHeight);
    }
}
