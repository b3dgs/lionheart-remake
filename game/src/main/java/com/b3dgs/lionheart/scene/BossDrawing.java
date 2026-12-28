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
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.ColorTransform;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.view.ActorSprites;
import com.b3dgs.lionheart.view.BossColours;
import com.b3dgs.lionheart.view.Hover;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.SheetTint;
import com.b3dgs.lionheart.view.StagePicture;

/**
 * The drawing of the body of a boss ({@link BossBody}): a picture of tiles of the bank of the level of the boss part,
 * at the position of the boss, shifted by its sway, in its colours, behind the tiles of the stage as the body of the
 * original is behind the picture of the ground (docs/reference/specs/bosses.md, "Start of the fight of boss 1", "Body
 * of boss 1", "Hardware"). The values of the type file of the boss: {@value BossBody#BANK}, {@value BossBody#OFFSET}
 * and {@value BossBody#PALETTE}, the colours 1 to 7 of the bank, replaced by those of the boss ({@link BossColours}).
 * With it the hover of the map of a boss part ({@link Hover}: the airship, the metal dragon). It changes nothing of the
 * play.
 */
final class BossDrawing implements AutoCloseable
{
    /** Values of the bank. */
    private static final int BANK_VALUES = 4;
    /** Index of the rows of the bank. */
    private static final int BANK_ROWS = 3;
    /** Index of the columns of the bank. */
    private static final int BANK_COLUMNS = 2;

    /** The play. */
    private final StagePlay play;
    /** The resources of the game. */
    private final Resources resources;
    /** The images of the scene. */
    private final ImageCache cache;
    /** The sheets of the scene. */
    private final SheetGroup group;
    /** The hover of the map of a boss part with a map of its own: the airship and the metal dragon. */
    private final Hover hover;
    /** The colours of the boss of this frame. */
    private final int[] frameColours = new int[BossBody.COLOURS];
    /** The sprite of each set of colours. */
    private final Map<List<Integer>, Sprite> sprites = new HashMap<>();
    /** The colours of the last sprite. */
    private final int[] lastColours = new int[BossBody.COLOURS];
    /** The last sprite, {@code null} for none. */
    private Sprite last;
    /** The images baked. */
    private final List<Image> baked = new ArrayList<>();
    /** The maps of the level of the boss part, {@code null} until the switch. */
    private LevelMaps maps;
    /** The bank. */
    private TileMap bank;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     */
    BossDrawing(StagePlay play, Resources resources, ImageCache cache, SheetGroup group)
    {
        super();

        this.play = play;
        this.resources = resources;
        this.cache = cache;
        this.group = group;
        hover = new Hover(play.getPlayerCount());
    }

    /**
     * Move the hover by one step in the map of a boss part, the maps of worlds 5 and 6 played after the switch
     * ({@link StageLevel#switchMap(com.b3dgs.lionengine.resources.ResourceKey)}); in the other stages nothing hovers.
     * 
     * @param actors The drawing of the actors of the map.
     * @param pictures The pictures of the views.
     */
    void stepHover(ActorSprites actors, List<StagePicture> pictures)
    {
        hover.setHovering(play.getStage().getVersion() > 0);
        hover.step(play.getActors().getSteps());
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            hover.stepHero(player, play.getLook(player).carried ? 0 : hover.getLines());
        }
        actors.setLift(hover.getLines());
        for (final StagePicture picture : pictures)
        {
            picture.setLift(hover.getLines());
        }
    }

    /**
     * Get the height of a hero over his place by the hover.
     * 
     * @param player The player of the hero.
     * @return The lines, 0 at rest.
     */
    int getHeroLines(int player)
    {
        return hover.getHeroLines(player);
    }

    /**
     * Get the colours the flash of the lantern of the metal dragon writes to the registers of the map.
     * 
     * @return The colours, empty for those of the stage.
     */
    int[] getFlashColours()
    {
        return DragonFight.get(play.getActors()).getFlashColours(play.getActors());
    }

    /**
     * Draw the body of the boss in a view, if the switch is done and its boss has a body.
     * 
     * @param commands The buffer of the view.
     * @param view The view.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer commands, PlayerView view, double alpha)
    {
        final Actors actors = play.getActors();
        final long id = BossPart.get(actors).getBoss();
        if (play.getBossSwitch().isSwitched()
            && actors.exists(id)
            && actors.get(id).getBehaviour() instanceof final BossBody body)
        {
            final ActorKind kind = actors.get(id).getKind();
            final int[] area = kind.getInts(BossBody.BANK);
            final int[] offset = kind.getInts(BossBody.OFFSET);
            if (body.getPicture() != BossBody.NO_PICTURE && area.length == BANK_VALUES && offset.length == 2)
            {
                final Transformable place = actors.getTransformable(id);
                final Actor actor = actors.get(id);
                final double left = view.getScreenX(place, alpha)
                                     + view.getGuardLeft()
                                     + Scale.toPixels(actor.getOffsetX())
                                     + offset[0];
                final double top = view.getScreenY(place, alpha) - Scale.toPixels(actor.getOffsetY()) + offset[1];
                renderBody(commands, body, kind, area, Math.round(left), Math.round(top));
            }
        }
    }

    /**
     * Draw the picture of a body.
     * 
     * @param commands The buffer of the view.
     * @param body The body.
     * @param kind The kind of the boss.
     * @param area The bank: left column, top row from the top, columns, rows.
     * @param left The left of the picture in the view, pixels.
     * @param top The top of the picture in the view, pixels.
     */
    private void renderBody(CommandBuffer commands, BossBody body, ActorKind kind, int[] area, long left, long top)
    {
        if (bank == null)
        {
            load(play.getBossSwitch());
        }
        body.getColours(frameColours);
        final Sprite sprite = getSprite(kind);
        final int picture = body.getPicture();
        final int size = bank.getTileWidth();
        for (int row = 0; row < area[BANK_ROWS]; row++)
        {
            final int ty = bank.getHeight() - 1 - (area[1] + row);
            for (int column = 0; column < area[BANK_COLUMNS]; column++)
            {
                final int tx = area[0] + picture + column;
                if (!bank.isEmpty(tx, ty))
                {
                    sprite.setFrame(bank.get(tx, ty));
                    sprite.setLayer(StagePicture.LAYER_BACKGROUND);
                    sprite.render(commands, (double) left + column * size, (double) top + row * size);
                }
            }
        }
    }

    /**
     * Check if the bank has a picture, for the boss shown to the guest of a network game.
     * 
     * @param kind The kind of the boss.
     * @param picture The column of the picture in the bank, {@link BossBody#NO_PICTURE} for none.
     * @return {@code true} if the picture is in the map, or if none is drawn.
     */
    boolean hasPicture(ActorKind kind, int picture)
    {
        final int[] area = kind.getInts(BossBody.BANK);
        if (picture == BossBody.NO_PICTURE || area.length != BANK_VALUES)
        {
            return true;
        }
        if (bank == null)
        {
            load(play.getBossSwitch());
        }
        return picture >= 0 && area[0] + picture + area[BANK_COLUMNS] <= bank.getWidth();
    }

    /**
     * Load the bank: the tile layer of the level of the boss part, in the difficulty played.
     * 
     * @param boss The switch.
     */
    private void load(BossSwitch boss)
    {
        final StageFile file = StageFile.load(resources, boss.getBossPart());
        final String levels = play.getStage().getDifficulty().levels();
        final Level level = file.loadLevel(resources, file.getDifficultyOrFirst(levels));
        maps = LevelMaps.create(level, group, resources);
        bank = maps.getLayers().getMap(StageLevel.GROUND);
    }

    /**
     * Get the sprite of the tiles in the colours of this frame, baked the first time.
     * 
     * @param kind The kind of the boss, with the colours of its bank.
     * @return The sprite.
     */
    private Sprite getSprite(ActorKind kind)
    {
        if (last == null || !Arrays.equals(lastColours, frameColours))
        {
            last = findSprite(kind);
            System.arraycopy(frameColours, 0, lastColours, 0, frameColours.length);
        }
        return last;
    }

    /**
     * Find the sprite of the tiles in the colours of this frame, baked the first time.
     * 
     * @param kind The kind of the boss, with the colours of its bank.
     * @return The sprite.
     */
    private Sprite findSprite(ActorKind kind)
    {
        final List<Integer> key = Arrays.stream(frameColours).boxed().toList();
        return sprites.computeIfAbsent(key, k ->
        {
            final SpriteSheet sheet = bank.getTileset().getSheet();
            final ColorMapping mapping = SheetTint.compose(sheet,
                                                           BossColours.getMapping(kind.getInts(BossBody.PALETTE),
                                                                                  frameColours),
                                                           play.getStage().getParts().groups().enemies());
            final Image image = cache.bake(sheet.getImage(), ColorTransform.NONE.withMapping(mapping));
            baked.add(image);
            return new Sprite(sheet, image);
        });
    }

    @Override
    public void close()
    {
        for (final Image image : baked)
        {
            image.release();
        }
        baked.clear();
        sprites.clear();
        last = null;
        if (maps != null)
        {
            maps.getLayers().close();
            maps = null;
            bank = null;
        }
    }
}
