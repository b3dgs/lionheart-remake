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
import java.util.List;

import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownBoss;
import com.b3dgs.lionheart.network.ShownHero;
import com.b3dgs.lionheart.network.ShownMap;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.ShownView;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * Checks what a guest receives against the stage he loaded: the ranges of the wire form ({@link ShownKind}) hold for
 * every stage, so a number may be in its range and still name a cell, a song or a player that this stage does not have.
 * The host never sends one: the guest leaves him (docs/remake/network.md, "Trust").
 */
final class MirrorCheck
{
    /** The most sets of colours of the bosses of a stage: each one makes a picture that is kept. */
    static final int MOST_COLOURS = 256;

    /** The play of the guest. */
    private final StagePlay play;
    /** The drawing of its boss. */
    private final BossDrawing boss;
    /** The world received. */
    private final ShownWorld world;
    /** The number of songs. */
    private final int tracks;
    /** The sets of colours received. */
    private final List<int[]> colours = new ArrayList<>();
    /** The colours of the boss checked. */
    private final int[] received = new int[BossBody.COLOURS];

    /**
     * Create the checks of a stage.
     * 
     * @param stage The stage of the guest.
     * @param world The world received.
     * @param tracks The number of songs.
     */
    MirrorCheck(PlayStage stage, ShownWorld world, int tracks)
    {
        super();

        play = stage.getPlay();
        boss = stage.getDrawing().getBoss();
        this.world = world;
        this.tracks = tracks;
    }

    /**
     * Refuse a value.
     * 
     * @param right {@code true} if the value can be shown.
     * @param what What the value is from.
     * @throws IllegalStateException If the value cannot be shown.
     */
    private static void check(boolean right, String what)
    {
        if (!right)
        {
            throw new IllegalStateException("Not of this stage: " + what);
        }
    }

    /**
     * Check the state of the play, its boss part started.
     * 
     * @param shown The state.
     * @throws IllegalStateException If it is not one of this stage.
     */
    void checkPlay(Shown shown)
    {
        check(shown.get(ShownPlay.SWITCHED) == play.getBossSwitch().getStarted(), "boss part");
        check(shown.get(ShownPlay.WINNER) < (play.getArena() == null ? 0 : play.getPlayerCount()), "winner");
        check(shown.get(ShownPlay.MUSIC) < tracks, "music");
    }

    /**
     * Check the heroes.
     * 
     * @throws IllegalStateException If there are more of them than players, or if one waits for nobody of the play.
     */
    void checkHeroes()
    {
        final int count = world.count(ShownHero.LOOK);
        for (int i = 0; i < count; i++)
        {
            final Shown shown = world.get(world.getObject(ShownHero.LOOK, i), ShownHero.LOOK);
            final int player = shown.get(ShownHero.PLAYER);
            check(count <= play.getPlayerCount() && player < play.getPlayerCount(), "hero");
            final int awaited = shown.get(ShownHero.AWAITED);
            final int players = play.getArena() == null ? play.getPlayerCount() : 0;
            check(awaited < players && awaited != player || awaited < 0, "awaited");
        }
    }

    /**
     * Check a camera; the camera that shows it checks its limits ({@link StageCamera#show(int[])}).
     * 
     * @param shown The camera.
     * @param view The view of the guest.
     * @throws IllegalStateException If it is not the camera of this view.
     */
    static void checkCamera(Shown shown, int view)
    {
        check(shown.get(ShownView.VIEW) == view, "camera");
    }

    /**
     * Check the body of a boss.
     * 
     * @param kind The kind of the boss.
     * @param shown Its body.
     * @throws IllegalStateException If its picture is out of the map of its pictures, or for too many colours.
     */
    void checkBoss(ActorKind kind, Shown shown)
    {
        final boolean drawn = play.getBossSwitch().isSwitched();
        check(!drawn || boss.hasPicture(kind, shown.get(ShownBoss.PICTURE)), "picture of a boss");
        if (shown.get(ShownBoss.COLOURED) != 0)
        {
            for (int i = 0; i < received.length; i++)
            {
                received[i] = shown.get(ShownBoss.BODY_COLOURS.get(i));
            }
            if (!isKnown())
            {
                colours.add(received.clone());
            }
            check(colours.size() <= MOST_COLOURS, "colours of a boss");
        }
    }

    /**
     * Tell if the colours of the boss checked were received before.
     * 
     * @return {@code true} if they were.
     */
    private boolean isKnown()
    {
        for (final int[] set : colours)
        {
            if (Arrays.equals(set, received))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Check a cell of the present map.
     * 
     * @param map The map.
     * @param shown The cell.
     * @throws IllegalStateException If it is out of the map or of its tiles.
     */
    static void checkCell(TileMap map, Shown shown)
    {
        check(shown.get(ShownMap.CELL_COLUMN) < map.getWidth()
              && shown.get(ShownMap.CELL_ROW) < map.getHeight()
              && shown.get(ShownMap.CELL_TILE) < map.getTileset().getTileCount(),
              "cell");
    }
}
