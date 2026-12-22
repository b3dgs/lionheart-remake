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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the rules a stage, its theme and its story give in data, whatever their world: the same stage played with its
 * files and with a changed one (requirements G1 and W1).
 */
final class StageDataTest
{
    /** The resources of the game. */
    private static final Resources GAME = Game.createResources();
    /** The view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Capacity of the buffer of a frame. */
    private static final int CAPACITY = 8192;
    /** Limit of the size of a file, bytes. */
    private static final int MAX_SIZE = 1 << 20;
    /** The start of the rules of a stage file. */
    private static final String RULES = "\"rules\": {";
    /** The first stage. */
    private static final ResourceKey FIRST = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** A stage with plants. */
    private static final ResourceKey PLANTS = new ResourceKey("worlds/world-1/levels/1-2/stage.json");
    /** The theme of the stage with plants. */
    private static final ResourceKey PLANTS_THEME = new ResourceKey("worlds/world-1/theme/1-2.json");
    /** The middle of the hero near the plants, m. */
    private static final double PLANTS_X = 376.0;
    /** The feet of the hero near the plants, m. */
    private static final double PLANTS_FEET = 30.0;
    /** A stage whose boss fights in its map. */
    private static final ResourceKey CAVE = new ResourceKey("worlds/world-4/levels/4-1/stage.json");
    /** A point of the start of the boss fight of 4-1, m. */
    private static final double CAVE_X = 867.0;
    /** The feet at this point, m. */
    private static final double CAVE_FEET = 19.0;
    /** The boss part of 1-3, a stage file of its own. */
    private static final ResourceKey BOSS_PART = new ResourceKey("worlds/world-1/levels/1-e/stage.json");
    /** The secret stage of the amulet. */
    private static final ResourceKey SECRET = new ResourceKey("worlds/world-8/levels/8-1/stage.json");
    /** The middle of the hero at the amulet, m. */
    private static final double AMULET_X = 287.5;
    /** The feet of the hero at the amulet, m. */
    private static final double AMULET_FEET = 45.0;
    /** The story. */
    private static final ResourceKey STORY = new ResourceKey("stories/lionheart/story.json");
    /** Most steps until a switch. */
    private static final int WAIT = 200;

    /** The backend, which keeps the index maps. */
    private final RecordingBackend backend = new RecordingBackend();
    /** The images. */
    private ImageCache cache;

    /**
     * Get the resources of the game with a file changed by its override.
     * 
     * @param key The file.
     * @param from The text to change, a regular expression that must be in the file.
     * @param to The text that replaces its first place.
     * @return The resources.
     * @throws IOException If the override cannot be written.
     */
    private static Resources change(ResourceKey key, String from, String to) throws IOException
    {
        final String text = new String(GAME.readBytes(key, MAX_SIZE), StandardCharsets.UTF_8);
        final String changed = text.replaceFirst(from, to);
        assertNotEquals(text, changed, from);
        final MemoryProvider provider = new MemoryProvider();
        try (OutputStream output = provider.openWrite(DataFiles.getOverride(key)))
        {
            output.write(changed.getBytes(StandardCharsets.UTF_8));
        }
        return new Resources(provider, new ClassPathProvider(Game.class.getClassLoader(), Game.RESOURCES));
    }

    /**
     * Get the resources of the game with members added to the rules of a stage file.
     * 
     * @param stage The stage file.
     * @param members The members.
     * @return The resources.
     * @throws IOException If the override cannot be written.
     */
    private static Resources addRules(ResourceKey stage, String members) throws IOException
    {
        return change(stage, "\"rules\": \\{", RULES + members + ",");
    }

    /**
     * Create the play of a stage alone, from its start.
     * 
     * @param resources The resources.
     * @param stage The stage file.
     * @return The play.
     */
    private StagePlay play(Resources resources, ResourceKey stage)
    {
        cache = new ImageCache(resources, backend);
        return new StagePlay(resources,
                             new SheetGroup(cache),
                             new StageStart(stage, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(resources, Strings.REFERENCE));
    }

    /**
     * Run steps with an action held or none.
     * 
     * @param play The play.
     * @param count The steps.
     * @param held The action, {@code null} for none.
     */
    private static void step(StagePlay play, int count, Action held)
    {
        for (int i = 0; i < count; i++)
        {
            final ActionFrame input = new ActionFrame(Actions.LIST);
            if (held != null)
            {
                input.setDigital(held, true, i == 0, false);
            }
            play.step(new ArrayList<>(List.of(input)));
        }
    }

    /**
     * Draw a play and read what is drawn while its index maps are alive.
     * 
     * @param <T> The type of what is read.
     * @param play The play.
     * @param resources The resources.
     * @param reader Reads the commands drawn.
     * @return What is read.
     */
    private <T> T draw(StagePlay play, Resources resources, Function<List<RecordedCommand>, T> reader)
    {
        final CommandBuffer commands = new CommandBuffer(SIZE.width(), SIZE.height(), CAPACITY);
        try (PlayDrawing drawing = new PlayDrawing(play,
                                                   resources,
                                                   cache,
                                                   new SheetGroup(cache),
                                                   backend,
                                                   SIZE.height()))
        {
            drawing.step();
            drawing.render(commands, 0.0);
            backend.present(commands);
            return reader.apply(backend.getLastFrame());
        }
    }

    /**
     * Count the commands of the hero for a pushed hero, at a step where he is hidden if he blinks.
     * 
     * @param resources The resources.
     * @return The commands on his layer.
     */
    private long countPushedHero(Resources resources)
    {
        try (StagePlay play = play(resources, FIRST))
        {
            step(play, 1, null);
            play.getHeroes().get(play.getHero(0)).setPushed(PlayDrawing.BLINK * 2);
            final Function<List<RecordedCommand>, Long> count = drawn -> Long.valueOf(drawn.stream()
                .filter(command -> command.getLayer() == StagePicture.LAYER_HERO)
                .count());
            return draw(play, resources, count).longValue();
        }
    }

    /**
     * Test the rule {@code blink} (requirement V6): a pushed hero is hidden by steps in a stage that says nothing, and
     * never in one of the same world that says {@code false}.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBlink() throws IOException
    {
        assertEquals(0, countPushedHero(GAME));
        assertTrue(countPushedHero(addRules(FIRST, "\"blink\": false")) > 0);
    }

    /**
     * Get the registers of the silhouettes drawn while every object seen flashes.
     * 
     * @param resources The resources.
     * @return The registers of their pixels.
     */
    private Set<Integer> getFlashRegisters(Resources resources)
    {
        try (StagePlay play = play(resources, PLANTS))
        {
            play.place(0, PLANTS_X, PLANTS_FEET);
            step(play, 2, null);
            final Actors actors = play.getActors();
            for (int i = 0; i < actors.getCount(); i++)
            {
                actors.get(actors.getOrdered(i)).setFlashSteps(1);
            }
            return draw(play, resources, this::readRegisters);
        }
    }

    /**
     * Read the registers of the pictures of the objects.
     * 
     * @param drawn The commands drawn.
     * @return The registers of their pixels.
     */
    private Set<Integer> readRegisters(List<RecordedCommand> drawn)
    {
        final Set<Integer> registers = new TreeSet<>();
        for (final RecordedCommand command : drawn)
        {
            if (command.getLayer() == StagePicture.LAYER_OBJECTS)
            {
                for (final byte slot : backend.getSlots(command.getIndexMap()))
                {
                    registers.add(Integer.valueOf(slot));
                }
            }
        }
        registers.remove(Integer.valueOf(0));
        return registers;
    }

    /**
     * Test the member {@code flash} of a theme: the register of the silhouettes, 1 in 1-2, 17 when its theme says so
     * and 1 again when it names none.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testFlash() throws IOException
    {
        final String flash = "\"flash\": 1,";
        assertEquals(Set.of(Integer.valueOf(1)), getFlashRegisters(GAME));
        assertEquals(Set.of(Integer.valueOf(17)), getFlashRegisters(change(PLANTS_THEME, flash, "\"flash\": 17,")));
        assertEquals(Set.of(Integer.valueOf(1)), getFlashRegisters(change(PLANTS_THEME, flash, "")));
    }

    /**
     * Run a step of the simulation alone, so that the song asked for is not taken by the music of the play.
     * 
     * @param play The play.
     * @return The song asked for in the step, {@code null} for none.
     */
    private static Track simulate(StagePlay play)
    {
        play.getSimulation().step(Scale.STEP_SECONDS, new ArrayList<>(List.of(new ActionFrame(Actions.LIST))));
        return play.getBossSwitch().takeSong();
    }

    /**
     * Play a stage until its switch to the boss fight, then win.
     * 
     * @param resources The resources.
     * @param stage The stage file.
     * @param x The place of the hero that starts the fight, m, not a number for his start.
     * @param feet The feet of the hero there, m.
     * @return The music of the fight, then the jingle of the defeat, each {@code null} for none.
     */
    private Track[] playBoss(Resources resources, ResourceKey stage, double x, double feet)
    {
        try (StagePlay play = play(resources, stage))
        {
            if (!Double.isNaN(x))
            {
                play.place(0, x, feet);
            }
            final BossSwitch boss = play.getBossSwitch();
            for (int i = 0; i < WAIT && !boss.isSwitched(); i++)
            {
                step(play, 1, null);
            }
            assertTrue(boss.isSwitched());
            BossPart.get(play.getActors()).win(1);
            final Track jingle = simulate(play);
            for (int i = 0; i < WAIT && !boss.isEnded(); i++)
            {
                step(play, 1, null);
            }
            assertTrue(boss.isEnded(), "the victory needs no jingle");
            return new Track[]
            {
                boss.getMusic(), jingle
            };
        }
    }

    /**
     * Test the rules {@code bossMusic} and {@code victoryMusic} of a boss that fights in the map of its stage: the
     * songs of the file of 4-1, others in the same world, none.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBossInPlaceSongs() throws IOException
    {
        final String songs = "(?s),\\s*\"bossMusic\".*\"victorySong\": 2";
        assertArrayEquals(new Track[]
        {
            new Track("1-e", 0), new Track("1-e", 2)
        }, playBoss(GAME, CAVE, CAVE_X, CAVE_FEET));
        assertArrayEquals(new Track[]
        {
            new Track("6-e", 0), new Track("7-x", 3)
        }, playBoss(change(CAVE, songs, ", \"bossMusic\": \"6-e\", \"victoryMusic\": \"7-x\", \"victorySong\": 3"),
                    CAVE,
                    CAVE_X,
                    CAVE_FEET));
        assertArrayEquals(new Track[]
        {
            null, null
        }, playBoss(change(CAVE, songs, ""), CAVE, CAVE_X, CAVE_FEET), "the music of the stage goes on");
    }

    /**
     * Test the rule {@code victoryMusic} of a boss part with a stage file of its own: the file of the part gives it,
     * not the stage it is played in.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testBossPartSongs() throws IOException
    {
        final Track music = new Track("1-e", 0);
        assertArrayEquals(new Track[]
        {
            music, new Track("1-e", 2)
        }, playBoss(GAME, BOSS_PART, Double.NaN, 0.0));
        final Resources silent = change(BOSS_PART, ",\\s*\"victoryMusic\": \"1-e\",\\s*\"victorySong\": 2", "");
        assertArrayEquals(new Track[]
        {
            music, null
        }, playBoss(silent, BOSS_PART, Double.NaN, 0.0));
    }

    /**
     * Pick the amulet of 8-1 up.
     * 
     * @param resources The resources.
     * @return The jingle asked for, {@code null} for none.
     */
    private Track pickAmulet(Resources resources)
    {
        try (StagePlay play = play(resources, SECRET))
        {
            play.place(0, AMULET_X, AMULET_FEET);
            Track jingle = null;
            for (int i = 0; i < WAIT && (jingle == null || !play.getStock(0).hasAmulet()); i++)
            {
                play.getStock(0).setHitPoints(play.getStock(0).getHearts());
                jingle = simulate(play);
            }
            assertTrue(play.getStock(0).hasAmulet());
            return jingle;
        }
    }

    /**
     * Test the rule {@code amuletMusic}: the jingle of the file of 8-1, none when it names none.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testAmuletSong() throws IOException
    {
        assertEquals(new Track("8-x", 1), pickAmulet(GAME));
        assertNull(pickAmulet(change(SECRET, ",\\s*\"amuletMusic\": \"8-x\",\\s*\"amuletSong\": 1", "")));
    }

    /**
     * Press a stage key of the cheat mode, then release it.
     * 
     * @param play The play, its cheat mode on.
     * @param key The index of the key.
     * @return The id of the stage to load, {@code null} for none.
     */
    private static String press(StagePlay play, int key)
    {
        step(play, 1, Actions.STAGES.get(key));
        final boolean black = play.isBlack();
        step(play, 1, null);
        final String stage = play.getCheats().takeStage();
        assertEquals(stage != null, black, "a key without stage does nothing");
        return stage;
    }

    /**
     * Test the member {@code cheats} of a story: its two ids for the first two keys, nothing for the others, nothing
     * for every key of a story without it.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testCheatStages() throws IOException
    {
        final String cheats = "(?s),\\s*\"cheats\": \\[.*?\\]";
        try (StagePlay play = play(change(STORY, cheats, ", \"cheats\": [\"7-1\", \"1-1\"]"), FIRST))
        {
            step(play, 1, null);
            play.getCheats().toggle(play);
            step(play, 1, null);
            assertNull(press(play, 2));
            assertEquals("7-1", press(play, 0));
            play.setCheats(play.getCheats());
            assertEquals("1-1", press(play, 1));
        }
        try (StagePlay play = play(change(STORY, cheats, ""), FIRST))
        {
            step(play, 1, null);
            play.getCheats().toggle(play);
            step(play, 1, null);
            for (int i = 0; i < Actions.STAGE_COUNT; i++)
            {
                assertNull(press(play, i));
            }
        }
    }
}
