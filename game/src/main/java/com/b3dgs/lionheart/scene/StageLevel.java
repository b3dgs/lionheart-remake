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

import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionheart.actor.Cells;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The files of a stage read for a play: the stage file, the level of a difficulty and its maps, its theme, the start
 * of the heroes, the cells the actors change. Call {@link #close()} at the end of the play.
 *
 * <p>
 * A boss part with a map of its own (the airship of 5_e, the metal dragon of 6_e) replaces the level and its maps in
 * the same play ({@link #switchMap(ResourceKey)}, docs/reference/specs/game-loop.md, "Boss sets"): the stage file, its
 * theme and its rules stay those of the stage, the cells given to the actors and the collision follow the new map.
 * </p>
 */
public final class StageLevel implements AutoCloseable
{
    /** Name of the entry where the heroes start. */
    public static final String START = "start";
    /** Name of the tile layer of the collision. */
    public static final String GROUND = "ground";
    /** Middle of the body right of {@code heroX} of the original, pixels (collisions.md, {@code heroX + 12} to 19). */
    public static final int HERO_MIDDLE = 16;

    /** The resources of the game. */
    private final Resources resources;
    /** The sheets of the scene, for the tilesets of a level. */
    private final SheetGroup group;
    /** The version of the levels of the difficulty. */
    private final String levels;
    /** The stage file. */
    private StageFile file;
    /** The theme of the stage. */
    private ThemeParts parts;
    /** The difficulty played. */
    private StageDifficulty difficulty;
    /** The cells the actors change, which follow the map played. */
    private final CellsLink link = new CellsLink();
    /** The maps of every level read, closed at the end of the play. */
    private final List<LevelMaps> read = new ArrayList<>();
    /** The map of the boss part read ahead, {@code null} for none. */
    private StageMap partMap;
    /** The level. */
    private Level level;
    /** The tiles of the collision. */
    private TileMap map;
    /** The start of the heroes. */
    private LevelEntry heroStart;
    /** The cells of the map played. */
    private StageCells cells;
    /** The key of the placement file of the level played. */
    private ResourceKey placement;
    /** The placement of the level played, {@code null} for none. */
    private PlacementFile objects;
    /** The collision of the play, {@code null} before it is given. */
    private CollisionSystem collision;
    /** The count of the maps switched in the play: 0 for the map of the stage. */
    private int version;

    /**
     * Read a stage.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene, for the tilesets of the level.
     * @param stage The key of the stage file.
     * @param levels The version of the levels of the difficulty ({@code normal}, {@code hard}); the first of the stage
     *            if it is not played in this version.
     * @throws IllegalArgumentException If the level has no start.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public StageLevel(Resources resources, SheetGroup group, ResourceKey stage, String levels)
    {
        super();

        this.resources = resources;
        this.group = group;
        this.levels = levels;
        file = StageFile.load(resources, stage);
        difficulty = file.getDifficultyOrFirst(levels);
        parts = ThemeParts.load(resources, file.theme());
        play(StageMap.read(resources, group, file, difficulty));
    }

    /**
     * Play a level read.
     * 
     * @param read The level.
     */
    private void play(StageMap read)
    {
        level = read.level();
        placement = read.placement();
        objects = read.objects();
        play(read.maps());
    }

    /**
     * Play the maps of the level: its start, the cells of the actors and the collision follow them.
     * 
     * @param maps The maps, closed at the end of the play.
     */
    private void play(LevelMaps maps)
    {
        heroStart = getStart(level);
        read.add(maps);
        map = maps.getLayers().getMap(GROUND);
        cells = new StageCells(map, maps.getMarks(GROUND));
        if (collision != null)
        {
            cells.setCollision(collision);
        }
    }

    /**
     * Read the map of a boss part ahead, with the stage, so that its switch waits for no file.
     * 
     * @param part The stage file of the boss part.
     */
    void prepareMap(StageFile part)
    {
        partMap = StageMap.read(resources, group, part, part.getDifficultyOrFirst(levels));
    }

    /**
     * Get the map of the boss part read ahead.
     * 
     * @return The map, {@code null} if none was read or once it is played.
     */
    StageMap getPartMap()
    {
        return partMap;
    }

    /**
     * Play the map of a boss part in place of the map of the stage, in the same play (game-loop.md, "Boss sets": "the
     * map and the objects of the airship are already there", or the files of the set loaded): its level of the
     * difficulty, its maps, its start and its placement; the collision and the cells of the actors follow it. The
     * stage file, its theme and its rules are kept. The map read ahead is played ({@link #prepareMap(StageFile)}), else
     * it is read now.
     * 
     * @param part The stage file of the boss part.
     * @throws IllegalArgumentException If its level has no start.
     */
    public void switchMap(ResourceKey part)
    {
        if (partMap == null)
        {
            prepareMap(StageFile.load(resources, part));
        }
        final StageMap next = partMap;
        partMap = null;
        play(next);
        version++;
    }

    /**
     * Play the next stage in place of this one, in the same play: its file, its theme, its level and its placement read
     * before, its maps made before (docs/remake/passage.md, "Change").
     * 
     * @param next The next stage.
     * @param maps The maps of its level, owned by this from now on.
     * @return The maps of the stage left, owned by the caller.
     * @throws IllegalArgumentException If its level has no start.
     */
    List<LevelMaps> change(PassageStage next, LevelMaps maps)
    {
        final List<LevelMaps> old = new ArrayList<>(read);
        read.clear();
        if (partMap != null)
        {
            old.add(partMap.maps());
            partMap = null;
        }
        file = next.getFile();
        parts = next.getParts();
        difficulty = next.getDifficulty();
        level = next.getLevel();
        placement = file.getPlacement(difficulty);
        objects = next.getObjects();
        play(maps);
        version++;
        return old;
    }

    /**
     * Get the count of the maps switched in the play: the drawing draws the map again when it changes.
     * 
     * @return 0 for the map of the stage, 1 after the switch to the map of its boss part or to the next stage.
     */
    public int getVersion()
    {
        return version;
    }

    /**
     * Find the start of a level.
     * 
     * @param level The level.
     * @return The entry {@value #START}: {@code heroX} and the feet of the original, m, y upwards.
     * @throws IllegalArgumentException If the level has no start.
     */
    private static LevelEntry getStart(Level level)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                final LevelEntry entry = findStart(objects);
                if (entry != null)
                {
                    return entry;
                }
            }
        }
        throw new IllegalArgumentException("No entry " + START + " in the level");
    }

    /**
     * Find the start in a layer of objects.
     * 
     * @param objects The layer.
     * @return The entry {@value #START}, {@code null} if the layer has none.
     */
    private static LevelEntry findStart(ObjectLayer objects)
    {
        for (final LevelEntry entry : objects.entries())
        {
            if (START.equals(entry.name()))
            {
                return entry;
            }
        }
        return null;
    }

    /**
     * Give the tiles of the level to the collision, as the tests of the hero do.
     * 
     * @param collision The collision of the play.
     */
    public void setCollision(CollisionSystem collision)
    {
        this.collision = collision;
        cells.setCollision(collision);
    }

    /**
     * Get the cells of the map played.
     * 
     * @return The cells.
     */
    StageCells getCells()
    {
        return cells;
    }

    /**
     * Get the cells given to the actors: those of the map played, also after a switch of the map.
     * 
     * @return The cells.
     */
    public Cells getActorCells()
    {
        return link;
    }

    /**
     * Get the difficulty played.
     * 
     * @return The difficulty of the stage.
     */
    public StageDifficulty getDifficulty()
    {
        return difficulty;
    }

    /**
     * Get the key of the placement file of the level played, before the differences of the difficulty:
     * {@link #getObjects()} gives the placement played.
     * 
     * @return The key of the placement file, which may not exist.
     */
    ResourceKey getPlacement()
    {
        return placement;
    }

    /**
     * Get the placement of the level played, the differences of the difficulty applied.
     * 
     * @return The placement, {@code null} if the level has no placement file.
     */
    public PlacementFile getObjects()
    {
        return objects;
    }

    /**
     * Tell if the stage has water: in its theme or in its rules.
     * 
     * @return {@code true} if the stage has water.
     */
    public boolean hasWater()
    {
        return parts.water() != null || file.rules().hasWater();
    }

    /**
     * Get the line of the water for the heroes: the water of the theme, else that of the rules of the stage
     * (game-loop.md, "Load of a stage"), else the bottom of the map, so a hero who falls out of the
     * map drowns 64 pixels under it and loses a life (docs/game.md, "Open points").
     * 
     * @return The line, m, y upwards.
     */
    public double getWaterLine()
    {
        final double line;
        if (parts.water() != null)
        {
            line = Scale.toMeters(-parts.water().line());
        }
        else if (file.rules().hasWater())
        {
            line = Scale.toMeters(file.rules().water());
        }
        else
        {
            line = 0.0;
        }
        return line;
    }

    /**
     * Get the columns of the map left of the picture of the original.
     * 
     * @return {@link StageCamera#MARGIN_TWO} with two playfields, else {@link StageCamera#MARGIN_ONE}.
     */
    public int getMargin()
    {
        return parts.hasTwoPlayfields() ? StageCamera.MARGIN_TWO : StageCamera.MARGIN_ONE;
    }

    /**
     * Get the start of the heroes.
     * 
     * @return The middle of the body, m.
     */
    public double getStartX()
    {
        return heroStart.x() + Scale.toMeters(HERO_MIDDLE);
    }

    /**
     * Get the stage file.
     * 
     * @return The stage file.
     */
    public StageFile getFile()
    {
        return file;
    }

    /**
     * Get the level.
     * 
     * @return The level.
     */
    public Level getLevel()
    {
        return level;
    }

    /**
     * Get the tiles of the collision.
     * 
     * @return The map.
     */
    public TileMap getMap()
    {
        return map;
    }

    /**
     * Get the tile maps of the levels read.
     * 
     * @return The maps, those of a map switched in the play included.
     */
    List<TileMap> getMaps()
    {
        final List<TileMap> maps = new ArrayList<>();
        read.forEach(made -> maps.addAll(made.getLayers().getMaps()));
        return maps;
    }

    /**
     * Get the width of the map.
     * 
     * @return The width, pixels.
     */
    public int getWidthPixels()
    {
        return map.getWidth() * map.getTileWidth();
    }

    /**
     * Get the height of the map.
     * 
     * @return The height, pixels.
     */
    public int getHeightPixels()
    {
        return map.getHeight() * map.getTileHeight();
    }

    /**
     * Get the theme of the stage.
     * 
     * @return The theme.
     */
    public ThemeParts getParts()
    {
        return parts;
    }

    @Override
    public void close()
    {
        for (final LevelMaps closed : read)
        {
            closed.getLayers().close();
        }
        read.clear();
        if (partMap != null)
        {
            partMap.maps().getLayers().close();
            partMap = null;
        }
    }

    /**
     * The cells given to the actors: those of the map played, also after a switch of the map.
     */
    private final class CellsLink implements Cells
    {
        /**
         * Create the link.
         */
        CellsLink()
        {
            super();
        }

        @Override
        public int getTile(int column, int row)
        {
            return cells.getTile(column, row);
        }

        @Override
        public void setTile(int column, int row, int tile, boolean keepMarks)
        {
            cells.setTile(column, row, tile, keepMarks);
        }

        @Override
        public void clearGround(int column, int row)
        {
            cells.clearGround(column, row);
        }
    }
}
