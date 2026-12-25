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
package com.b3dgs.lionheart.fight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;

/**
 * The tables of the strokes against docs/reference/specs/hero-fight.md, "Strokes", "Pictures of each index", "Hit
 * zones", "Strength", "Sword levels", and the zone and strength of each stroke at each index.
 */
final class StrokesTest
{
    /** Precision of a place, m. */
    private static final double EXACT = 1.0E-9;
    /** Distance from heroX to the middle, pixels. */
    private static final double MIDDLE = 16.0;
    /**
     * Strokes of the spec: number, strength, length, first and last hitting index (the downward stroke: 2 to 6, its
     * counter is limited to 6), counter minus index.
     */
    private static final int[][] STROKES =
    {
        {
            1, 10, 17, 8, 13, 6
        },
        {
            2, 10, 21, 17, 19, 6
        },
        {
            3, 10, 21, 10, 15, 6
        },
        {
            4, 10, 21, 9, 15, 6
        },
        {
            5, 10, 15, 7, 13, 0
        },
        {
            6, 15, 8, 2, 6, 0
        },
        {
            7, 10, 15, 7, 10, 0
        },
        {
            8, 10, 25, 15, 19, 0
        },
        {
            9, 10, 13, 6, 11, 0
        },
        {
            10, 10, 17, 8, 13, 0
        },
        {
            11, 10, 17, 8, 13, 0
        }
    };
    /** Pictures of each index of the spec, a star without the trail. */
    private static final String[] PICTURES =
    {
        "1-3:60,4-6:61,7-9:62,10-12:62*,13-14:61*,15-16:60*",
        "1-2:63,3-4:64,5-6:65,7-8:66,9-10:67,11-12:68,13-14:69,15-16:70,17-18:71,19-20:72",
        "1-2:55,3-4:56,5-6:57,7-8:58,9-10:59,11-12:59*,13-14:58*,15-16:57*,17-18:56*,19-20:55*",
        "1-2:82,3-4:83,5-6:84,7-8:85,9-12:86,13-14:85,15-16:84,17-18:83,19-20:82",
        "1-2:76,3-4:77,5-6:78,7-8:79,9-10:80,11-13:81,14:81*",
        "1-7:87",
        "1-3:98,4-6:99,7-9:100,10-12:101,13-14:102",
        "1-3:93,4-5:94,6-7:95,8-9:96,10-11:97,12-13:97*,14-15:96*,16-17:95*,18-19:94*,20-23:93*,24:39",
        "1-2:88,3-4:89,5-6:90,7-8:91,9-10:92,11-12:35",
        "1-2:113,3-4:114,5-6:115,7-8:116,9-10:116*,11-12:115*,13-14:114*,15-16:113*",
        "1-2:121,3-4:122,5-6:123,7-8:124,9-10:124*,11-12:123*,13-14:122*,15-16:121*"
    };
    /** Pictures with an entry in the trail table ("Sword trail"). */
    private static final Set<Integer> TRAILS = Set.of(56, 57, 58, 59, 61, 62, 66, 67, 68, 69, 70, 71, 72, 77, 78, 79, 80,
                                                      81, 89, 90, 91, 92, 95, 96, 97, 99, 100, 101, 102, 115, 116, 123,
                                                      124);
    /** Hit zones of the spec: x1, x2 looking left, x1, x2 looking right, y1, y2, pixels from heroX and heroY. */
    private static final int[][] ZONES =
    {
        {
            -11, 16, 16, 46, -72, -45
        },
        {
            -4, 46, -17, 36, -60, -35
        },
        {
            -14, 16, 16, 49, -38, -27
        },
        {
            -11, 16, 16, 46, -16, 0
        },
        {
            -11, 26, 6, 46, -70, -20
        },
        {
            11, 21, 11, 21, -10, 17
        },
        {
            -24, 16, 16, 56, -70, -20
        },
        {
            -11, 16, 16, 46, -13, 22
        },
        {
            -11, 26, 6, 46, -18, 32
        },
        {
            16, 46, 16, 46, -65, -35
        },
        {
            16, 46, 16, 46, -65, -35
        }
    };
    /** Strength by sword 1 to 4, then Lionhard: all, downward, leg sweep ("Strength"). */
    private static final int[][] STRENGTH =
    {
        {
            10, 20, 30, 40, 5, 10, 15, 20
        },
        {
            15, 30, 45, 60, 7, 15, 22, 30
        },
        {
            10, 10, 10, 10, 10, 10, 10, 10
        }
    };

    /**
     * Load the strokes of the game.
     * 
     * @return The tables.
     */
    private static Strokes load()
    {
        return new Strokes(StrokesFile.load(DataExamples.resources(), StrokesFile.FILE));
    }

    /**
     * The strength, length and hitting indices of each stroke.
     */
    @Test
    void testStrokes()
    {
        final Strokes strokes = load();
        for (final int[] expected : STROKES)
        {
            final StrokesFile.Stroke stroke = strokes.get(expected[0]);
            assertEquals(expected[0], stroke.number());
            assertEquals(expected[1], stroke.strength(), stroke.name());
            assertEquals(expected[2], stroke.length(), stroke.name());
            assertEquals(expected[3], stroke.hitFrom(), stroke.name());
            assertEquals(expected[4], stroke.hitTo(), stroke.name());
            assertEquals(expected[5], stroke.counter(), stroke.name());
        }
    }

    /**
     * The picture and the trail of each index, none out of the stroke.
     */
    @Test
    void testPictures()
    {
        final Strokes strokes = load();
        for (int number = 1; number <= StrokesFile.COUNT; number++)
        {
            int last = 0;
            for (final String run : PICTURES[number - 1].split(","))
            {
                final String[] parts = run.split(":");
                final String[] range = parts[0].split("-");
                final int first = Integer.parseInt(range[0]);
                final int end = Integer.parseInt(range[range.length - 1]);
                final boolean star = parts[1].endsWith("*");
                final int picture = Integer.parseInt(parts[1].replace("*", ""));
                for (int index = first; index <= end; index++)
                {
                    final String name = number + " at " + index;
                    assertEquals(picture, strokes.getPicture(number, index), name);
                    assertEquals(!star && TRAILS.contains(Integer.valueOf(picture)),
                                 strokes.hasTrail(number, index),
                                 name);
                }
                last = end;
            }
            assertEquals(strokes.get(number).length() - 1, last);
            assertEquals(Strokes.NO_PICTURE, strokes.getPicture(number, 0));
            assertEquals(Strokes.NO_PICTURE, strokes.getPicture(number, last + 1));
            assertFalse(strokes.hasTrail(number, last + 1));
        }
    }

    /**
     * The hit zones, from heroX and heroY of the spec, y downwards.
     */
    @Test
    void testZones()
    {
        for (int number = 1; number <= StrokesFile.COUNT; number++)
        {
            final int[] zone = ZONES[number - 1];
            assertEquals(zone[0], Scale.toPixels(Strokes.getZoneLeft(number, Strokes.FACING_LEFT)) + MIDDLE, EXACT);
            assertEquals(zone[1], Scale.toPixels(Strokes.getZoneRight(number, Strokes.FACING_LEFT)) + MIDDLE, EXACT);
            assertEquals(zone[2], Scale.toPixels(Strokes.getZoneLeft(number, Strokes.FACING_RIGHT)) + MIDDLE, EXACT);
            assertEquals(zone[3], Scale.toPixels(Strokes.getZoneRight(number, Strokes.FACING_RIGHT)) + MIDDLE, EXACT);
            assertEquals(zone[4], -Scale.toPixels(Strokes.getZoneTop(number)), EXACT);
            assertEquals(zone[5], -Scale.toPixels(Strokes.getZoneBottom(number)), EXACT);
        }
    }

    /**
     * The strength by sword level, halved in Lionhard, the leg sweep always 10.
     */
    @Test
    void testStrength()
    {
        final Strokes strokes = load();
        final int[] numbers =
        {
            Strokes.FORWARD, Strokes.DOWNWARD, Strokes.SWEEP
        };
        for (int row = 0; row < numbers.length; row++)
        {
            for (int sword = Strokes.SWORD_MIN; sword <= Strokes.SWORD_MAX; sword++)
            {
                assertEquals(STRENGTH[row][sword - 1], strokes.getStrength(numbers[row], sword, 1.0));
                assertEquals(STRENGTH[row][sword + Strokes.SWORD_MAX - 1], strokes.getStrength(numbers[row], sword, 0.5));
            }
        }
        for (final int number : new int[]
        {
            Strokes.UP, Strokes.SPIN, Strokes.JUMP, Strokes.SLIDE, Strokes.EDGE, Strokes.ROPE, Strokes.MOUNT,
            Strokes.DRAGON
        })
        {
            assertEquals(STRENGTH[0][3], strokes.getStrength(number, 4, 1.0));
        }
    }

    /**
     * Each stroke at each index, looking left and right, sword 1 and 4: the zone stored at the place of the hero at
     * the hitting indices only, with the strength of the sword; the picture and the trail of the index; the end at
     * the length, the spin turning him round.
     */
    @Test
    void testEachIndex()
    {
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        stage.step(1);
        final Hero hero = stage.hero();
        final Transformable place = stage.place(0);
        final Fighter fighter = stage.fighter();
        final StrokeRoutines rules = stage.fights().getRules().getRoutines();
        final Strokes strokes = load();
        final double middle = place.getX();
        final double feet = place.getY() - place.getHeight() / 2.0;
        for (final int sword : new int[]
        {
            1, 4
        })
        {
            fighter.stock.setSword(sword);
            for (final boolean right : new boolean[]
            {
                false, true
            })
            {
                for (int number = 1; number <= StrokesFile.COUNT; number++)
                {
                    final StrokesFile.Stroke stroke = strokes.get(number);
                    for (int index = 1; index < stroke.length(); index++)
                    {
                        final String name = number + " at " + index + " right " + right + " sword " + sword;
                        hero.setRight(right);
                        fighter.pending = false;
                        assertFalse(rules.advance(hero, place, fighter, number, index), name);
                        assertEquals(number, fighter.getType(), name);
                        assertEquals(strokes.getPicture(number, index), hero.getPictureWanted(), name);
                        assertEquals(strokes.hasTrail(number, index), fighter.isTrailShown(), name);
                        final boolean hits = index >= STROKES[number - 1][3] && index <= STROKES[number - 1][4];
                        assertEquals(hits, fighter.isZonePending(), name);
                        if (hits)
                        {
                            final int[] zone = ZONES[number - 1];
                            final int column = right || number >= Strokes.MOUNT ? 2 : 0;
                            final double heroX = middle - Scale.toMeters(MIDDLE);
                            assertEquals(heroX + Scale.toMeters(zone[column]), fighter.getZoneLeft(), EXACT, name);
                            assertEquals(heroX + Scale.toMeters(zone[column + 1]), fighter.getZoneRight(), EXACT, name);
                            assertEquals(feet - Scale.toMeters(zone[4]), fighter.getZoneTop(), EXACT, name);
                            assertEquals(feet - Scale.toMeters(zone[5]), fighter.getZoneBottom(), EXACT, name);
                            final int row = number == Strokes.DOWNWARD ? 1 : 0;
                            final int expected = number == Strokes.SWEEP ? STRENGTH[2][0] : STRENGTH[row][sword - 1];
                            assertEquals(expected, fighter.getStrength(), name);
                        }
                    }
                    hero.setRight(right);
                    assertTrue(rules.advance(hero, place, fighter, number, stroke.length()));
                    assertEquals(0, fighter.getType());
                    assertEquals(StrokeRoutines.OVER, fighter.getCounter());
                    assertEquals(number == Strokes.SPIN ? !right : right, hero.isRight());
                }
            }
        }
        stage.close();
    }

    /**
     * A strokes file is refused when a stroke is named twice or its pictures do not fill its length.
     */
    @Test
    void testRefused()
    {
        final String stroke = "{\"number\": 1, \"name\": \"up\", \"animation\": \"a\", \"strength\": 10, \"length\": 3, "
                              + "\"hitFrom\": 1, \"hitTo\": 2, \"counter\": 0, \"runs\": [{\"picture\": 60, "
                              + "\"steps\": %d, \"trail\": false}]}";
        final StringBuilder twice = new StringBuilder("{\"format\": \"lionheart.hero-strokes\", \"version\": 1, "
                                                      + "\"strokes\": [");
        for (int i = 0; i < StrokesFile.COUNT; i++)
        {
            twice.append(i == 0 ? "" : ", ").append(String.format(stroke, Integer.valueOf(2)));
        }
        twice.append("]}");
        final String doubled = twice.toString();
        assertThrows(DefinitionException.class, () -> read(doubled));
        final String shortRuns = doubled.replaceFirst("\"steps\": 2", "\"steps\": 1");
        assertThrows(DefinitionException.class, () -> read(shortRuns));
    }

    /**
     * Read a strokes file.
     * 
     * @param text The text of the file.
     * @return The file.
     */
    private static StrokesFile read(String text)
    {
        return StrokesFile.read(new JsonReader().read(text.getBytes(StandardCharsets.UTF_8), "strokes.json"));
    }
}
