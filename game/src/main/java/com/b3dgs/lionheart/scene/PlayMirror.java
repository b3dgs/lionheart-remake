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

import java.util.List;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownBoss;
import com.b3dgs.lionheart.network.ShownHero;
import com.b3dgs.lionheart.network.ShownMap;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.ShownView;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.SoundService;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * Shows the play of the host in the play of the guest of a network game (docs/remake/network.md, "Mirror"). That play
 * is loaded as any other and never stepped: its actors, its heroes, its camera, its cells and its panels are set from
 * what {@link PlayWriter} wrote, then the drawing of every other mode draws it. A value out of the stage, which only a
 * false host sends, is refused ({@link MirrorCheck}).
 */
final class PlayMirror
{
    /** The play. */
    private final StagePlay play;
    /** The world received. */
    private final ShownWorld world;
    /** The songs, by number. */
    private final List<Track> tracks;
    /** The time of the play. */
    private final SpeedrunClock clock;
    /** The view of the guest. */
    private final int view;
    /** The checks of what is received. */
    private final MirrorCheck check;
    /** The numbers of the kinds. */
    private final PlayKinds kinds = new PlayKinds();
    /** The actors. */
    private final ActorMirror actors;
    /** The numbers of the camera. */
    private final int[] state = new int[StageCamera.STATE];
    /** The colours of the flash of a fight, copied by the fight. */
    private int[] colours = new int[0];
    /** The starts of the view. */
    private int starts;
    /** The sounds heard. */
    private int heard;
    /** What the host does. */
    private int doing = ShownPlay.WAITS;

    /**
     * Make a play the mirror of the one of the host.
     * 
     * @param stage The stage, just loaded.
     * @param world The world received.
     * @param tracks The songs, by number.
     * @param clock The time of the play.
     */
    PlayMirror(PlayStage stage, ShownWorld world, List<Track> tracks, SpeedrunClock clock)
    {
        super();

        play = stage.getPlay();
        check = new MirrorCheck(stage, world, tracks.size());
        this.world = world;
        this.tracks = tracks;
        this.clock = clock;
        view = play.getViews().getViewCount() - 1;
        play.getShown().setMirror();
        kinds.add(play);
        actors = new ActorMirror(play, world, kinds, check);
        actors.clear();
    }

    /**
     * Get what the host does.
     * 
     * @return {@link ShownPlay#RUNS}, {@link ShownPlay#PAUSED}...
     */
    int getDoing()
    {
        return doing;
    }

    /**
     * Show the present state of the host.
     * 
     * @param sounds The sounds, {@code null} without them.
     * @param quit {@code true} while the guest is asked if he quits.
     * @return {@code true} if the play of the host moved.
     * @throws IllegalStateException If the host sent what this stage does not have.
     */
    boolean step(SoundService sounds, boolean quit)
    {
        final Shown shown = world.getFirst(ShownPlay.PLAY);
        if (shown == null)
        {
            return false;
        }
        doing = shown.get(ShownPlay.STATE);
        showStarted(shown.get(ShownPlay.SWITCHED));
        check.checkPlay(shown);
        check.checkHeroes();
        showPlay(shown);
        showPrompt(quit);
        showHeroes();
        showCamera();
        actors.show();
        showCells();
        hear(sounds);
        return play.isStepped();
    }

    /**
     * Start the boss part when the host did.
     * 
     * @param started How it started there.
     */
    private void showStarted(int started)
    {
        if (started != play.getBossSwitch().getStarted())
        {
            play.getBossSwitch().showStarted(started);
            kinds.add(play);
            actors.clear();
        }
    }

    /**
     * Show the state of the play.
     * 
     * @param shown The state.
     */
    private void showPlay(Shown shown)
    {
        play.getShown()
            .show(shown.has(ShownPlay.FLAGS, ShownPlay.BLACK), shown.has(ShownPlay.FLAGS, ShownPlay.STEPPED));
        if (play.getArena() != null)
        {
            play.getArena().showWinner(shown.get(ShownPlay.WINNER));
        }
        final int song = shown.get(ShownPlay.MUSIC);
        play.getMusic().show(song >= 0 ? tracks.get(song) : null,
                             shown.get(ShownPlay.MUSIC_CHANGES));
        showTimes();
        showWritten();
    }

    /**
     * Show the prompt: the question of the quit of the guest, else the pause of the host.
     * 
     * @param quit {@code true} while the guest is asked if he quits.
     */
    private void showPrompt(boolean quit)
    {
        final Prompt pause = doing == ShownPlay.PAUSED ? Prompt.PAUSE : Prompt.NONE;
        final Prompt prompt = quit ? Prompt.QUIT : pause;
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            play.getPanel(player).setPrompt(prompt);
            play.getPanel(player).step();
        }
    }

    /**
     * Show the times of the play and the water.
     */
    private void showTimes()
    {
        final Shown times = world.getFirst(ShownPlay.CLOCK);
        if (times != null)
        {
            play.getActors().showSteps(times.get(ShownPlay.STEPS));
            clock.show(times.get(ShownPlay.TIME));
            if (play.getStage().getParts().water() != null)
            {
                WaterLine.get(play.getActors()).show(times.get(ShownPlay.WATER), times.get(ShownPlay.WAVES));
            }
        }
    }

    /**
     * Show the colours of the flash of a fight.
     */
    private void showWritten()
    {
        final Shown written = world.getFirst(ShownBoss.WRITTEN);
        if (written != null)
        {
            final int count = written.get(ShownBoss.WRITTEN_COUNT);
            if (colours.length != count)
            {
                colours = new int[count];
            }
            for (int i = 0; i < colours.length; i++)
            {
                colours[i] = written.get(ShownBoss.WRITTEN_COLOURS.get(i));
            }
            DragonFight.get(play.getActors()).show(colours);
        }
    }

    /**
     * Show the heroes and their panels.
     */
    private void showHeroes()
    {
        for (int i = 0; i < world.count(ShownHero.LOOK); i++)
        {
            final long object = world.getObject(ShownHero.LOOK, i);
            final Shown shown = world.get(object, ShownHero.LOOK);
            final int player = shown.get(ShownHero.PLAYER);
            showLook(player, shown);
            showPlace(player, world.get(object, ShownHero.PLACE), shown.has(ShownHero.FLAGS, ShownHero.IN));
            showPanel(player, world.get(object, ShownHero.PANEL));
        }
    }

    /**
     * Show the look of a hero.
     * 
     * @param player The index of the player.
     * @param shown The look received.
     */
    private void showLook(int player, Shown shown)
    {
        final HeroLook look = play.getLook(player);
        look.right = shown.has(ShownHero.FLAGS, ShownHero.RIGHT);
        look.hidden = shown.has(ShownHero.FLAGS, ShownHero.HIDDEN);
        look.hanging = shown.has(ShownHero.FLAGS, ShownHero.HANGING);
        look.swallowed = shown.has(ShownHero.FLAGS, ShownHero.SWALLOWED);
        look.carried = shown.has(ShownHero.FLAGS, ShownHero.CARRIED);
        look.picture = shown.get(ShownHero.PICTURE);
        look.trail = shown.get(ShownHero.TRAIL);
        look.sword = shown.get(ShownHero.SWORD);
        look.sink = Scale.toMeters(shown.get(ShownHero.SINK) / (double) ShownHero.PART);
        look.mount = shown.get(ShownHero.MOUNT);
        look.mountOffset = shown.get(ShownHero.MOUNT_OFFSET);
        play.getArrivals().show(player, shown.get(ShownHero.AWAITED));
    }

    /**
     * Show the place of a hero.
     * 
     * @param player The index of the player.
     * @param shown The place received, {@code null} for none.
     * @param here {@code true} if he is in the play.
     */
    private void showPlace(int player, Shown shown, boolean here)
    {
        final boolean before = play.isIn(player);
        play.getSimulation().setHero(player, here ? play.getHero(player) : World.NO_OBJECT);
        if (shown != null)
        {
            final Transformable place = play.getPlace(player);
            ActorMirror.move(place,
                 Scale.toMeters(shown.get(ShownHero.COLUMN)),
                 Scale.toMeters(shown.get(ShownHero.LINE)) + place.getHeight() / 2.0,
                 !before);
        }
    }

    /**
     * Show the panel of a player.
     * 
     * @param player The index of the player.
     * @param shown The panel received, {@code null} for none.
     */
    private void showPanel(int player, Shown shown)
    {
        if (shown != null)
        {
            final Stock stock = play.getStock(player);
            stock.setHearts(shown.get(ShownHero.HEARTS));
            stock.setHitPoints(shown.get(ShownHero.HIT_POINTS));
            stock.setLives(shown.get(ShownHero.LIVES));
            stock.setCrystals(shown.get(ShownHero.CRYSTALS));
            stock.setSword(shown.get(ShownHero.SWORD_SHOWN));
            stock.setAmulet(shown.has(ShownHero.PANEL_FLAGS, ShownHero.AMULET));
            play.getPanel(player).refresh();
        }
    }

    /**
     * Show the camera.
     */
    private void showCamera()
    {
        final Shown shown = world.getFirst(ShownView.CAMERA);
        if (shown == null)
        {
            return;
        }
        final int oldX = state[0];
        final int oldY = state[1];
        for (int i = 0; i < state.length; i++)
        {
            state[i] = shown.get(ShownView.STATE.get(i));
        }
        MirrorCheck.checkCamera(shown, view);
        final int count = shown.get(ShownView.STARTS);
        final boolean far = Math.abs(state[0] - oldX) > ActorMirror.LEAP
                            || Math.abs(state[1] - oldY) > ActorMirror.LEAP;
        play.getTeam().showStarts(view, count);
        play.getViews().getCameras().show(view, state, count != starts || far);
        starts = count;
    }

    /**
     * Show the cells of the map that changed.
     */
    private void showCells()
    {
        final StageLevel stage = play.getStage();
        for (int i = 0; i < world.count(ShownMap.CELL); i++)
        {
            final Shown shown = world.get(world.getObject(ShownMap.CELL, i), ShownMap.CELL);
            if (shown.get(ShownMap.CELL_VERSION) == stage.getVersion())
            {
                showCell(stage, shown);
            }
        }
    }

    /**
     * Show a cell of the map.
     * 
     * @param stage The stage.
     * @param shown The cell received.
     */
    private static void showCell(StageLevel stage, Shown shown)
    {
        final TileMap map = stage.getMap();
        final int column = shown.get(ShownMap.CELL_COLUMN);
        final int row = shown.get(ShownMap.CELL_ROW);
        final int tile = shown.get(ShownMap.CELL_TILE);
        MirrorCheck.checkCell(map, shown);
        if (stage.getCells().getTile(column, row) != tile)
        {
            stage.getCells().setTile(column, row, tile, true);
        }
    }

    /**
     * Play the sounds heard since the last step.
     * 
     * @param sounds The sounds, {@code null} without them.
     */
    private void hear(SoundService sounds)
    {
        final Shown shown = world.getFirst(ShownPlay.HEARD);
        if (shown == null)
        {
            return;
        }
        final int count = shown.get(ShownPlay.HEARD_COUNT);
        final int first = Math.max(heard, count - ShownPlay.SOUNDS);
        for (int i = first; i < count && sounds != null; i++)
        {
            final int sound = shown.get(ShownPlay.LAST_SOUNDS.get(i % ShownPlay.SOUNDS));
            if (sound < ShownPlay.NOTES)
            {
                sounds.play(sound, ShownPlay.toPan(shown.get(ShownPlay.LAST_SIDES.get(i % ShownPlay.SOUNDS))));
            }
            else
            {
                sounds.shift(ShownPlay.toShift(sound));
            }
        }
        heard = count;
    }
}
