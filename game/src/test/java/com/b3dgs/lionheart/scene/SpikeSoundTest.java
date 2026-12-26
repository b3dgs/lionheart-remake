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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.QueuedInbox;
import com.b3dgs.lionheart.sound.SoundBank;
import com.b3dgs.lionheart.sound.SoundEffect;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the sound of a spike that rises, the same in the worlds 1, 5, 7 and 8 (docs/remake/sound.md, "The spikes"): asked
 * by the spikes of the stages at the step of their rise, in the view only, and played.
 */
final class SpikeSoundTest
{
    /** The effect. */
    private static final int SPIKE = 17;
    /** The type of the spikes. */
    private static final int TYPE = 17;
    /** The step of the rise, from the one that creates the spike (objects-swamp-tower.md, "Type 17: spike"). */
    private static final int RISE = 35;
    /** Most records of a stage. */
    private static final int RECORDS = 1000;
    /** Most steps before a boss part played alone starts, as the airship. */
    private static final int SWITCH = 30;
    /** Meters from a spike to the hero, over it. */
    private static final double OVER = 3.0;
    /** Meters from a spike beside the view to the hero. */
    private static final double AWAY = 13.0;

    /**
     * Find a spike of a stage.
     * 
     * @param spawn The records of the stage.
     * @param enemy The number of the enemy.
     * @return Its first record, {@code null} if it has none.
     */
    private static Placed find(ActorSpawn spawn, int enemy)
    {
        for (int i = 0; i < RECORDS; i++)
        {
            final Placed placed = spawn.find(i);
            if (placed != null && placed.getType() == TYPE && placed.getEnemy() == enemy)
            {
                return placed;
            }
        }
        return null;
    }

    /**
     * Test a spike of 8-1 that rises beside the view, the hero held away from it: it is there and asks nothing.
     */
    @Test
    void testOutOfView()
    {
        final int[] asked = new int[1];
        try (DrawnStage drawn = new DrawnStage(new ResourceKey("worlds/world-8/levels/8-1/stage.json"),
                                               new ViewSize(320, 240),
                                               services -> services))
        {
            final StagePlay play = drawn.getPlay();
            final Placed spike = find(play.getActors().getSpawn(), 22);
            assertNotNull(spike);
            play.getSimulation().getEvents().addListener(event ->
            {
                if (event.getKind() == EventKind.SOUND
                    && event.getValue() == SPIKE
                    && Math.abs(event.getX() - spike.getX()) <= 1.0)
                {
                    asked[0]++;
                }
            });
            for (int step = 0; step < 2 * RISE; step++)
            {
                play.place(0, spike.getX() - AWAY, spike.getTop() + OVER);
                drawn.step(1);
            }
            final long id = play.getActors().getSpawn().getObject(spike.getRecord());
            assertNotEquals(World.NO_OBJECT, id, "it is there");
            assertFalse(play.getActors().get(id).isVisible(), "out of the view");
        }
        assertEquals(0, asked[0]);
    }

    /**
     * Test the first spike of each kind in the stages that have some, the hero held over it from the start: one effect
     * is asked at the step of its rise, at its place, none before, and it is heard at once, its own sample.
     * 
     * @param stage The stage.
     * @param enemy The number of its spike.
     * @param module The module of its music.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "world-1/levels/1-2, 20, 1-x", "world-1/levels/1-3, 20, 1-x", "world-1/levels/swamp, 20, 1-x",
        "world-5/levels/airship-boss, 34, 5-x", "world-7/levels/7-1, 1, 7-x", "world-7/levels/tower, 1, 7-x",
        "world-8/levels/8-1, 21, 8-x", "world-8/levels/8-1, 22, 8-x", "world-8/levels/secret, 21, 8-x"
    })
    void testRise(String stage, int enemy, String module)
    {
        final Resources resources = Game.createResources();
        final SoundEffect effect = SoundBank.load(resources).get(module, SPIKE);
        assertNotNull(effect);
        assertEquals(new ResourceKey("sounds/1-x/sample-23.wav"), effect.file());
        assertEquals(15, effect.lock());
        assertEquals(0, effect.priority());
        final FakeAudioBackend audio = new FakeAudioBackend(new QueuedInbox());
        final ResourceKey key = new ResourceKey("worlds/" + stage + "/stage.json");
        final List<Integer> asked = new ArrayList<>();
        try (DrawnStage drawn = new DrawnStage(key, new ViewSize(426, 240), services -> services);
             Sounds sounds = new AudioSetup(audio, null, resources).createSounds())
        {
            final StagePlay play = drawn.getPlay();
            play.getMusic().setSounds(sounds);
            for (int i = 0; i < SWITCH && find(play.getActors().getSpawn(), enemy) == null; i++)
            {
                drawn.step(1);
            }
            final Placed spike = find(play.getActors().getSpawn(), enemy);
            assertNotNull(spike);
            final int[] now = new int[1];
            play.getSimulation().getEvents().addListener(event ->
            {
                if (event.getKind() == EventKind.SOUND
                    && event.getValue() == SPIKE
                    && Math.abs(event.getX() - spike.getX()) <= 1.0)
                {
                    asked.add(Integer.valueOf(now[0]));
                }
            });
            for (int step = 0; step <= RISE; step++)
            {
                now[0] = step;
                play.place(0, spike.getX(), spike.getTop() + OVER);
                final int before = audio.getPlayed().size();
                drawn.step(1);
                assertTrue(step < RISE || audio.getPlayed().size() == before + 1, "heard");
            }
        }
        assertEquals(List.of(Integer.valueOf(RISE)), asked);
    }
}
