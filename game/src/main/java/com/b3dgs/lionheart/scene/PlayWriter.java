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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownBoss;
import com.b3dgs.lionheart.network.ShownField;
import com.b3dgs.lionheart.network.ShownHero;
import com.b3dgs.lionheart.network.ShownMap;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.ShownView;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * Writes what the guest of a network game shows, from the play that the host runs (docs/remake/network.md, "What is
 * sent"): the actors around the view of the guest, the heroes and their panels, the camera, the cells changed, the
 * music and the sounds. It reads the play and changes nothing in it.
 */
final class PlayWriter
{
    /** The play. */
    private final StagePlay play;
    /** The world sent. */
    private final ShownWorld world;
    /** The songs, by number. */
    private final List<Track> tracks;
    /** The time of the play. */
    private final SpeedrunClock clock;
    /** The view of the guest. */
    private final int view;
    /** The numbers of the kinds. */
    private final PlayKinds kinds = new PlayKinds();
    /** Where the guest hears the sounds. */
    private final SoundPan pan;
    /** The actors. */
    private final ActorWriter actors;
    /** The object of each cell sent. */
    private final Map<Integer, Long> cells = new HashMap<>();
    /** The values of each cell sent. */
    private final Map<Integer, Shown> tiles = new HashMap<>();
    /** The look of each hero. */
    private final List<Shown> looks = new ArrayList<>();
    /** The place of each hero. */
    private final List<Shown> places = new ArrayList<>();
    /** The panel of each player. */
    private final List<Shown> shownPanels = new ArrayList<>();
    /** The state of the play. */
    private final Shown whole;
    /** The times of the play. */
    private final Shown times;
    /** The last sounds. */
    private final Shown sounds;
    /** The colours of the flash of a fight. */
    private final Shown written;
    /** The camera. */
    private final Shown camera;
    /** The numbers of the camera. */
    private final int[] state = new int[StageCamera.STATE];
    /** The panel read. */
    private final Stock stock = Stock.createNewGame();
    /** How the boss part started at the last step. */
    private int started;
    /** The version of the map whose cells are sent. */
    private int version;
    /** The cells of {@link #version} sent. */
    private int sentCells;
    /** The sounds heard. */
    private int heard;

    /**
     * Start to write a play.
     * 
     * @param play The play.
     * @param world The world sent, empty.
     * @param tracks The songs, by number.
     * @param clock The time of the play.
     */
    PlayWriter(StagePlay play, ShownWorld world, List<Track> tracks, SpeedrunClock clock)
    {
        super();

        this.play = play;
        this.world = world;
        this.tracks = tracks;
        this.clock = clock;
        view = play.getViews().getViewCount() - 1;
        pan = PlayPan.of(play.getViews(), view);
        kinds.add(play);
        actors = new ActorWriter(play, world, kinds);
        final long object = world.create(ShownPlay.OBJECT);
        whole = world.add(object, ShownPlay.PLAY);
        times = world.add(object, ShownPlay.CLOCK);
        sounds = world.add(object, ShownPlay.HEARD);
        written = world.add(object, ShownBoss.WRITTEN);
        camera = world.add(world.create(ShownView.OBJECT), ShownView.CAMERA);
        camera.set(ShownView.VIEW, view);
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            final long hero = world.create(ShownHero.OBJECT);
            final Shown look = world.add(hero, ShownHero.LOOK);
            look.set(ShownHero.PLAYER, player);
            looks.add(look);
            places.add(world.add(hero, ShownHero.PLACE));
            shownPanels.add(world.add(hero, ShownHero.PANEL));
        }
        play.getSimulation().getEvents().addListener(this::hear);
        write(ShownPlay.WAITS);
    }

    /**
     * Keep a sound of the play in the ring of the last ones.
     * 
     * @param event The event.
     */
    private void hear(Event event)
    {
        if (event.getKind() == EventKind.SOUND)
        {
            final double side = pan.getPan(event.getPlayer(), event.getX(), event.getY());
            keep(event.getValue(), ShownPlay.toSide(side));
        }
        else if (event.getKind() == EventKind.SOUND_NOTE)
        {
            keep(ShownPlay.toHeard(event.getValue()), 0);
        }
    }

    /**
     * Keep a sound in the ring.
     * 
     * @param sound The sound.
     * @param side Where the guest hears it.
     */
    private void keep(int sound, int side)
    {
        sounds.set(ShownPlay.LAST_SIDES.get(heard % ShownPlay.SOUNDS), side);
        sounds.set(ShownPlay.LAST_SOUNDS.get(heard % ShownPlay.SOUNDS), sound);
        heard++;
        sounds.set(ShownPlay.HEARD_COUNT, heard);
    }

    /**
     * Write the play as it is, after a step or a wait.
     * 
     * @param doing What the play does: {@link ShownPlay#RUNS}, {@link ShownPlay#PAUSED}...
     */
    void write(int doing)
    {
        if (started != play.getBossSwitch().getStarted())
        {
            started = play.getBossSwitch().getStarted();
            kinds.add(play);
        }
        writePlay(doing);
        writeCamera();
        for (int player = 0; player < looks.size(); player++)
        {
            writeHero(player);
        }
        actors.write();
        writeCells();
    }

    /**
     * Write the state of the play.
     * 
     * @param doing What it does.
     */
    private void writePlay(int doing)
    {
        whole.set(ShownPlay.STATE, doing);
        final boolean moved = doing == ShownPlay.RUNS && play.isStepped();
        whole.set(ShownPlay.FLAGS,
                  (play.isBlack() ? ShownPlay.BLACK : 0) | (moved ? ShownPlay.STEPPED : 0));
        whole.set(ShownPlay.SWITCHED, started);
        whole.set(ShownPlay.WINNER, play.getArena() == null ? PlayArena.NOBODY : play.getArena().getWinner());
        whole.set(ShownPlay.MUSIC_CHANGES, play.getMusic().getChanges());
        whole.set(ShownPlay.MUSIC, tracks.indexOf(play.getMusic().getPlayed()));

        times.set(ShownPlay.STEPS, (int) play.getActors().getSteps());
        times.set(ShownPlay.TIME, (int) clock.getSteps());
        final WaterLine water = WaterLine.get(play.getActors());
        times.set(ShownPlay.WATER, water.getRealLine());
        times.set(ShownPlay.WAVES, water.getCounter());

        final int[] colours = DragonFight.get(play.getActors()).getFlashColours(play.getActors());
        written.set(ShownBoss.WRITTEN_COUNT, colours.length);
        writeColours(written, ShownBoss.WRITTEN_COLOURS, colours);
    }

    /**
     * Write colours.
     * 
     * @param shown The values written.
     * @param fields The field of each colour.
     * @param colours The colours.
     */
    static void writeColours(Shown shown, List<ShownField> fields, int[] colours)
    {
        for (int i = 0; i < Math.min(fields.size(), colours.length); i++)
        {
            shown.set(fields.get(i), colours[i] & ShownBoss.RGB);
        }
    }

    /**
     * Write the camera of the guest.
     */
    private void writeCamera()
    {
        play.getViews().getViewCamera(view).copyTo(state);
        camera.set(ShownView.STARTS, play.getTeam().getStarts(view));
        for (int i = 0; i < state.length; i++)
        {
            camera.set(ShownView.STATE.get(i), state[i]);
        }
    }

    /**
     * Write a hero and his panel.
     * 
     * @param player The index of the player.
     */
    private void writeHero(int player)
    {
        final HeroLook look = play.getLook(player);
        final Shown shown = looks.get(player);
        int flags = play.isIn(player) ? ShownHero.IN : 0;
        flags |= look.right ? ShownHero.RIGHT : 0;
        flags |= look.hidden ? ShownHero.HIDDEN : 0;
        flags |= look.hanging ? ShownHero.HANGING : 0;
        flags |= look.swallowed ? ShownHero.SWALLOWED : 0;
        flags |= look.carried ? ShownHero.CARRIED : 0;
        shown.set(ShownHero.FLAGS, flags);
        shown.set(ShownHero.PICTURE, look.picture);
        shown.set(ShownHero.TRAIL, look.trail);
        shown.set(ShownHero.SWORD, look.sword);
        shown.set(ShownHero.SINK, (int) Math.round(Scale.toPixels(look.sink) * ShownHero.PART));
        shown.set(ShownHero.MOUNT, look.mount);
        shown.set(ShownHero.MOUNT_OFFSET, look.mountOffset);
        shown.set(ShownHero.AWAITED, play.getArrivals().getMissing(player));

        final Transformable place = play.getPlace(player);
        final Shown shownPlace = places.get(player);
        shownPlace.set(ShownHero.COLUMN, HeroPlace.getColumn(place.getX()));
        shownPlace.set(ShownHero.LINE, HeroPlace.getDrawnLine(place.getY(), place.getHeight(), look.standing));

        play.getPanel(player).copyTo(stock);
        final Shown panel = shownPanels.get(player);
        panel.set(ShownHero.HEARTS, stock.getHearts());
        panel.set(ShownHero.HIT_POINTS, stock.getHitPoints());
        panel.set(ShownHero.LIVES, stock.getLives());
        panel.set(ShownHero.CRYSTALS, stock.getCrystals());
        panel.set(ShownHero.SWORD_SHOWN, stock.getSword());
        panel.set(ShownHero.PANEL_FLAGS, stock.hasAmulet() ? ShownHero.AMULET : 0);
    }

    /**
     * Write the cells of the map changed since the last step, all of them after a change of the map.
     */
    private void writeCells()
    {
        final StageLevel stage = play.getStage();
        if (version != stage.getVersion())
        {
            version = stage.getVersion();
            cells.values().forEach(id -> world.remove(id.longValue()));
            cells.clear();
            tiles.clear();
            sentCells = 0;
        }
        final StageCells changed = stage.getCells();
        final int width = stage.getMap().getWidth();
        while (sentCells < changed.getChangeCount())
        {
            final int cell = changed.getChange(sentCells);
            final long id = world.create(ShownMap.OBJECT);
            final Shown shown = world.add(id, ShownMap.CELL);
            shown.set(ShownMap.CELL_VERSION, version);
            shown.set(ShownMap.CELL_COLUMN, cell % width);
            shown.set(ShownMap.CELL_ROW, cell / width);
            cells.put(Integer.valueOf(cell), Long.valueOf(id));
            tiles.put(Integer.valueOf(cell), shown);
            sentCells++;
        }
        for (final Map.Entry<Integer, Shown> entry : tiles.entrySet())
        {
            final int cell = entry.getKey().intValue();
            entry.getValue().set(ShownMap.CELL_TILE, changed.getTile(cell % width, cell / width));
        }
    }
}
