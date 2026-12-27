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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionheart.cinematic.effect.EffectFilter;

/**
 * Test the dynamic effects of the remake over the intro: off, the shots are those of the original; on, the same
 * pictures with the glow of the clouds and the rays over the landscape, the dust of the gate that opens, the candle, the haze and the dust in
 * the hall, the wind and the dust it raises behind the ride, each as strong as the screen is lit.
 */
final class IntroEffectsTest
{
    /** Tolerance of a place or a value. */
    private static final double DELTA = 0.001;

    /**
     * Get the index of the last picture of a name in a shot.
     * 
     * @param shot The shot.
     * @param name The name of the picture.
     * @return The index in the items, -1 for none.
     */
    private static int indexOf(Shot shot, String name)
    {
        int index = -1;
        for (int i = 0; i < shot.getItems().size(); i++)
        {
            if (shot.getItems().get(i) instanceof final Draw draw && draw.name().equals(name))
            {
                index = i;
            }
        }
        return index;
    }

    /**
     * Get the effect of a filter in a shot.
     * 
     * @param shot The shot.
     * @param filter The filter.
     * @return The effect, {@code null} for none.
     */
    private static Effect effect(Shot shot, EffectFilter filter)
    {
        return shot.getEffects().stream().filter(effect -> effect.filter() == filter).findFirst().orElse(null);
    }

    /**
     * Get the rays of a shot.
     * 
     * @param shot The shot.
     * @return The effects of its lights, in their order.
     */
    private static List<Effect> lights(Shot shot)
    {
        return shot.getEffects().stream().filter(effect -> EffectFilter.lights().contains(effect.filter())).toList();
    }

    /**
     * Test the lit border of the clouds: right over the landscape, under its rays, with its top colour; it scrolls with
     * the picture, is as strong as the screen is lit, and ends with the landscape.
     */
    @Test
    void testRim()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 190);
        final double dark = effect(player.getShot(), EffectFilter.RIM).strength();
        assertTrue(dark > 0.0 && dark < 1.0);

        Intro.until(player, 500);
        final Effect rim = effect(player.getShot(), EffectFilter.RIM);
        assertEquals(indexOf(player.getShot(), "landscape") + 1, player.getShot().getItems().indexOf(rim));
        assertEquals(0.0, rim.x(), DELTA);
        assertEquals(0.0, rim.y(), DELTA);
        assertEquals(1.0, rim.strength(), DELTA);
        assertEquals(217 / 255.0, rim.value("red"), DELTA);
        assertEquals(144 / 255.0, rim.value("green"), DELTA);
        assertEquals(68 / 255.0, rim.value("blue"), DELTA);

        Intro.until(player, 234 + 438 + 1200);
        assertEquals(-601.0, effect(player.getShot(), EffectFilter.RIM).x(), DELTA);
        Intro.until(player, 2472);
        assertNull(effect(player.getShot(), EffectFilter.RIM));
    }

    /**
     * Test the intro without the option: no shot holds an effect.
     */
    @Test
    void testNoneWithoutTheOption()
    {
        final CinematicPlayer player = Intro.player(1L);
        while (!player.isFinished())
        {
            player.step(false);
            assertTrue(player.getShot().getEffects().isEmpty(), () -> "Step " + player.getStep());
        }
    }

    /**
     * Test that the effects change nothing of the original: the same pictures and texts in the same order, the same
     * colours, the same frames, the same end.
     */
    @Test
    void testSamePictures()
    {
        final CinematicPlayer plain = Intro.player(1L);
        final CinematicPlayer dynamic = Intro.effects(1L);
        int effects = 0;
        while (!plain.isFinished())
        {
            plain.step(false);
            dynamic.step(false);
            final Shot shot = dynamic.getShot();
            final List<Item> pictures = shot.getItems().stream().filter(item -> !(item instanceof Effect)).toList();
            assertEquals(plain.getShot().getItems(), pictures, () -> "Step " + plain.getStep());
            assertArrayEquals(plain.getShot().getColors(), shot.getColors());
            assertEquals(plain.getFrame(), dynamic.getFrame());
            assertEquals(plain.getStep(), shot.getStep());
            effects += shot.getEffects().size();
        }
        assertTrue(dynamic.isFinished());
        assertTrue(effects > 0);
    }

    /**
     * Test the rays: over the landscape and under its texts and objects, one effect for each of the lights
     * that reach the screen, the sun first, warm, along its rays of 30 degrees, then the pale rays of the clouds; the lights scroll with the picture, and each leaves once it left the screen.
     */
    @Test
    void testRays()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 500);
        final Shot still = player.getShot();
        assertEquals(EffectFilter.lights().subList(0, 5), lights(still).stream().map(Effect::filter).toList());
        final Effect rays = lights(still).get(0);
        assertEquals(167.0, rays.x(), DELTA);
        assertEquals(90.0, rays.y(), DELTA);
        assertEquals(1.0, rays.strength(), DELTA);
        assertEquals(Math.cos(Math.toRadians(30)), rays.value("dirX"), DELTA);
        assertEquals(-0.5, rays.value("dirY"), DELTA);
        assertEquals(125.0, rays.value("reach"), DELTA);
        assertEquals(62.0, rays.value("spread"), DELTA);
        assertEquals(0.0, rays.value("tone"), DELTA);
        assertEquals(indexOf(still, "landscape") + 2, still.getItems().indexOf(rays));
        assertEquals(List.of(15.0, 185.0, 232.0, 348.0), lights(still).stream().skip(1).map(Effect::x).toList());
        for (final Effect pale : lights(still).subList(1, 5))
        {
            assertEquals(1.0, pale.value("tone"), DELTA);
        }

        Intro.until(player, 234 + 438 + 200);
        assertTrue(player.getShot().getEffects().stream().anyMatch(effect -> Math.abs(effect.x() - 66.0) < DELTA));

        Intro.until(player, 234 + 438 + 1200);
        final List<Effect> end = lights(player.getShot());
        assertEquals(List.of(614.0 - 601, 772.0 - 601, 910.0 - 601), end.stream().map(Effect::x).toList());
        assertEquals(0.0, end.get(2).value("tone"), DELTA);
    }

    /**
     * Test that no light of the rays starts or ends in the screen: one shown at a step and not at the next, or the
     * reverse, reaches no pixel of the screen then; at the end the wall hides the whole landscape.
     * 
     * @param margin The columns of the frame at each side of the screen.
     */
    @ParameterizedTest
    @ValueSource(ints = {0, 53})
    void testRaysStartAndEndOutside(int margin)
    {
        final CinematicPlayer player = new CinematicPlayer(Intro.FILE,
                                                           Intro.PICTURES,
                                                           1L,
                                                           Set.of(),
                                                           Credits.NONE,
                                                           new CinematicOptions(true, margin));
        Intro.until(player, 240);
        List<Effect> before = lights(player.getShot());
        int most = 0;
        while (player.getFrame() < 2300)
        {
            player.step(false);
            final List<Effect> now = lights(player.getShot());
            most = Math.max(most, now.size());
            assertEdge(before, now, player.getFrame(), margin);
            assertEdge(now, before, player.getFrame(), margin);
            before = now;
        }
        assertEquals(EffectFilter.lights().size(), most);
    }

    /**
     * Check that each light of a shot is in the shot beside, or at the edge of the screen.
     * 
     * @param lights The lights of the shot.
     * @param others Those of the shot of the step before or after.
     * @param frame The frame.
     * @param margin The columns of the frame at each side of the screen.
     */
    private static void assertEdge(List<Effect> lights, List<Effect> others, int frame, int margin)
    {
        for (final Effect light : lights)
        {
            final boolean kept = others.stream()
                                       .anyMatch(other -> other.y() == light.y()
                                                          && Math.abs(other.x() - light.x()) <= 1.0
                                                          && other.value("reach") == light.value("reach"));
            final double reach = light.value("reach");
            final boolean outside = light.x() + reach <= 1.0 - margin
                                    || light.x() - reach >= CinematicDrawing.WIDTH + margin - 1.0;
            assertTrue(kept || outside, () -> "Frame " + frame + ", light at " + light.x());
        }
    }

    /**
     * Test the gate: no dust while it is shut; from the frame it moves, dust falls from the middle of its lintel, over
     * its pictures, for 62 frames, fading over the last 15.
     */
    @Test
    void testFall()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 2472 + 60);
        assertEquals("gate", player.getScene().name());
        assertTrue(player.getShot().getEffects().isEmpty());

        Intro.until(player, 2472 + 61 + 10);
        final Shot shot = player.getShot();
        final Effect fall = effect(shot, EffectFilter.FALL);
        assertEquals(160.0F, fall.x(), DELTA);
        assertEquals(12.0F, fall.y(), DELTA);
        assertEquals(1.0F, fall.strength(), DELTA);
        assertEquals(10 / 50.0F, fall.value("age"), DELTA);
        assertEquals(58.0F, fall.value("width"), DELTA);
        assertEquals(130.0F, fall.value("height"), DELTA);
        assertEquals(shot.getItems().size() - 1, shot.getItems().indexOf(fall));

        Intro.until(player, 2472 + 61 + 56);
        assertEquals((62 - 56) / 15.0F, effect(player.getShot(), EffectFilter.FALL).strength(), DELTA);
        Intro.until(player, 2472 + 61 + 61);
        assertEquals(1 / 15.0F, effect(player.getShot(), EffectFilter.FALL).strength(), DELTA);
        Intro.until(player, 2595);
        assertEquals("zoom", player.getScene().name());
        assertTrue(player.getShot().getEffects().isEmpty());
    }

    /**
     * Test the hall: the candle at the foot of the flame of its picture as the camera shows it, larger as the camera
     * comes nearer; then the haze on the floor and the dust over it, around the middle of the hall, with the height
     * of the camera over the floor, travelling with the camera and lit from the flame; all over every picture of the
     * hall.
     */
    @Test
    void testCandleHazeAndDust()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 2900);
        final double far = effect(player.getShot(), EffectFilter.CANDLE).value("size");
        final double start = effect(player.getShot(), EffectFilter.DUST).value("travel");
        assertEquals(130.0F, effect(player.getShot(), EffectFilter.HAZE).value("lightReach"), DELTA);

        Intro.until(player, 3500);
        final Shot shot = player.getShot();
        final Draw picture = (Draw) shot.getItems().get(indexOf(shot, "corridor-1"));
        final Effect candle = effect(shot, EffectFilter.CANDLE);
        final Effect haze = effect(shot, EffectFilter.HAZE);
        final Effect dust = effect(shot, EffectFilter.DUST);
        assertEquals(picture.x() + 12.0F * picture.width() / 32, candle.x(), DELTA);
        assertEquals(picture.y() + 16.0F * picture.height() / 95, candle.y(), DELTA);
        assertEquals(16.0F * picture.height() / 95, candle.value("size"), DELTA);
        assertTrue(candle.value("size") > far * 4);
        assertEquals(SceneEffects.flicker(player.getStep()), candle.value("flicker"), DELTA);
        assertEquals(1.0F, candle.strength(), DELTA);

        final CorridorScript corridor = assertInstanceOf(CorridorScript.class, player.getScript());
        for (final Effect effect : List.of(haze, dust))
        {
            assertEquals(160.0F, effect.x(), DELTA);
            assertEquals(72.0F, effect.y(), DELTA);
            assertEquals(corridor.getCamera() / 256.0F, effect.value("travel"), DELTA);
            assertEquals(180.0F, effect.value("ground"), DELTA);
            assertEquals(candle.x() - 160, effect.value("lightX"), DELTA);
            assertEquals(candle.y() - 72, effect.value("lightY"), DELTA);
            assertEquals(Math.max(130.0F, candle.value("size") * 9), effect.value("lightReach"), DELTA);
            assertEquals(1.0F, effect.strength(), DELTA);
            assertEquals(304.0F, effect.value("side"), DELTA);
            assertEquals(460.0F, effect.value("wall"), DELTA);
        }
        assertEquals(256.0F, haze.value("screen"), DELTA);
        assertTrue(dust.value("travel") > start);
        final int count = shot.getItems().size();
        assertEquals(List.of(candle, haze, dust), shot.getItems().subList(count - 3, count));
    }

    /**
     * Test the hall under the scenes drawn over it: the hero walks in before the candle, the haze and the dust; they
     * fade to black with the hall, and the picture of the next scene, which covers the screen, ends them.
     */
    @Test
    void testHallUnderTheNextScenes()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 3600);
        final Shot walk = player.getShot();
        assertEquals("back", player.getScene().name());
        assertEquals(walk.getItems().size() - 1, indexOf(walk, "back"));
        assertEquals(List.of(EffectFilter.CANDLE, EffectFilter.HAZE, EffectFilter.DUST),
                     walk.getEffects().stream().map(Effect::filter).toList());
        assertEquals(1.0F, walk.getEffects().get(0).strength(), DELTA);

        Intro.until(player, 3765);
        assertEquals("equipment", player.getScene().name());
        final double fading = player.getShot().getEffects().get(0).strength();
        assertTrue(fading > 0.0F && fading < 1.0F, () -> "Strength " + fading);

        Intro.until(player, 3782);
        assertTrue(indexOf(player.getShot(), "dressing") >= 0);
        assertTrue(player.getShot().getEffects().isEmpty());
        Intro.until(player, 4300);
        assertTrue(player.getShot().getEffects().isEmpty());
    }

    /**
     * Test the wind: none while the dragon waits; as it pushes on its legs, a light gust from under its wings, behind
     * the picture of the ride, at 40 percent, that rises in 15 percent of its 36 passes then falls; at the strong beat
     * of its wings, a second one, the strongest, at 100 percent over 58 passes; none after it.
     */
    @Test
    void testWind()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 5344 + 10);
        assertTrue(player.getShot().getEffects().isEmpty());

        Intro.until(player, 5344 + 1 + 22 + 9);
        final Shot shot = player.getShot();
        final Draw ride = (Draw) shot.getItems().get(indexOf(shot, "ride"));
        final Effect wind = effect(shot, EffectFilter.WIND);
        assertEquals(0.4 * (1.0 - 9.0 / 36), wind.strength(), DELTA);
        assertEquals(ride.x() + 70.0F, wind.x(), DELTA);
        assertEquals(ride.y() + 96.0F, wind.y(), DELTA);
        assertEquals((float) Math.cos(Math.toRadians(195)), wind.value("dirX"), DELTA);
        assertEquals((float) -Math.sin(Math.toRadians(195)), wind.value("dirY"), DELTA);
        assertEquals((float) Math.toRadians(28), wind.value("fan"), DELTA);
        assertEquals(150.0F, wind.value("reach"), DELTA);
        assertEquals(shot.getItems().size() - 2, shot.getItems().indexOf(wind));

        Intro.until(player, 5344 + 1 + 22 + 36);
        assertNull(effect(player.getShot(), EffectFilter.WIND));

        Intro.until(player, 5344 + 1 + 76 + 29);
        assertEquals(1.0 - 29.0 / 58, effect(player.getShot(), EffectFilter.WIND).strength(), DELTA);

        Intro.until(player, 5344 + 1 + 76 + 58);
        assertNull(effect(player.getShot(), EffectFilter.WIND));
    }

    /**
     * Test the dust the gusts raise: from the start of each one, over the ground of the castle and behind the wind and
     * the ride, at a place of the castle that does not follow the ride, as many grains as the gust is strong, longer
     * than the gust blows, then none.
     */
    @Test
    void testBlown()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 5344 + 1 + 21);
        assertTrue(player.getShot().getEffects().isEmpty());

        Intro.until(player, 5344 + 1 + 22 + 10);
        final Shot shot = player.getShot();
        final Effect blown = effect(shot, EffectFilter.BLOWN);
        assertEquals(205.0 - 80, blown.x(), DELTA);
        assertEquals(132.0, blown.y(), DELTA);
        assertEquals(1.0, blown.strength(), DELTA);
        assertEquals(10 / 50.0, blown.value("age"), DELTA);
        assertEquals(54 / 50.0, blown.value("lasts"), DELTA);
        assertEquals(0.4, blown.value("amount"), DELTA);
        assertEquals(40.0, blown.value("width"), DELTA);
        assertEquals(List.of(blown, effect(shot, EffectFilter.WIND)), shot.getEffects());
        assertEquals(indexOf(shot, "castle") + 1, shot.getItems().indexOf(blown));

        Intro.until(player, 5344 + 1 + 22 + 53);
        assertEquals(blown.x(), effect(player.getShot(), EffectFilter.BLOWN).x(), DELTA);
        Intro.until(player, 5344 + 1 + 76);
        final Effect second = effect(player.getShot(), EffectFilter.BLOWN);
        assertEquals(245.0 - 80, second.x(), DELTA);
        assertEquals(0.0, second.value("age"), DELTA);
        assertEquals(1.0, second.value("amount"), DELTA);
        assertEquals(55.0, second.value("width"), DELTA);

        Intro.until(player, 5344 + 1 + 76 + 80);
        assertTrue(player.getShot().getEffects().isEmpty());
    }

    /**
     * Test a press: the effects fade with the colours of the screen, to nothing.
     */
    @Test
    void testFadeAfterAPress()
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, 500);
        player.step(true);
        assertTrue(player.isSkipped());
        double last = player.getShot().getEffects().get(0).strength();
        assertEquals(1.0F, last, DELTA);
        int lower = 0;
        while (!player.isFinished() && !player.getShot().getEffects().isEmpty())
        {
            final double strength = player.getShot().getEffects().get(0).strength();
            assertTrue(strength <= last);
            lower += strength < last ? 1 : 0;
            last = strength;
            player.step(false);
        }
        assertTrue(lower > 5, "Steps " + lower);
        assertFalse(player.isFinished());
    }

    /**
     * Test the light of a flame: between 0 and 1 at every step, moving from a step to the next, the same at the same
     * step.
     */
    @Test
    void testFlicker()
    {
        double lowest = 1.0F;
        double highest = 0.0F;
        for (int step = 0; step < 10_000; step++)
        {
            final double light = SceneEffects.flicker(step);
            assertTrue(light >= 0.0F && light <= 1.0F);
            lowest = Math.min(lowest, light);
            highest = Math.max(highest, light);
        }
        assertTrue(lowest < 0.1F && highest > 0.9F);
        assertEquals(SceneEffects.flicker(1234), SceneEffects.flicker(1234));
        assertTrue(Math.abs(SceneEffects.flicker(1235) - SceneEffects.flicker(1234)) > DELTA);
    }

    /**
     * Test a shot: an effect added twice is shown once, the last one; a picture over the whole screen removes the
     * effects before it, another picture keeps them; an effect with other values than its parameters is refused.
     */
    @Test
    void testShot()
    {
        final Shot shot = new Shot();
        shot.clear(76, 144);
        shot.setStep(7);
        final Effect first = new Effect(EffectFilter.CANDLE, 1.0F, 2.0F, 1.0F, List.of(8.0, 0.5));
        final Effect second = new Effect(EffectFilter.CANDLE, 3.0F, 4.0F, 1.0F, List.of(9.0, 0.5));
        shot.add(first);
        shot.add(Draw.of(Intro.PICTURES.get("back"), 0, 10, 10));
        shot.add(second);
        assertEquals(List.of(second), shot.getEffects());
        assertEquals(7, shot.getStep());
        assertEquals(9.0F, second.value("size"), DELTA);

        shot.add(Draw.of(Intro.PICTURES.get("dressing"), 0, 0, 0));
        assertTrue(shot.getEffects().isEmpty());
        assertEquals(2, shot.getItems().size());

        final List<Double> none = List.of();
        assertEquals("lionheart:candle: 0 values",
                     assertThrows(IllegalArgumentException.class,
                                  () -> new Effect(EffectFilter.CANDLE, 0.0F, 0.0F, 1.0F, none)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> second.value("reach"));
    }
}
