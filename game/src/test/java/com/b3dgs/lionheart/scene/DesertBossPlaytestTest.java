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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtest of the stage of the boss of the Desert (docs/remake/desert.md, "Boss"), from its start to the end
 * of the celebration of the victory: the giant of bones beaten with the first sword, no restart, the story set ended.
 */
final class DesertBossPlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The playtest. */
    private static final ResourceKey SCRIPT = new ResourceKey("playtests/stage-d-e.json");
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /**
     * Test that the script beats the boss.
     */
    @Test
    void testScriptBeatsTheBoss()
    {
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(SCRIPT, MAX_SCRIPT), SCRIPT.path())
                                                  .asObject();
        final ResourceKey level = new ResourceKey(script.get("level").asString());
        assertEquals(new ResourceKey("worlds/desert/levels/d-e/stage.json"), level);
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(level, SIZE)))
        {
            for (final RouteSearch.Hold hold : RouteSearch.read(script))
            {
                run.play(hold);
            }
            final StagePlay play = run.getPlay();
            assertTrue(BossPart.get(play.getActors()).isVictory());
            assertTrue(play.getBossSwitch().isEnded());
            assertTrue(play.isEnded());
            assertEquals(0, play.getRestarts(0));
            assertTrue(play.getSimulation().getStepCount() <= script.get("steps").asInt());
        }
    }
}
