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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.network.NetworkConditions;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Events;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.stage.Arrivals;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.view.PennantView;

/**
 * Test the play of the host shown by the guest of a network game ({@link PlayWriter} and {@link PlayMirror}): the guest
 * draws what the host draws of the same view, pixel by pixel.
 */
final class PlayMirrorTest
{
    /** What the players hold, by turns. */
    private static final List<List<Action>> HELD = List.of(List.of(Actions.RIGHT),
                                                           List.of(Actions.RIGHT, Actions.JUMP),
                                                           List.of(Actions.RIGHT, Actions.ATTACK),
                                                           List.of(Actions.RIGHT),
                                                           List.of(Actions.LEFT),
                                                           List.of(Actions.DOWN, Actions.ATTACK),
                                                           List.of());

    /** The middle of the volcano of 4-1, m. */
    private static final double VOLCANO_X = 867.0;
    /** The top of the volcano, m. */
    private static final double VOLCANO_FEET = 19.0;
    /** A pixel, m. */
    private static final double PIXEL = 1.0 / 16.0;
    /** Bytes a second that the host may send. */
    private static final double MOST_BYTES = 40_000.0;
    /** The most pixels of a pennant. */
    private static final int PENNANT = PennantView.WIDTH * PennantView.HEIGHT;
    /** The pictures compared in a stage. */
    private static final int PICTURES = 14;

    /**
     * Create the test.
     */
    PlayMirrorTest()
    {
        super();
    }

    /**
     * Test the stages of the story, the bosses and the rides included, played by two heroes who cannot die.
     * 
     * @param id The stage.
     * @throws IOException If a picture cannot be written.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "1-3", "2-1", "2-2", "3-1", "4-1", "5-1", "6-1", "7-1", "8-1"
    })
    void testCoop(String id) throws IOException
    {
        assertEquals(0, play(getStart("lionheart", id), GameKind.COOP, id));
    }

    /**
     * Test the bosses, started from a point of the stage, and the stages of the other stories.
     * 
     * @param story The story.
     * @param id The stage.
     * @param started How its boss part starts, 0 without boss.
     * @throws IOException If a picture cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "lionheart, 1-e, 1", "lionheart, 5-e, 1", "lionheart, 6-e, 1", "lionheart, 7-2, 3", "underworld, u-1, 0",
        "underworld, u-e, 3", "desert, d-1, 0", "desert, d-e, 3", "third-cave, 2-3, 0", "custom, dusk, 0"
    })
    void testBosses(String story, String id, int started) throws IOException
    {
        assertEquals(started, play(getStart(story, id), GameKind.COOP, id));
    }

    /**
     * Test the boss fought in the map of its stage, met at the volcano.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testInPlace() throws IOException
    {
        assertEquals(2, play(getStart("lionheart", "4-1"), GameKind.COOP, "4-1-boss", play ->
        {
            play.place(0, VOLCANO_X, VOLCANO_FEET);
            play.place(1, VOLCANO_X, VOLCANO_FEET);
        }));
    }

    /**
     * Test a hero ready at an exit or at the point of a boss: the guest shows his pennant, and who is awaited, as the
     * host does, then nothing more once both are there.
     * 
     * @param id The stage.
     * @param x The place, meters.
     * @param feet Its height, meters.
     * @throws IOException If a picture cannot be written.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1-1, 326.5, 24", "1-3, 583.5, 8", "4-1, 866.5, 19", "3-2, 441, 11"
    })
    void testReady(String id, double x, double feet) throws IOException
    {
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), getStart("lionheart", id), GameKind.COOP))
        {
            for (int player = 0; player < 2; player++)
            {
                final int ready = player;
                stage.step(1, play -> play.place(ready, x, feet));
                stage.step(60, PlayMirrorTest::protect);
                stage.settle(6);
                final boolean waits = player == 0;
                assertEquals(waits ? 1 : Arrivals.NONE, stage.getPlayed().getArrivals().getMissing(0));
                assertEquals(waits ? 1 : Arrivals.NONE, stage.getShown().getArrivals().getMissing(0));
                assertEquals(Arrivals.NONE, stage.getShown().getArrivals().getMissing(1));
                assertEquals(0, stage.compare(id + "-ready-" + player));
                final int[] before = stage.draw(true);
                stage.getShown().getArrivals().show(0, Arrivals.NONE);
                final int[] after = stage.draw(true);
                final long pennant = IntStream.range(0, before.length).filter(i -> before[i] != after[i]).count();
                assertTrue(waits ? pennant > 30 && pennant <= PENNANT : pennant == 0, "Pennant of " + pennant);
            }
            assertTrue(stage.getPlayed().isEnded() || stage.getPlayed().getBossSwitch().isSwitched());
        }
    }

    /**
     * Test the cheat mode of the host: the flight by the mouse, the earthquake, the black of a stage key and the music
     * off are shown to the guest as they are.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testCheats() throws IOException
    {
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), getStart("lionheart", "1-1"), GameKind.COOP))
        {
            stage.step(1, play ->
            {
                play.getCheats().allow(play, true);
                play.getCheats().toggle(play);
            });
            stage.press(0, List.of(Actions.CONTROL));
            stage.step(1, PlayMirrorTest::protect);
            stage.press(0, List.of());
            stage.step(40, play -> play.getCheats().getFlight().setMotion(0, 3.0, -2.0));
            assertTrue(stage.getPlayed().getCheats().getFlight().isFlying(0));
            stage.settle(6);
            assertEquals(0, stage.compare("cheat-flight"));
            assertFalse(stage.getShownClock().hasTime(), "the clock hidden on both");
            stage.press(0, List.of(Actions.MUSIC, Actions.QUAKE));
            stage.step(1, PlayMirrorTest::protect);
            stage.press(0, List.of());
            stage.step(3, PlayMirrorTest::protect);
            stage.settle(6);
            assertEquals(0, stage.compare("cheat-quake"));
            assertNull(stage.getPlayed().getMusic().getPlayed());
            assertNull(stage.getShown().getMusic().getPlayed());
            stage.press(0, List.of(Actions.STAGES.get(1)));
            stage.step(4, PlayMirrorTest::protect);
            stage.settle(6);
            assertTrue(stage.getPlayed().isBlack() && stage.getShown().isBlack());
            assertEquals(0, stage.compare("cheat-black"));
        }
    }

    /**
     * Test a bad network: the guest still shows the heroes and the actors where the host has them once it rests, and
     * what is sent stays small.
     */
    @Test
    void testBadNetwork()
    {
        final TestNetwork network = new TestNetwork();
        network.setConditions(NetworkConditions.PERFECT.withLatency(0.05, 0.02)
                                                       .withLoss(0.05)
                                                       .withDuplication(0.02)
                                                       .withReordering(0.02)
                                                       .withSeed(5L));
        try (MirroredStage stage = new MirroredStage(network, getStart("lionheart", "1-1"), GameKind.COOP))
        {
            stage.press(0, List.of(Actions.RIGHT));
            stage.press(1, List.of(Actions.RIGHT, Actions.JUMP));
            for (int turn = 0; turn < 20; turn++)
            {
                stage.step(50, PlayMirrorTest::protect);
                assertTrue(stage.getHost().getSentBytes() < MOST_BYTES, () -> "" + stage.getHost().getSentBytes());
                assertEquals(0, stage.getGuest().getWait());
            }
            stage.settle(50);
            for (int player = 0; player < 2; player++)
            {
                assertEquals(stage.getPlayed().getPlace(player).getX(),
                             stage.getShown().getPlace(player).getX(),
                             PIXEL);
                assertEquals(stage.getPlayed().getPlace(player).getY(),
                             stage.getShown().getPlace(player).getY(),
                             PIXEL);
            }
            assertTrue(stage.getPlayed().getPlace(1).getX() > 20.0, "the buttons of the guest arrive");
        }
    }

    /**
     * Test the duel, whose view is shared.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testVersus() throws IOException
    {
        play(getStart("versus", "versus"), GameKind.VERSUS, "versus");
    }

    /**
     * Test the sounds of a guest whose hero is far from the one of the host (docs/remake/sound.md, "Two players"): each
     * on its side in the view of the guest, his own hero in the middle, the one of the host as any other source.
     */
    @Test
    void testSounds()
    {
        final List<String> heard = new ArrayList<>();
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), getStart("lionheart", "1-1"), GameKind.COOP))
        {
            stage.step(1, play -> play.place(1, SplitScreenTest.FAR, SplitScreenTest.FAR_FEET));
            stage.step(6, PlayMirrorTest::protect);
            stage.setEars((effect, pan) -> heard.add(effect + " " + Math.round(pan * 100.0)));
            stage.step(1, play ->
            {
                final CameraView view = new CameraView();
                view.sample(play.getViews().get(1).getCamera(), 1.0);
                final double right = view.getLeft() + view.getWidth();
                final Events events = play.getSimulation().getEvents();
                events.sound(70, right + 1.0, view.getBottom());
                events.sound(71, view.getLeft() + view.getWidth() / 4.0, view.getBottom());
                events.heroSound(1, 72, right, view.getBottom());
                events.heroSound(0, 73, play.getPlace(0).getX(), play.getPlace(0).getY());
            });
            stage.settle(6);
        }
        assertEquals(List.of("70 50", "71 -25", "72 0", "73 -50"), heard);
    }

    /**
     * Get the start of a stage of a story.
     * 
     * @param story The story.
     * @param id The stage.
     * @return The start.
     */
    private static StageStart getStart(String story, String id)
    {
        final ResourceKey key = new ResourceKey("stories/" + story + "/story.json");
        final ResourceKey stage = StoryFile.load(Game.createResources(), key).getStage(id).stage();
        return new StageStart(stage, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false, key);
    }

    /**
     * Play a stage and compare the pictures of both sides.
     * 
     * @param start The start of the stage.
     * @param kind The kind of game.
     * @param name The name of the pictures.
     * @return How the boss part started in the play of the host, 0 without boss.
     * @throws IOException If a picture cannot be written.
     */
    private static int play(StageStart start, GameKind kind, String name) throws IOException
    {
        return play(start, kind, name, PlayMirrorTest::protect);
    }

    /**
     * Play a stage prepared on the side of the host and compare the pictures of both sides.
     * 
     * @param start The start of the stage.
     * @param kind The kind of game.
     * @param name The name of the pictures.
     * @param prepare What is done to the play of the host before its first step.
     * @return How the boss part started in the play of the host, 0 without boss.
     * @throws IOException If a picture cannot be written.
     */
    private static int play(StageStart start, GameKind kind, String name, Consumer<StagePlay> prepare)
            throws IOException
    {
        try (MirroredStage stage = new MirroredStage(new TestNetwork(), start, kind))
        {
            stage.step(1, prepare);
            final RandomSource random = new RandomSource(7L);
            for (int picture = 0; picture < PICTURES; picture++)
            {
                for (int turn = 0; turn < 6; turn++)
                {
                    stage.press(0, HELD.get(random.nextInt(HELD.size())));
                    stage.press(1, HELD.get(random.nextInt(HELD.size())));
                    stage.step(12, PlayMirrorTest::protect);
                }
                stage.settle(6);
                assertEquals(0, stage.compare(name + '-' + picture), name + " picture " + picture);
            }
            assertEquals(stage.getPlayed().getActors().getSteps(), stage.getShown().getActors().getSteps());
            return stage.getPlayed().getBossSwitch().getStarted();
        }
    }

    /**
     * Keep the heroes alive.
     * 
     * @param play The play of the host.
     */
    private static void protect(StagePlay play)
    {
        for (int player = 0; player < play.getPlayerCount(); player++)
        {
            play.getStock(player).setHitPoints(4);
        }
    }
}
