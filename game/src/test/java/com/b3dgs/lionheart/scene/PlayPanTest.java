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

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link PlayPan}: where an effect is heard, by the views (docs/remake/sound.md, "Stereo", "Two players"), and the
 * sounds of the remake and of the original game.
 */
final class PlayPanTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The wide view. */
    private static final ViewSize WIDE = new ViewSize(426, 240);
    /** Most difference of a pan. */
    private static final double EXACT = 1.0E-6;
    /** The hero is hit, of the highest priority. */
    private static final int HURT = 1;

    /** The play. */
    private StagePlay play;

    /**
     * Close the play.
     */
    @AfterEach
    void close()
    {
        if (play != null)
        {
            play.close();
        }
    }

    /**
     * Start 1-1.
     * 
     * @param players The players.
     * @param plan How the views share the screens.
     */
    private void start(int players, ScreenPlan plan)
    {
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.ofStory(RESOURCES, "1-1"),
                             Actions.createPlayers(players),
                             plan.createViews(WIDE, players, false),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        play.getShown().setOwn(plan.getOwn());
    }

    /**
     * Put the second hero far from the first one.
     */
    private void part()
    {
        play.place(1, SplitScreenTest.FAR, play.getStarts().getStartFeet(SplitScreenTest.FAR, SplitScreenTest.FAR_FEET));
    }

    /**
     * Get the place of a part of the width of a view, at its middle height.
     * 
     * @param view The view.
     * @param part The part, 0 at the left, 1 at the right.
     * @return The column, meters.
     */
    private double column(int view, double part)
    {
        final CameraView numbers = numbers(view);
        return numbers.getLeft() + numbers.getWidth() * part;
    }

    /**
     * Get the numbers of the camera of a view.
     * 
     * @param view The view.
     * @return The numbers.
     */
    private CameraView numbers(int view)
    {
        final CameraView numbers = new CameraView();
        numbers.sample(play.getViews().get(view).getCamera(), 1.0);
        return numbers;
    }

    /**
     * Get the pan of an effect asked at the middle height of a view.
     * 
     * @param pan The pan.
     * @param player The player of an effect of a hero, {@link Event#NONE} for another.
     * @param view The view.
     * @param x The column, meters.
     * @return The pan.
     */
    private double hear(SoundPan pan, int player, int view, double x)
    {
        final AtomicReference<Double> heard = new AtomicReference<>();
        play.getSimulation().getEvents().addListener(event ->
        {
            if (event.getKind() == EventKind.SOUND)
            {
                heard.set(Double.valueOf(pan.getPan(event.getPlayer(), event.getX(), event.getY())));
            }
        });
        final CameraView numbers = numbers(view);
        final double y = numbers.getBottom() + numbers.getHeight() / 2.0;
        if (player == Event.NONE)
        {
            play.getSimulation().getEvents().sound(HURT, x, y);
        }
        else
        {
            play.getSimulation().getEvents().heroSound(player, HURT, x, y);
        }
        play.getSimulation().getEvents().dispatch();
        return heard.get().doubleValue();
    }

    /**
     * Test one player, and two on one view: from the middle to 50 % at the edges of the view, no more beyond, the
     * effects of every hero in the middle.
     * 
     * @param players The players.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        1, 2
    })
    void testOneView(int players)
    {
        start(players, ScreenPlan.SHARED);
        final PlayPan pan = PlayPan.ofDrawn(play.getViews());
        assertEquals(0.0, hear(pan, Event.NONE, 0, column(0, 0.5)), EXACT);
        assertEquals(-0.5, hear(pan, Event.NONE, 0, column(0, 0.0)), EXACT);
        assertEquals(0.5, hear(pan, Event.NONE, 0, column(0, 1.0)), EXACT);
        assertEquals(-0.25, hear(pan, Event.NONE, 0, column(0, 0.25)), EXACT);
        assertEquals(0.5, hear(pan, Event.NONE, 0, column(0, 3.0)), EXACT);
        assertEquals(-0.5, hear(pan, Event.NONE, 0, column(0, -3.0)), EXACT);
        for (int player = 0; player < players; player++)
        {
            assertEquals(0.0, hear(pan, player, 0, column(0, 1.0)), EXACT);
        }
    }

    /**
     * Test a split screen: a source is heard in the view that shows it, or in the one it is nearest to, the effects of
     * both heroes in the middle.
     */
    @Test
    void testSplit()
    {
        start(2, ScreenPlan.SPLIT);
        part();
        final PlayPan pan = PlayPan.ofDrawn(play.getViews());
        for (int view = 0; view < 2; view++)
        {
            assertEquals(-0.5, hear(pan, Event.NONE, view, column(view, 0.0)), EXACT);
            assertEquals(0.25, hear(pan, Event.NONE, view, column(view, 0.75)), EXACT);
            assertEquals(0.0, hear(pan, view, view, column(view, 0.75)), EXACT);
        }
        assertEquals(0.5, hear(pan, Event.NONE, 0, column(0, 1.5)), EXACT, "right of the first view");
        assertEquals(-0.5, hear(pan, Event.NONE, 1, column(1, -0.5)), EXACT, "left of the second view");
    }

    /**
     * Test a network game: each machine hears by the view of its own player, the hero of the other one as any source.
     */
    @Test
    void testNetwork()
    {
        start(2, ScreenPlan.HOST);
        part();
        final PlayPan host = PlayPan.ofDrawn(play.getViews());
        final PlayPan guest = PlayPan.of(play.getViews(), 1);
        final double near = column(1, 0.5);
        assertEquals(0.5, hear(host, Event.NONE, 1, near), EXACT);
        assertEquals(0.0, hear(guest, Event.NONE, 1, near), EXACT);
        assertEquals(0.5, hear(host, 1, 1, play.getPlace(1).getX()), EXACT);
        assertEquals(0.0, hear(guest, 1, 1, column(1, 1.0)), EXACT);
        assertEquals(0.0, hear(host, 0, 0, column(0, 1.0)), EXACT);
        assertEquals(-0.5, hear(guest, 0, 0, play.getPlace(0).getX()), EXACT);
        play.getShown().setOwn(1);
        assertEquals(0.0, hear(host, Event.NONE, 1, near), EXACT, "as drawn by the guest");
    }

    /**
     * Test the sounds of a play by the option "Original game" and on the original display: one voice in the middle
     * there, else two effects together, each on its side.
     */
    @Test
    void testOriginalGame()
    {
        assertEquals(2, count(false, false));
        assertEquals(1, count(true, false));
        assertEquals(1, count(false, true));
    }

    /**
     * Play two effects at the right edge of the view of a play and count those heard together.
     * 
     * @param option The option "Original game".
     * @param display {@code true} for the original display.
     * @return The voices.
     */
    private int count(boolean option, boolean display)
    {
        close();
        start(1, ScreenPlan.SPLIT);
        final Saves saves = new Saves(new MemoryProvider(), new Log());
        saves.loadOptions();
        saves.setOptions(saves.getOptions().change().originalGame(option).build());
        final FakeAudioBackend backend = new FakeAudioBackend(new NoInbox());
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       new AudioSetup(backend, null, RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
        try (Sounds sounds = services.createSounds(display))
        {
            play.getMusic().setSounds(sounds);
            for (int i = 0; i < 2; i++)
            {
                play.getSimulation().getEvents().sound(HURT, column(0, 1.0), numbers(0).getBottom());
                play.getSimulation().getEvents().dispatch();
                sounds.step();
            }
            final double side = option || display ? Audio.CENTER_PAN : SoundPan.MOST;
            for (final Integer voice : backend.getPlayingVoices())
            {
                assertEquals(side, backend.getPan(voice.intValue()), EXACT);
            }
            return backend.getPlayingCount();
        }
    }

    /**
     * An inbox that delivers nothing.
     */
    private static final class NoInbox implements Inbox
    {
        /**
         * Create the inbox.
         */
        NoInbox()
        {
            super();
        }

        @Override
        public boolean post(InboxEvent event)
        {
            return event != null;
        }

        @Override
        public void deliverAll()
        {
            // Nothing is kept.
        }

        @Override
        public long getDroppedCount()
        {
            return 0L;
        }
    }
}
