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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the tool that finds a playtest, on the test world.
 */
final class PlaytestSearchTest
{
    /** The test stage. */
    private static final String STAGE = "worlds/test/levels/moves/stage.json";
    /** The stage that switches to its boss part in place. */
    private static final ResourceKey IN_PLACE = new ResourceKey("worlds/world-4/levels/4-1/stage.json");
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Most steps to wait for an event. */
    private static final int WAIT = 200;

    /**
     * Step a play with no key until a condition holds or the steps are over.
     * 
     * @param play The play.
     * @param search The search, for the condition.
     * @param secret {@code true} to wait for the secret exit, {@code false} for the boss fight.
     */
    private static void until(StagePlay play, PlaytestSearch search, boolean secret)
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (int i = 0; i < WAIT && !(secret ? search.isSecretExit(play) : search.isBossFight(play)); i++)
        {
            play.step(inputs);
        }
    }

    /**
     * Test that a stage that switches to its boss part in place (4_1) goes on in boss mode after the switch, and that
     * its secret exit is a loss, not a target.
     */
    @Test
    void testInPlaceGoesOnAfterSwitch()
    {
        final PlaytestSearch search = new PlaytestSearch(IN_PLACE, StageStart.NORMAL, SIZE, 1L);
        search.prepare();
        assertEquals(23, search.getTargets(), "the checkpoints, not the secret exit");
        try (StagePlay play = RouteSearch.create(IN_PLACE, SIZE))
        {
            assertFalse(search.isBossFight(play));
            play.place(0, 867.0, 19.0);
            until(play, search, false);
            assertTrue(search.isBossFight(play), "the boss part, in place");
            assertFalse(play.isEnded());
            assertFalse(search.failed(play));
        }
        try (StagePlay play = RouteSearch.create(IN_PLACE, SIZE))
        {
            play.place(0, 580.0, 3.0);
            until(play, search, true);
            assertTrue(search.isSecretExit(play));
            assertTrue(search.failed(play), "the secret exit, a loss");
        }
    }

    /**
     * Test that a stage without a boss part in place never fights a boss, nor takes a secret exit: its exit is a
     * target.
     */
    @Test
    void testStageWithoutInPlace()
    {
        final PlaytestSearch search = new PlaytestSearch(new ResourceKey(STAGE), StageStart.NORMAL, SIZE, 1L);
        search.prepare();
        try (StagePlay play = RouteSearch.create(new ResourceKey(STAGE), SIZE))
        {
            assertFalse(search.isBossFight(play));
            assertFalse(search.isSecretExit(play));
        }
    }

    /**
     * Test that the tool writes a playtest the reader accepts, and that it repairs it back.
     * 
     * @param dir The temporary folder.
     * @throws IOException If a file fails.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If the search fails.
     */
    @Test
    void testWritesReadablePlaytest(@TempDir Path dir) throws IOException, InterruptedException, ExecutionException
    {
        final Path out = dir.resolve("found.json");
        PlaytestSearch.main(new String[]
        {
            STAGE, "normal", "320x240", "1", "120", out.toString()
        });
        final JsonObject script = new JsonReader().read(Files.readAllBytes(out), out.toString()).asObject();
        assertEquals("lionengine.playtest", script.get("format").asString());
        assertEquals(STAGE, script.get("level").asString());
        assertTrue(script.get("steps").asInt() > 0);
        assertTrue(script.get("input").asArray().size() > 0);

        final PlaytestSearch search = new PlaytestSearch(new ResourceKey(STAGE), "normal", new ViewSize(320, 240), 1L);
        final int[] segs = search.read(out);
        assertEquals((script.get("steps").asInt() + PlaytestSearch.SEG - 1) / PlaytestSearch.SEG, segs.length);
        final Path again = dir.resolve("again.json");
        PlaytestSearch.main(new String[]
        {
            STAGE, "normal", "320x240", "1", "120", again.toString(), out.toString()
        });
        assertTrue(Files.size(again) > 0);
    }
}
