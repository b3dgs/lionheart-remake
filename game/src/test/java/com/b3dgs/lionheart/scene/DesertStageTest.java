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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the Desert in play (docs/remake/desert.md): its three stages, their objects, their places, their themes, the
 * quicksand and the story set.
 */
final class DesertStageTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of a landing. */
    private static final int LAND = 30;
    /** Steps of a drowning, to the restart. */
    private static final int DROWN = 200;
    /** Tolerance of a position, m. */
    private static final double TOLERANCE = 0.1;
    /** Folder of the stages. */
    private static final String LEVELS = "worlds/desert/levels/";
    /** Name of a level file. */
    private static final String LEVEL = "level.json";
    /** Name of the placement files. */
    private static final String PLACEMENT = "placement.json";
    /** Type of the scarab. */
    private static final int SCARAB = 3;
    /** Type of the scorpion. */
    private static final int SCORPION = 105;
    /** Type of the worm. */
    private static final int WORM = 106;
    /** Type of the vulture. */
    private static final int VULTURE = 107;
    /** Type of the boss. */
    private static final int BOSS = 108;
    /** Name of the first stage. */
    private static final String FIRST = "d-1";
    /** Width of the original view. */
    private static final int ORIGINAL_WIDTH = 280;
    /** Height of the original view. */
    private static final int ORIGINAL_HEIGHT = 208;
    /** Width of the wide view. */
    private static final int WIDE_WIDTH = 426;
    /** The theme of the first stage. */
    private static final String THEME_FILE = "worlds/desert/theme/d-1-dawn.json";
    /** A theme of the first stage beside its pictures, written by a test. */
    private static final String PIT_THEME = "worlds/desert/theme/d-1-pit.json";
    /** Middle of the hero over the pit of quicksand of d-1 (columns 32 to 42), m. */
    private static final double PIT_MIDDLE = 37.0;
    /** Feet of the hero placed just over the quicksand, its surface 3 m over the bottom of the map, m. */
    private static final double PIT_FEET = 3.5;
    /** Steps after the place: the hero sinks, the camera follows him down, he has not drowned yet. */
    private static final int PIT_STEPS = 30;

    /** The input of the player, no key pressed. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Get the folder of a stage.
     * 
     * @param stage The name of the stage.
     * @return The folder.
     */
    private static String getFolder(String stage)
    {
        return LEVELS + stage + "/";
    }

    /**
     * Get the key of the file of a stage.
     * 
     * @param stage The name of the stage.
     * @return The key.
     */
    private static ResourceKey getKey(String stage)
    {
        return new ResourceKey(getFolder(stage) + "stage.json");
    }

    /**
     * Create the play of a stage.
     * 
     * @param stage The name of the stage.
     * @param levels The levels.
     * @return The play.
     */
    private static StagePlay create(String stage, String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(getKey(stage), levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without action.
     * 
     * @param play The play.
     * @param count The steps.
     */
    private void step(StagePlay play, int count)
    {
        for (int i = 0; i < count; i++)
        {
            inputs.get(0).clear();
            play.step(inputs);
        }
    }

    /**
     * Test the start of each stage in both levels: the hero on the floor under the entry.
     * 
     * @param stage The stage.
     * @param levels The levels.
     * @param x His middle at the start.
     * @param y The floor of the start.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "d-1, normal, 2.5, 6", "d-1, hard, 2.5, 6", "d-2, normal, 2.5, 6", "d-2, hard, 2.5, 6", "d-e, normal, 9.5, 4",
        "d-e, hard, 9.5, 4"
    })
    void testStart(String stage, String levels, double x, double y)
    {
        try (StagePlay play = create(stage, levels))
        {
            assertEquals(new ResourceKey(getFolder(stage) + LEVEL), play.getStage().getFile().level());
            step(play, LAND);
            final Transformable place = play.getPlace(0);
            assertEquals(x, place.getX(), TOLERANCE, "middle of the hero");
            assertEquals(y, place.getY() - place.getHeight() / 2.0, TOLERANCE, "his feet");
            assertFalse(play.isEnded());
        }
    }

    /**
     * Test the objects of each stage: its size, one entry, its checkpoints and exits, and the records of its monsters
     * by kind, and the boss of d-e (type 108).
     * 
     * @param stage The stage.
     * @param width The width of the map, tiles.
     * @param height The height of the map, tiles.
     * @param checkpoints The number of checkpoints.
     * @param exits The number of exits.
     * @param scarabs The records of scarabs, type 3.
     * @param scorpions The records of scorpions, type 105.
     * @param worms The records of worms, type 106.
     * @param vultures The records of vultures, type 107.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "d-1, 112, 20, 1, 1, 2, 2, 1, 2", "d-2, 128, 28, 1, 1, 3, 2, 1, 2", "d-e, 36, 16, 0, 0, 0, 0, 0, 0"
    })
    void testObjects(String stage,
                     int width,
                     int height,
                     int checkpoints,
                     int exits,
                     int scarabs,
                     int scorpions,
                     int worms,
                     int vultures)
    {
        final Level level = new LevelLoader(RESOURCES).load(new ResourceKey(getFolder(stage) + LEVEL));
        assertEquals(width, level.width());
        assertEquals(height, level.height());
        assertEquals(1, level.getEntries().size());
        assertEquals(checkpoints, level.getCheckpoints().size());
        assertEquals(exits, level.getExits().size());
        final List<Integer> types = new ArrayList<>();
        PlacementFile.load(RESOURCES, new ResourceKey(getFolder(stage) + PLACEMENT))
                     .records()
                     .forEach(placed -> types.add(Integer.valueOf(placed.getType())));
        assertEquals(scarabs, Collections.frequency(types, Integer.valueOf(SCARAB)));
        assertEquals(scorpions, Collections.frequency(types, Integer.valueOf(SCORPION)));
        assertEquals(worms, Collections.frequency(types, Integer.valueOf(WORM)));
        assertEquals(vultures, Collections.frequency(types, Integer.valueOf(VULTURE)));
        final int bosses = "d-e".equals(stage) ? 1 : 0;
        assertEquals(bosses, Collections.frequency(types, Integer.valueOf(BOSS)));
        assertEquals(scarabs + scorpions + worms + vultures + bosses, types.size());
    }

    /**
     * Test the walks of the monsters (docs/remake/desert.md, "Actors"): under the middle of a scarab, a scorpion and
     * a worm, at each pixel of its walk, flat ground at the height of its feet that does not hurt, so that it never
     * walks into the thorns or the quicksand; a vulture dives no deeper than the line of the quicksand.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        FIRST, "d-2"
    })
    void testWalks(String stage)
    {
        try (StagePlay play = create(stage, StageStart.NORMAL))
        {
            step(play, 1);
            final ActorGround ground = play.getActors().getGround();
            for (final Placed placed : PlacementFile.load(RESOURCES, new ResourceKey(getFolder(stage) + PLACEMENT))
                                                    .records())
            {
                final ActorTypeFile file = play.getActors().getSet().getEnemy(placed.getEnemy()).getFile();
                final double feet = placed.getTop() - file.baseLine();
                final int left = (int) Math.round(Scale.toPixels(placed.getX()));
                final int[] walk = switch (placed.getType())
                {
                    case SCARAB -> new int[]
                    {
                        left + 24, placed.getParam(2) * 16 + 24
                    };
                    case SCORPION -> new int[]
                    {
                        placed.getParam(2), placed.getParam(3)
                    };
                    case WORM -> new int[]
                    {
                        left + 40, left + 40
                    };
                    default -> null;
                };
                if (walk == null)
                {
                    final double lowest = placed.getTop() - file.baseLine() - Scale.toMeters(placed.getParam(3));
                    assertTrue(lowest > ground.getWater(), stage + " " + placed);
                    continue;
                }
                for (int x = walk[0]; x <= walk[1]; x++)
                {
                    final String where = stage + " " + placed.getType() + " at " + x;
                    assertTrue(ground.find(Scale.toMeters(x), feet + Scale.toMeters(16.0), 3), where);
                    assertEquals(feet, ground.getHeight(), 1.0E-6, where);
                    assertEquals(ActorGround.FLAT, ground.getValue(), where);
                    assertFalse(ground.isHurting(), where);
                }
            }
        }
    }

    /**
     * Test the exits: the hero whose feet are near enough ends the stage, to the next level.
     * 
     * @param stage The stage.
     * @param x The place of the hero.
     * @param y His feet.
     * @param next The next stage, empty if he is not at the exit.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "d-1, 110.5, 6, d-2", "d-1, 104, 6, ''", "d-2, 126.5, 5, d-e", "d-2, 120, 5, ''"
    })
    void testExit(String stage, double x, double y, String next)
    {
        try (StagePlay play = create(stage, StageStart.NORMAL))
        {
            step(play, 1);
            play.place(0, x, y);
            step(play, 1);
            assertEquals(!next.isEmpty(), play.isEnded());
            if (next.isEmpty())
            {
                assertNull(play.getExit());
            }
            else
            {
                assertEquals(new ResourceKey(getFolder(next) + LEVEL), play.getExit().level());
            }
        }
    }

    /**
     * Test the quicksand: a hero who sinks in it dies with the sound of the water, then starts again.
     */
    @Test
    void testQuicksand()
    {
        try (StagePlay play = create(FIRST, StageStart.NORMAL))
        {
            step(play, LAND);
            play.place(0, 2.5, -2.0);
            boolean heard = false;
            for (int i = 0; i < DROWN && play.getRestarts(0) == 0; i++)
            {
                step(play, 1);
                heard |= play.getLog().isHeard(13);
            }
            assertTrue(heard, "sound of the water");
            assertEquals(1, play.getRestarts(0));
        }
    }

    /**
     * Test the themes: the one each stage file names, and the nine themes the editor can name, all read.
     */
    @Test
    void testThemes()
    {
        final String[] stages =
        {
            FIRST, "d-2", "d-e"
        };
        final String[] themes =
        {
            "dawn", "day", "dusk"
        };
        for (int i = 0; i < stages.length; i++)
        {
            assertEquals(new ResourceKey("worlds/desert/theme/" + stages[i] + "-" + themes[i] + ".json"),
                         StageFile.load(RESOURCES, getKey(stages[i])).theme());
            for (final String theme : themes)
            {
                final ThemeParts parts = ThemeParts.load(RESOURCES,
                                                         new ResourceKey("worlds/desert/theme/" + stages[i] + "-"
                                                                         + theme + ".json"));
                assertNotNull(parts.water(), theme);
                assertNotNull(parts.light(), theme);
                assertNotNull(parts.ground(), theme);
                assertEquals(3, parts.layers().list().size(), theme);
            }
        }
    }

    /**
     * Test the story set: third of the launcher, its stages in their order, the third sword at a new game, its end
     * without the ending of the game.
     */
    @Test
    void testStory()
    {
        assertEquals("desert", StoryIndex.load(RESOURCES).getNames().get(2));
        final StoryFile original = StoryFile.load(RESOURCES, StoryIndex.getKey("lionheart"));
        final StoryFile story = StoryFile.load(RESOURCES, StoryIndex.getKey("desert"));
        assertFalse(story.ending());
        assertEquals(original.difficulties(), story.difficulties());
        assertEquals(Stock.SWORD_NEW_GAME, original.sword());
        assertEquals(3, story.sword());

        final StoryRun run = new StoryRun(story, DifficultyFile.load(RESOURCES, story.difficulties().get(1)));
        assertEquals(3, run.getSword());
        assertEquals(getKey(FIRST), run.getStage().stage());
        run.follow(run.chooseLink(new ResourceKey(getFolder("d-2") + LEVEL), id -> getLevel(story, id)));
        assertEquals(getKey("d-2"), run.getStage().stage());
        run.follow(run.chooseLink(new ResourceKey(getFolder("d-e") + LEVEL), id -> getLevel(story, id)));
        assertEquals(getKey("d-e"), run.getStage().stage());
        assertFalse(run.isEnded());
        run.followBossVictory();
        assertTrue(run.isEnded());
        assertEquals(List.of(FIRST, "d-2", "d-e"), story.cheats());
    }

    /**
     * Get the level of a stage of a story.
     * 
     * @param story The story.
     * @param id The id of the stage.
     * @return The key of its level.
     */
    private static ResourceKey getLevel(StoryFile story, String id)
    {
        return StageFile.load(RESOURCES, story.getStage(id).stage()).level();
    }

    /**
     * Test the frames of the start of the first stage in the three themes and the three views: drawn with many
     * colours. With the system property {@value StageFramesTest#FRAMES} naming a folder, they are written there.
     * 
     * @param theme The theme.
     * @param view The view.
     * @throws IOException If a frame cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "dawn, ORIGINAL", "dawn, BASE", "dawn, WIDE", "day, ORIGINAL", "day, BASE", "day, WIDE", "dusk, ORIGINAL",
        "dusk, BASE", "dusk, WIDE"
    })
    void testFrames(String theme, ViewMode view) throws IOException
    {
        final ViewSize size = switch (view)
        {
            case ORIGINAL -> view.size(ORIGINAL_WIDTH, ORIGINAL_HEIGHT);
            case BASE -> SIZE;
            case WIDE -> new ViewSize(WIDE_WIDTH, SIZE.height());
        };
        final MemoryProvider memory = new MemoryProvider();
        final ResourceKey key = new ResourceKey(getFolder(FIRST) + "stage-" + theme + ".json");
        final String stage = new String(RESOURCES.readBytes(getKey(FIRST), Integer.MAX_VALUE), StandardCharsets.UTF_8);
        try (OutputStream output = memory.openWrite(key))
        {
            output.write(stage.replace("d-1-dawn.json", "d-1-" + theme + ".json").getBytes(StandardCharsets.UTF_8));
        }
        final Resources resources = Game.createResources(memory);
        try (DrawnStage drawn = new DrawnStage(key,
                                               size,
                                               services -> new PlayServices(resources,
                                                                            services.textures(),
                                                                            services.strings(),
                                                                            services.audio(),
                                                                            services.quit(),
                                                                            services.touch(),
                                                                            services.developer(),
                                                                            services.saves(),
                                                                            services.menus(),
                                                                            services.pointer(),
                                                                            services.safeArea(),
                                                                            services.workers())))
        {
            drawn.step(LAND);
            final int[] pixels = drawn.draw(1.0);
            drawn.write(pixels, "d-1-" + theme + "-" + view.name().toLowerCase(java.util.Locale.ROOT) + ".png");
            final Set<Integer> colors = new HashSet<>();
            for (final int pixel : pixels)
            {
                colors.add(Integer.valueOf(pixel & 0xFFFFFF));
            }
            assertTrue(colors.size() > 16, colors.size() + " colours");
        }
    }

    /**
     * Test the waves and the bubbles of the quicksand in a frame of the pit of d-1 (docs/remake/desert.md,
     * "Quicksand"): the same frame drawn without the bubbles of the theme, then also without its pictures of waves
     * (those of the game), differs only in the band of the waves and of the bubbles, which shows the pictures of the
     * Desert. With the system property {@value StageFramesTest#FRAMES} naming a folder, the frame is written there.
     * 
     * @throws IOException If a frame cannot be written.
     */
    @Test
    void testWavesAndBubbles() throws IOException
    {
        final String theme = new String(RESOURCES.readBytes(new ResourceKey(THEME_FILE), Integer.MAX_VALUE),
                                        StandardCharsets.UTF_8);
        final int bubbles = theme.indexOf(",\n    \"bubbles\"");
        final int waves = theme.indexOf(",\n    \"waves\"");
        assertTrue(waves > 0 && bubbles > waves, "members of the water");
        final String withoutBubbles = theme.substring(0, bubbles) + theme.substring(theme.indexOf('}', bubbles) + 1);
        final String plain = theme.substring(0, waves) + theme.substring(theme.indexOf('}', bubbles) + 1);
        final int[] drawn = drawPit(theme, "d-1-pit.png");
        final int[] noBubbles = drawPit(withoutBubbles, null);
        final int[] gameWaves = drawPit(plain, null);
        final int[] waveLines = getChangedLines(noBubbles, gameWaves);
        assertTrue(waveLines[0] >= 0, "the waves of the Desert are drawn");
        assertTrue(waveLines[1] - waveLines[0] < 16, waveLines[0] + " to " + waveLines[1]);
        final int[] bubbleLines = getChangedLines(drawn, noBubbles);
        assertTrue(bubbleLines[0] >= 0, "a bubble is drawn");
        assertTrue(bubbleLines[0] >= waveLines[0] - 3 && bubbleLines[1] < waveLines[0] + 13,
                   bubbleLines[0] + " to " + bubbleLines[1]);
    }

    /**
     * Draw the pit of quicksand of d-1 with a theme, the hero sinking in it.
     * 
     * @param theme The text of the theme file.
     * @param name The name of the frame written, {@code null} for none.
     * @return The pixels.
     * @throws IOException If a file cannot be written.
     */
    private int[] drawPit(String theme, String name) throws IOException
    {
        final MemoryProvider memory = new MemoryProvider();
        final String folder = getFolder(FIRST);
        final ResourceKey key = new ResourceKey(folder + "stage-pit.json");
        final String stage = new String(RESOURCES.readBytes(getKey(FIRST), Integer.MAX_VALUE), StandardCharsets.UTF_8);
        try (OutputStream output = memory.openWrite(key))
        {
            output.write(stage.replace(THEME_FILE, PIT_THEME).getBytes(StandardCharsets.UTF_8));
        }
        try (OutputStream output = memory.openWrite(new ResourceKey(PIT_THEME)))
        {
            output.write(theme.getBytes(StandardCharsets.UTF_8));
        }
        final Resources resources = Game.createResources(memory);
        try (DrawnStage drawn = new DrawnStage(key,
                                               SIZE,
                                               services -> new PlayServices(resources,
                                                                            services.textures(),
                                                                            services.strings(),
                                                                            services.audio(),
                                                                            services.quit(),
                                                                            services.touch(),
                                                                            services.developer(),
                                                                            services.saves(),
                                                                            services.menus(),
                                                                            services.pointer(),
                                                                            services.safeArea(),
                                                                            services.workers())))
        {
            drawn.step(LAND);
            drawn.getPlay().place(0, PIT_MIDDLE, PIT_FEET);
            drawn.step(PIT_STEPS);
            final int[] pixels = drawn.draw(1.0);
            if (name != null)
            {
                drawn.write(pixels, name);
            }
            return pixels;
        }
    }

    /**
     * Get the first and the last line where two frames differ.
     * 
     * @param first The first frame.
     * @param second The second frame.
     * @return The lines, {@code -1} if they are the same.
     */
    private static int[] getChangedLines(int[] first, int[] second)
    {
        int top = -1;
        int bottom = -1;
        for (int i = 0; i < first.length; i++)
        {
            if (first[i] != second[i])
            {
                final int line = i / SIZE.width();
                top = top < 0 ? line : top;
                bottom = line;
            }
        }
        return new int[]
        {
            top, bottom
        };
    }
}
