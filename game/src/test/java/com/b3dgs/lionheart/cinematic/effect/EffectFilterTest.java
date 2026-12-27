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
package com.b3dgs.lionheart.cinematic.effect;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CpuFilter;
import com.b3dgs.lionengine.render.FilterKind;
import com.b3dgs.lionengine.render.FilterParameter;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the dynamic effects of the cinematics: each one is a post filter of the game with a fragment shader that
 * declares its parameters and a CPU version, which leaves the frame unchanged without strength, changes only what its
 * effect reaches, and keeps nothing from a frame to the next.
 */
final class EffectFilterTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Width of the frame. */
    private static final int WIDTH = 96;
    /** Height of the frame. */
    private static final int HEIGHT = 64;
    /** Black. */
    private static final int BLACK = 0xFF000000;
    /** A warm colour of the landscape. */
    private static final int WARM = 0xFFDD9944;
    /** A grey colour of the landscape. */
    private static final int GREY = 0xFF777788;
    /** A float uniform of a shader. */
    private static final Pattern UNIFORM = Pattern.compile("uniform float (\\w+);");

    /**
     * Create the CPU version of an effect with its values.
     * 
     * @param effect The effect.
     * @param x The horizontal place.
     * @param y The vertical place.
     * @param clock The time.
     * @param strength The strength.
     * @param extras The values of the parameters of the effect.
     * @return The CPU version.
     */
    private static CpuFilter cpu(EffectFilter effect, float x, float y, float clock, float strength, float... extras)
    {
        final CpuFilter filter = effect.getCpuFilter();
        filter.setParameter(EffectFilter.ORIGIN_X.name(), x);
        filter.setParameter(EffectFilter.ORIGIN_Y.name(), y);
        filter.setParameter(EffectFilter.CLOCK.name(), clock);
        filter.setParameter(EffectFilter.STRENGTH.name(), strength);
        assertEquals(effect.getExtras().size(), extras.length);
        for (int i = 0; i < extras.length; i++)
        {
            filter.setParameter(effect.getExtras().get(i).name(), extras[i]);
        }
        return filter;
    }

    /**
     * Apply a filter to a frame.
     * 
     * @param filter The filter.
     * @param source The frame.
     * @return The frame filtered.
     */
    private static int[] apply(CpuFilter filter, int[] source)
    {
        final int[] target = new int[source.length];
        filter.apply(source, WIDTH, HEIGHT, target, WIDTH, HEIGHT);
        return target;
    }

    /**
     * Create a frame of one colour.
     * 
     * @param color The colour.
     * @return The frame.
     */
    private static int[] frame(int color)
    {
        final int[] pixels = new int[WIDTH * HEIGHT];
        Arrays.fill(pixels, color);
        return pixels;
    }

    /**
     * Count the pixels two frames do not share.
     * 
     * @param first The first frame.
     * @param second The second frame.
     * @return The number of pixels that differ.
     */
    private static int changed(int[] first, int[] second)
    {
        int count = 0;
        for (int i = 0; i < first.length; i++)
        {
            count += first[i] == second[i] ? 0 : 1;
        }
        return count;
    }

    /**
     * Get the light of a pixel.
     * 
     * @param pixel The pixel.
     * @return The sum of its channels.
     */
    private static int light(int pixel)
    {
        return (pixel >> 16 & 0xFF) + (pixel >> 8 & 0xFF) + (pixel & 0xFF);
    }

    /**
     * Test the effects: sixteen post filters of the game, eight of them the rays, for eight lights in a frame, each
     * with the parameters of every effect then its own, each making its own CPU version.
     */
    @Test
    void testEffects()
    {
        assertEquals(List.of("lionheart:rim",
                             "lionheart:rays",
                             "lionheart:rays-2",
                             "lionheart:rays-3",
                             "lionheart:rays-4",
                             "lionheart:rays-5",
                             "lionheart:rays-6",
                             "lionheart:rays-7",
                             "lionheart:rays-8",
                             "lionheart:fall",
                             "lionheart:candle",
                             "lionheart:haze",
                             "lionheart:dust",
                             "lionheart:wind",
                             "lionheart:blown",
                             "lionheart:breeze"),
                     EffectFilter.all().stream().map(effect -> effect.getFilter().id()).toList());
        for (final EffectFilter effect : EffectFilter.all())
        {
            assertEquals(FilterKind.POST, effect.getFilter().kind());
            assertFalse(effect.getFilter().isStandard());
            assertEquals(List.of(EffectFilter.ORIGIN_X, EffectFilter.ORIGIN_Y, EffectFilter.CLOCK, EffectFilter.STRENGTH),
                         effect.getParameters().subList(0, 4));
            assertEquals(effect.getExtras(), effect.getParameters().subList(4, effect.getParameters().size()));
            assertNotEquals(effect.getCpuFilter(), effect.getCpuFilter());
            assertEquals(effect.getFilter().id(), effect.toString());
            for (final FilterParameter parameter : effect.getParameters())
            {
                assertTrue(parameter.accepts(parameter.defaultValue()), parameter::name);
            }
        }
    }

    /**
     * Test the shaders: each effect has its fragment shader in the resources of the game, without a version or a
     * precision, which the renderer adds; it reads the frame and declares one float for each parameter of the effect,
     * and no other.
     */
    @Test
    void testShaders()
    {
        for (final EffectFilter effect : EffectFilter.all())
        {
            assertTrue(RESOURCES.exists(effect.getFragmentShader()), effect::toString);
            final String shader = new String(RESOURCES.readBytes(effect.getFragmentShader(), 65_536),
                                             StandardCharsets.UTF_8);
            assertFalse(shader.contains("#version"));
            assertFalse(shader.contains("precision "));
            assertTrue(shader.contains("uniform sampler2D u_source;"));
            assertTrue(shader.contains("varying vec2 v_texCoord;"));
            final List<String> uniforms = new ArrayList<>();
            final Matcher matcher = UNIFORM.matcher(shader);
            while (matcher.find())
            {
                uniforms.add(matcher.group(1));
            }
            assertEquals(effect.getParameters().stream().map(FilterParameter::name).toList(), uniforms, effect::toString);
        }
    }

    /**
     * Test the registration: a renderer has the effects once they are registered, and refuses them twice.
     */
    @Test
    void testRegister()
    {
        final RecordingBackend renderer = new RecordingBackend();
        assertFalse(renderer.isSupported(EffectFilter.RAYS.getFilter()));
        EffectFilter.register(renderer);
        for (final EffectFilter effect : EffectFilter.all())
        {
            assertTrue(renderer.isSupported(effect.getFilter()), effect::toString);
            assertEquals(effect.getParameters(), renderer.getParameters(effect.getFilter()));
        }
        assertThrows(IllegalArgumentException.class, () -> EffectFilter.register(renderer));
    }

    /**
     * Test an effect without strength: the frame is copied unchanged.
     */
    @Test
    void testNothingWithoutStrength()
    {
        final int[] source = new int[WIDTH * HEIGHT];
        for (int i = 0; i < source.length; i++)
        {
            source[i] = BLACK | i * 2_654_435;
        }
        assertArrayEquals(source, apply(cpu(EffectFilter.RIM, 0, 0, 3, 0, 0.85F, 0.56F, 0.27F), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.RAYS, 48, 32, 3, 0, 1, 0, 40, 20, 0), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.RAYS, 48, 32, 3, 0, 1, 0, 40, 20, 1), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.FALL, 48, 4, 3, 0, 0.5F, 30, 50), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.CANDLE, 48, 32, 3, 0, 8, 1), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.HAZE, 48, 10, 3, 0, 0.3F, 60, 80, 0, 0, 60, 4096, 4096), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.DUST, 48, 10, 3, 0, 0.3F, 60, 0, 0, 60, 4096, 4096), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.WIND, 48, 32, 3, 0, 1, 0, 0.5F, 40), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.BLOWN, 80, 32, 3, 0, 0.4F, 1, 1, 10), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.BREEZE, 0, 0, 3, 0, 96, 64, 24, 112, 50), source));
    }

    /**
     * Test a result of another size than the frame: the frame is copied, each pixel from the nearest one.
     */
    @Test
    void testOtherSize()
    {
        final int[] source = frame(WARM);
        source[0] = GREY;
        final int[] target = new int[WIDTH * 2 * HEIGHT * 2];
        cpu(EffectFilter.RAYS, 48, 32, 3, 1, 1, 0, 40, 20, 0).apply(source, WIDTH, HEIGHT, target, WIDTH * 2, HEIGHT * 2);
        assertEquals(GREY, target[0]);
        assertEquals(GREY, target[WIDTH * 2 + 1]);
        assertEquals(WARM, target[2]);
        assertEquals(WARM, target[target.length - 1]);
    }

    /**
     * Test the rays: the warm pixels inside the oval change, and move with the time; those outside it and the grey
     * ones do not.
     */
    @Test
    void testRays()
    {
        final int[] source = frame(WARM);
        for (int y = 0; y < HEIGHT; y++)
        {
            source[y * WIDTH + 50] = GREY;
        }
        final int[] first = apply(cpu(EffectFilter.RAYS, 48, 32, 1, 1, 1, 0, 30, 12, 0), source);
        final int[] later = apply(cpu(EffectFilter.RAYS, 48, 32, 2, 1, 1, 0, 30, 12, 0), source);

        assertTrue(changed(source, first) > 500);
        assertTrue(changed(first, later) > 250);
        for (int y = 0; y < HEIGHT; y++)
        {
            assertEquals(GREY, first[y * WIDTH + 50]);
            assertEquals(WARM, first[y * WIDTH + 10]);
            assertEquals(WARM, first[y * WIDTH + 86]);
        }
        for (int x = 0; x < WIDTH; x++)
        {
            assertEquals(source[10 * WIDTH + x], first[10 * WIDTH + x]);
            assertEquals(source[54 * WIDTH + x], first[54 * WIDTH + x]);
        }
    }

    /**
     * Test the pale rays: the grey pixels inside the oval change, the purple ones of the sky less, the warm ones and
     * the black not at all; the warm rays leave the grey ones.
     */
    @Test
    void testPaleRays()
    {
        final int purple = 0xFF8866AA;
        final int[] source = frame(GREY);
        for (int y = 0; y < HEIGHT; y++)
        {
            source[y * WIDTH + 50] = WARM;
            source[y * WIDTH + 44] = purple;
            source[y * WIDTH + 40] = BLACK;
        }
        final int[] pale = apply(cpu(EffectFilter.RAYS, 48, 32, 1, 1, 1, 0, 30, 12, 1), source);
        assertTrue(changed(source, pale) > 500);
        int most = 0;
        int veil = 0;
        for (int y = 0; y < HEIGHT; y++)
        {
            assertEquals(WARM, pale[y * WIDTH + 50]);
            assertEquals(BLACK, pale[y * WIDTH + 40]);
            most = Math.max(most, light(pale[y * WIDTH + 43]) - light(GREY));
            veil = Math.max(veil, light(pale[y * WIDTH + 44]) - light(purple));
            assertTrue(light(pale[y * WIDTH + 44]) >= light(purple));
        }
        assertTrue(veil > 0 && veil < most / 2, "Veil " + veil + " of " + most);
        assertArrayEquals(frame(GREY), apply(cpu(EffectFilter.RAYS_2, 48, 32, 1, 1, 1, 0, 30, 12, 0), frame(GREY)));
    }

    /**
     * Test the lit border of the clouds: the pixels of its top colour and of the one next to it change, brighter at a
     * crest and dimmer between two, and move with the time; those beside them are lit, less than the border and three
     * pixels away at most; what is dark, grey or of the dark end of the ramp stays as it is.
     */
    @Test
    void testRim()
    {
        final int top = 0xFFD99044;
        final int next = 0xFFBA7044;
        final int dark = 0xFF6D2044;
        final int[] source = frame(BLACK);
        for (int x = 0; x < WIDTH; x++)
        {
            source[20 * WIDTH + x] = top;
            source[21 * WIDTH + x] = next;
            source[40 * WIDTH + x] = dark;
            source[50 * WIDTH + x] = GREY;
        }
        final CpuFilter filter = cpu(EffectFilter.RIM, -30, 0, 1, 1, 217 / 255F, 144 / 255F, 68 / 255F);
        final int[] first = apply(filter, source);
        final int[] later = apply(cpu(EffectFilter.RIM, -30, 0, 2, 1, 217 / 255F, 144 / 255F, 68 / 255F), source);
        assertArrayEquals(first, apply(filter, source));
        assertTrue(changed(first, later) > WIDTH);

        int least = Integer.MAX_VALUE;
        int most = 0;
        for (int x = 0; x < WIDTH; x++)
        {
            least = Math.min(least, light(first[20 * WIDTH + x]));
            most = Math.max(most, light(first[20 * WIDTH + x]));
            assertNotEquals(next, first[21 * WIDTH + x]);
            assertTrue(light(first[19 * WIDTH + x]) < light(first[20 * WIDTH + x]));
        }
        assertTrue(least < light(top) && most > light(top) * 1.25, "Border from " + least + " to " + most);
        for (int i = 0; i < source.length; i++)
        {
            final int y = i / WIDTH;
            assertTrue(source[i] == first[i] || y >= 17 && y <= 24, "Line " + y);
        }
        assertTrue(changed(source, first) > 4 * WIDTH);
    }

    /**
     * Test the candle: its glow lights the dark around the wick, more with a higher flicker, and nothing far from it;
     * the warm pixels of the frame follow the flicker, up and down; the flame above the wick moves with the time.
     */
    @Test
    void testCandle()
    {
        final int[] source = frame(BLACK);
        for (int y = 20; y < 32; y++)
        {
            source[y * WIDTH + 48] = WARM;
        }
        source[60 * WIDTH + 2] = WARM;
        final int near = 26 * WIDTH + 40;
        final int far = 60 * WIDTH + 90;

        final int[] rest = apply(cpu(EffectFilter.CANDLE, 48.5F, 32, 0, 1, 6, 0.5F), source);
        final int[] high = apply(cpu(EffectFilter.CANDLE, 48.5F, 32, 0, 1, 6, 1), source);
        final int[] low = apply(cpu(EffectFilter.CANDLE, 48.5F, 32, 0, 1, 6, 0), source);
        assertTrue(light(rest[near]) > 0);
        assertTrue(light(high[near]) > light(rest[near]));
        assertTrue(light(low[near]) < light(rest[near]));
        assertEquals(BLACK, rest[far]);
        assertEquals(BLACK, high[far]);
        assertEquals(WARM, rest[60 * WIDTH + 2]);
        assertTrue(light(high[60 * WIDTH + 2]) > light(WARM));
        assertTrue(light(low[60 * WIDTH + 2]) < light(WARM));

        final int[] swayed = apply(cpu(EffectFilter.CANDLE, 48.5F, 32, 0.15F, 1, 6, 0.5F), source);
        int moved = 0;
        for (int y = 20; y < 32; y++)
        {
            for (int x = 44; x < 53; x++)
            {
                moved += rest[y * WIDTH + x] == swayed[y * WIDTH + x] ? 0 : 1;
            }
        }
        assertTrue(moved > 0);
        assertEquals(rest[near], swayed[near]);
    }

    /**
     * Test the fall: no mote before the door moves; then motes light the dark under the lintel, within its width or
     * along the seam, lower as the time goes, and none once they all faded.
     */
    @Test
    void testFall()
    {
        final int[] source = frame(BLACK);
        assertArrayEquals(source, apply(cpu(EffectFilter.FALL, 48, 4, 0, 1, 0, 30, 50), source));

        final int[] early = apply(cpu(EffectFilter.FALL, 48, 4, 0, 1, 0.4F, 30, 50), source);
        final int[] late = apply(cpu(EffectFilter.FALL, 48, 4, 0, 1, 0.9F, 30, 50), source);
        assertTrue(changed(source, early) > 10);
        long rowsEarly = 0;
        long rowsLate = 0;
        for (int i = 0; i < source.length; i++)
        {
            final boolean under = i / WIDTH >= 4 - 1 && Math.abs(i % WIDTH - 48) <= 30 + 4;
            assertTrue(early[i] == BLACK || under, "Mote out of the door");
            rowsEarly += early[i] == BLACK ? 0 : i / WIDTH;
            rowsLate += late[i] == BLACK ? 0 : i / WIDTH;
        }
        assertTrue(rowsLate / (double) Math.max(1, changed(source, late)) > rowsEarly / (double) changed(source, early));
        assertArrayEquals(source, apply(cpu(EffectFilter.FALL, 48, 4, 0, 1, 3, 30, 50), source));
    }

    /**
     * Test the haze: a fog lights the dark under the line of the vanishing point only, less where the frame is
     * already lit, and never a bright pixel; its clouds come nearer once the view travelled, and drift with the time.
     */
    @Test
    void testHaze()
    {
        final int[] source = frame(BLACK);
        for (int y = 0; y < HEIGHT; y++)
        {
            source[y * WIDTH + 30] = 0xFFFFFFFF;
            source[y * WIDTH + 31] = 0xFFFFFFFF;
        }
        final CpuFilter filter = cpu(EffectFilter.HAZE, 48, 10, 1, 1, 0.4F, 60, 80, 0, 0, 200, 4096, 4096);
        final int[] first = apply(filter, source);
        final int fog = changed(source, first);
        assertTrue(fog > 200, () -> "Fog " + fog);
        assertArrayEquals(first, apply(filter, source));
        for (int y = 0; y < HEIGHT; y++)
        {
            assertEquals(0xFFFFFFFF, first[y * WIDTH + 30]);
            for (int x = 0; x < WIDTH; x++)
            {
                assertTrue(source[y * WIDTH + x] == first[y * WIDTH + x] || y > 10, "Fog over the horizon");
            }
        }
        assertTrue(changed(first, apply(cpu(EffectFilter.HAZE, 48, 10, 1, 1, 0.6F, 60, 80, 0, 0, 200, 4096, 4096), source)) > 100);
        assertTrue(changed(first, apply(cpu(EffectFilter.HAZE, 48, 10, 9, 1, 0.4F, 60, 80, 0, 0, 200, 4096, 4096), source)) > 100);
    }

    /**
     * Test the sides of the hall: the fog and the motes are those of an open hall between the pillars, none are left
     * at the walls, and what is between falls from the ones to the others. The place of a wall comes nearer to the
     * middle of the frame as it is farther, as the floor does.
     */
    @Test
    void testSidesOfTheHall()
    {
        final int[] source = frame(BLACK);
        final float side = 60;
        final float wall = 120;
        for (int i = 0; i < 40; i++)
        {
            final float travel = 0.4F + i * 0.3F;
            final int[] open = apply(cpu(EffectFilter.HAZE, 48, 10, 1, 1, travel, 60, 80, 0, 0, 200, 4096, 4096), source);
            final int[] haze = apply(cpu(EffectFilter.HAZE, 48, 10, 1, 1, travel, 60, 80, 0, 0, 200, side, wall), source);
            final int[] free = apply(cpu(EffectFilter.DUST, 48, 10, 1, 1, travel, 150, 0, 0, 200, 4096, 4096), source);
            final int[] dust = apply(cpu(EffectFilter.DUST, 48, 10, 1, 1, travel, 150, 0, 0, 200, side, wall), source);
            for (int k = 0; k < source.length; k++)
            {
                final int y = k / WIDTH;
                final double dx = Math.abs(k % WIDTH / 4 * 4 + 2 - 48);
                final double dy = y / 2 * 2 + 1 - 10;
                assertTrue(light(haze[k]) <= light(open[k]) && light(dust[k]) <= light(free[k]));
                if (dy > 0 && dx * 60 / dy <= side)
                {
                    assertEquals(open[k], haze[k]);
                }
                if (dy > 0 && dx * 60 / dy >= wall)
                {
                    assertEquals(BLACK, haze[k]);
                }
                final double away = Math.abs(k % WIDTH + 0.5 - 48) * 150 / Math.max(y + 0.5 - 10, 1.0);
                if (away <= side)
                {
                    assertEquals(free[k], dust[k]);
                }
                if (away >= wall)
                {
                    assertEquals(BLACK, dust[k]);
                }
            }
        }
    }

    /**
     * Test the dust: a few motes light the dark, none higher than they float over the floor (80 at most, the
     * farthest sheet at 7 distances of the screen), brighter near the light, at other places once the view travelled; the same frame gives the same motes twice, so nothing
     * is kept from a frame to the next.
     */
    @Test
    void testDust()
    {
        final int[] source = frame(BLACK);
        final CpuFilter filter = cpu(EffectFilter.DUST, 48, 10, 1, 1, 0.4F, 150, 0, 0, 200, 4096, 4096);
        final int[] first = apply(filter, source);
        final int motes = changed(source, first);
        assertTrue(motes > 10 && motes < WIDTH * HEIGHT / 20, () -> "Motes " + motes);
        assertArrayEquals(first, apply(filter, source));
        for (int i = 0; i < first.length; i++)
        {
            assertTrue(first[i] == BLACK || i / WIDTH >= 10 + (150 - 80) / 7 - 2, "Mote higher than the motes float");
        }

        final int[] travelled = apply(cpu(EffectFilter.DUST, 48, 10, 1, 1, 0.9F, 150, 0, 0, 200, 4096, 4096), source);
        assertTrue(changed(first, travelled) > 10);

        final int[] unlit = apply(cpu(EffectFilter.DUST, 48, 10, 1, 1, 0.4F, 150, 0, 0, 1, 4096, 4096), source);
        long lit = 0;
        long dark = 0;
        for (int i = 0; i < source.length; i++)
        {
            lit += light(first[i]);
            dark += light(unlit[i]);
        }
        assertTrue(lit > dark && dark > 0);
    }

    /**
     * Test the wind: streaks light the dark on the side the wind blows to, within its reach, and move with the time;
     * the same frame gives the same streaks twice.
     */
    @Test
    void testWind()
    {
        final int[] source = frame(BLACK);
        final CpuFilter filter = cpu(EffectFilter.WIND, 90, 32, 1, 1, -1, 0, 0.4F, 60);
        final int[] first = apply(filter, source);
        final int streaks = changed(source, first);
        assertTrue(streaks > 30, () -> "Streaks " + streaks);
        assertArrayEquals(first, apply(filter, source));
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                final boolean reached = x < 90 && Math.hypot(x - 90.0, y - 32.0) < 60 + 40;
                assertTrue(first[y * WIDTH + x] == BLACK || reached, "Streak at " + x + " " + y);
            }
        }
        assertTrue(changed(first, apply(cpu(EffectFilter.WIND, 90, 32, 1.1F, 1, -1, 0, 0.4F, 60), source)) > 30);
    }

    /**
     * Test the dust blown from the ground: nothing at the start of the gust nor once it lasted; between, grains that
     * go to the left of the ground they leave, up from it and never under it, more with a stronger gust.
     */
    @Test
    void testBlown()
    {
        final int[] source = frame(BLACK);
        assertArrayEquals(source, apply(cpu(EffectFilter.BLOWN, 84, 40, 0, 1, 0, 1, 1, 10), source));
        assertArrayEquals(source, apply(cpu(EffectFilter.BLOWN, 84, 40, 0, 1, 1, 1, 1, 10), source));

        final CpuFilter filter = cpu(EffectFilter.BLOWN, 84, 40, 0, 1, 0.4F, 1, 1, 10);
        final int[] strong = apply(filter, source);
        final int[] light = apply(cpu(EffectFilter.BLOWN, 84, 40, 0, 1, 0.4F, 1, 0.4F, 10), source);
        final int[] early = apply(cpu(EffectFilter.BLOWN, 84, 40, 0, 1, 0.15F, 1, 1, 10), source);
        assertArrayEquals(strong, apply(filter, source));
        assertTrue(changed(source, light) > 20, () -> "Grains " + changed(source, light));
        assertTrue(changed(source, strong) > changed(source, light) * 3 / 2);
        for (int i = 0; i < source.length; i++)
        {
            final boolean under = i / WIDTH > 40 + 18 + 12;
            assertTrue(strong[i] == BLACK || !under && i % WIDTH < 84 + 10 + 2, "Grain out of the way");
        }
        assertTrue(column(strong) < column(early) - 5, () -> column(strong) + " " + column(early));
    }

    /**
     * Get the mean column of what is lit.
     * 
     * @param pixels The frame.
     * @return The column.
     */
    private static double column(int[] pixels)
    {
        double sum = 0.0;
        for (int i = 0; i < pixels.length; i++)
        {
            sum += pixels[i] == BLACK ? 0 : i % WIDTH;
        }
        return sum / Math.max(1, changed(frame(BLACK), pixels));
    }

    /**
     * Test the breaths of wind: thin lines within the screen given, at half opacity at most, that go to the left as
     * the time goes, more or fewer from a time to another, and none without lines.
     */
    @Test
    void testBreeze()
    {
        final int[] source = frame(BLACK);
        assertArrayEquals(source, apply(cpu(EffectFilter.BREEZE, 0, 0, 3, 1, 96, 64, 0, 112, 50), source));
        int least = Integer.MAX_VALUE;
        int most = 0;
        for (int i = 0; i < 60; i++)
        {
            final CpuFilter filter = cpu(EffectFilter.BREEZE, 0, 16, 1 + i * 0.5F, 1, 96, 32, 6, 112, 50);
            final int[] lines = apply(filter, source);
            assertArrayEquals(lines, apply(filter, source));
            final int count = changed(source, lines);
            least = Math.min(least, count);
            most = Math.max(most, count);
            for (int k = 0; k < lines.length; k++)
            {
                final int y = k / WIDTH;
                assertTrue(lines[k] == BLACK || y >= 16 - 7 && y <= 16 + 32 + 7, "Line at " + y);
                assertTrue((lines[k] & 0xFF) <= 0xFF * 3 / 4, "Too strong");
            }
        }
        final int fewest = least;
        final int highest = most;
        assertTrue(highest > fewest + 40 && highest < WIDTH * 8, () -> fewest + " to " + highest);
    }
}
