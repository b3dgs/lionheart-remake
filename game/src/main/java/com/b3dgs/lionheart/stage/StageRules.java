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
package com.b3dgs.lionheart.stage;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.Copper;

/**
 * The rules of a stage, from the flags of the script of the stages that are not part of its theme
 * (docs/reference/formats/stage.md, "Script of the stages"; docs/reference/specs/game-loop.md, "Load of a stage").
 * 
 * <p>
 * Once a stage is switched to its boss part, the rules of the stage file of the part hold for the blinking and the
 * jingles; a fight in the map of its own stage follows the rules of that stage ({@code scene.BossSwitch}).
 * </p>
 * 
 * @param ride {@code true} if the hero rides in the stage (flag {@code REITTIER}).
 * @param loading The key of the picture shown while the stage loads (flag {@code PICTURE}), {@code null} if none.
 * @param world The world of the stage, from 1, for the story of its loading picture; {@link #NO_WORLD} if none.
 * @param music The module of the music of the stage, {@code null} for none: the music goes on as it was.
 * @param song The song of the module.
 * @param heroLine The first line of the hero in the copper list, {@link Copper#HERO_LINE} by default (17 in worlds 2
 *            and 6 and the boss of 4-1, copper.md).
 * @param water The line of the water, pixels above the bottom of the map (game-loop.md, "Load of a stage": 48, 128 in
 *            world 3, 46 in 4_1, 0 for the lava of 7_2), {@link #NO_WATER} for a stage without water.
 * @param blink {@code true} if a pushed hero blinks (requirement V6), {@code false} in 6_1 and 6_e, where only a hero
 *            hit on his dragon blinks.
 * @param bossMusic The song of the boss that fights in the map of this stage, from its start; {@code null} if the music
 *            of the stage goes on. A boss part with a stage file of its own names its {@code music} instead.
 * @param victoryMusic The jingle of the defeat of the boss, {@code null} if the music goes on (audio.md, "Which music
 *            plays when").
 * @param amuletMusic The jingle of the amulet picked up in a secret stage, {@code null} if the music goes on.
 */
public record StageRules(boolean ride,
                         ResourceKey loading,
                         int world,
                         String music,
                         int song,
                         int heroLine,
                         int water,
                         boolean blink,
                         Track bossMusic,
                         Track victoryMusic,
                         Track amuletMusic)
{
    /** No world named. */
    public static final int NO_WORLD = 0;
    /** No water in the stage. */
    public static final int NO_WATER = -1;
    /** The rules of a stage that names none: the hero walks and blinks, no loading picture, no music, no water. */
    public static final StageRules DEFAULT = new StageRules(false,
                                                            null,
                                                            NO_WORLD,
                                                            null,
                                                            0,
                                                            Copper.HERO_LINE,
                                                            NO_WATER,
                                                            true,
                                                            null,
                                                            null,
                                                            null);

    /**
     * Tell if the stage has water.
     * 
     * @return {@code true} if it has a line of water.
     */
    public boolean hasWater()
    {
        return water != NO_WATER;
    }
}
