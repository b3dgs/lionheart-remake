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
package com.b3dgs.lionheart.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.platform.lwjgl.LwjglPlatform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.CpuFilter;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.opengl.GlRenderBackend;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;

/**
 * The two versions of each dynamic effect of the cinematics draw the same pixels: the fragment shader, run by the
 * renderer of OpenGL after a layer of a frame, and the CPU version, applied to the same frame read back, within 2
 * units per channel (requirement S8).
 * 
 * <p>
 * It needs a display with OpenGL: run it with {@code -DshaderTest=true}, under {@code xvfb-run} with Mesa where there
 * is no screen ({@code xvfb-run -a mvn -B -pl desktop -am verify -DshaderTest=true}). It is not part of the builds of
 * the pull requests, whose runners have no OpenGL library.
 * </p>
 */
final class EffectsParityTest
{
    /** Width of the frame. */
    private static final int WIDTH = 160;
    /** Height of the frame. */
    private static final int HEIGHT = 120;
    /** Largest difference of a channel. */
    private static final int TOLERANCE = 2;
    /**
     * Pixels that may differ more: a mote or a streak whose edge passes through the middle of a pixel may take it on
     * one renderer and leave it on another.
     */
    private static final int OUTLIERS = WIDTH * HEIGHT / 2000;
    /** Opaque black. */
    private static final int BLACK = 0xFF000000;

    /**
     * Create the picture the effects are applied to: a warm light that fades from the left, a grey band, a dark
     * band, and a flame of bright pixels above the middle.
     * 
     * @return The pixels.
     */
    private static int[] picture()
    {
        final int[] pixels = new int[WIDTH * HEIGHT];
        for (int y = 0; y < HEIGHT; y++)
        {
            for (int x = 0; x < WIDTH; x++)
            {
                final int light = 255 - x * 255 / WIDTH;
                final int pixel;
                if (y < HEIGHT / 3)
                {
                    pixel = light << 16 | light * 2 / 3 << 8 | light / 4;
                }
                else if (y < HEIGHT / 2)
                {
                    pixel = 0x777788;
                }
                else
                {
                    pixel = Math.abs(x - WIDTH / 2) < 3 && y < HEIGHT / 2 + 14 ? 0xFFBB44 : 0x100808;
                }
                pixels[y * WIDTH + x] = BLACK | pixel;
            }
        }
        return pixels;
    }

    /**
     * Get the cases: each effect at several places, times and strengths, late times among them, where the precision of
     * the shaders matters most, and the fog and the dust in the open and between the pillars and the walls of the hall.
     * 
     * @return The cases.
     */
    private static List<Case> cases()
    {
        return List.of(new Case(EffectFilter.RIM, -30.0F, 0.0F, 3.0F, 1.0F, 0.851F, 0.565F, 0.267F),
                       new Case(EffectFilter.RIM, -601.0F, 28.0F, 48.3F, 0.6F, 0.851F, 0.565F, 0.267F),
                       new Case(EffectFilter.RAYS, 60.5F, 20.25F, 3.0F, 1.0F, 0.866F, -0.5F, 70.0F, 30.0F, 0.0F),
                       new Case(EffectFilter.RAYS, 100.0F, 30.0F, 201.7F, 0.6F, 0.0F, 1.0F, 40.0F, 60.0F, 0.0F),
                       new Case(EffectFilter.RAYS_3, 80.0F, 50.0F, 7.3F, 1.0F, 0.906F, 0.423F, 70.0F, 20.0F, 1.0F),
                       new Case(EffectFilter.FALL, 80.0F, 8.0F, 0.0F, 1.0F, 0.5F, 58.0F, 100.0F),
                       new Case(EffectFilter.FALL, 70.5F, 20.25F, 0.0F, 0.6F, 1.1F, 40.0F, 60.0F),
                       new Case(EffectFilter.CANDLE, 80.5F, 74.0F, 0.3F, 1.0F, 14.0F, 0.5F),
                       new Case(EffectFilter.CANDLE, 80.5F, 74.0F, 73.26F, 1.0F, 14.0F, 0.93F),
                       new Case(EffectFilter.CANDLE, 80.5F, 74.0F, 199.98F, 0.4F, 9.5F, 0.08F),
                       new Case(EffectFilter.HAZE, 80.0F, 44.0F, 1.0F, 1.0F, 2.5F, 180.0F, 256.0F, 20.0F, -10.0F, 130.0F),
                       new Case(EffectFilter.HAZE, 71.0F, 30.0F, 150.4F, 0.7F, 26.1F, 120.0F, 256.0F, -30.0F, 12.0F, 60.0F),
                       new Case(EffectFilter.HAZE,
                                80.0F,
                                44.0F,
                                1.0F,
                                1.0F,
                                2.5F,
                                180.0F,
                                256.0F,
                                20.0F,
                                -10.0F,
                                130.0F,
                                40.0F,
                                90.0F),
                       new Case(EffectFilter.HAZE,
                                71.0F,
                                30.0F,
                                150.4F,
                                0.7F,
                                26.1F,
                                120.0F,
                                256.0F,
                                -30.0F,
                                12.0F,
                                60.0F,
                                55.5F,
                                70.0F),
                       new Case(EffectFilter.DUST, 80.0F, 44.0F, 1.0F, 1.0F, 2.5F, 180.0F, 20.0F, -10.0F, 130.0F),
                       new Case(EffectFilter.DUST, 71.5F, 30.25F, 150.4F, 0.8F, 26.1F, 120.0F, -30.0F, 12.0F, 60.0F),
                       new Case(EffectFilter.DUST,
                                80.0F,
                                44.0F,
                                1.0F,
                                1.0F,
                                2.5F,
                                180.0F,
                                20.0F,
                                -10.0F,
                                130.0F,
                                40.0F,
                                90.0F),
                       new Case(EffectFilter.DUST,
                                71.5F,
                                30.25F,
                                150.4F,
                                0.8F,
                                26.1F,
                                120.0F,
                                -30.0F,
                                12.0F,
                                60.0F,
                                55.5F,
                                70.0F),
                       new Case(EffectFilter.WIND, 120.0F, 60.0F, 2.0F, 1.0F, -0.966F, 0.259F, 0.49F, 110.0F),
                       new Case(EffectFilter.WIND, 90.5F, 40.5F, 108.3F, 0.5F, 0.0F, 1.0F, 1.0F, 70.0F),
                       new Case(EffectFilter.BLOWN, 110.0F, 60.0F, 2.0F, 1.0F, 0.52F, 1.6F, 1.0F, 40.0F),
                       new Case(EffectFilter.BLOWN, 95.5F, 70.5F, 108.3F, 0.6F, 0.44F, 1.08F, 0.4F, 30.0F),
                       new Case(EffectFilter.BREEZE, 0.0F, 0.0F, 3.1F, 1.0F, 160.0F, 120.0F, 12.0F, 112.0F, 50.0F),
                       new Case(EffectFilter.BREEZE, 10.0F, 20.0F, 108.3F, 0.7F, 140.0F, 80.0F, 24.0F, 80.0F, 0.0F));
    }

    /**
     * Count the pixels of two frames that differ by more than the tolerance in a channel.
     * 
     * @param first The first frame.
     * @param second The second frame.
     * @return The number of pixels.
     */
    private static int far(int[] first, int[] second)
    {
        int count = 0;
        for (int i = 0; i < first.length; i++)
        {
            int most = 0;
            for (int shift = 0; shift <= 16; shift += 8)
            {
                most = Math.max(most, Math.abs((first[i] >> shift & 0xFF) - (second[i] >> shift & 0xFF)));
            }
            count += most > TOLERANCE ? 1 : 0;
        }
        return count;
    }

    /**
     * Test each effect: the frame the shader gives is the frame its CPU version gives from the same picture, and the
     * effect changed the picture.
     */
    @Test
    @EnabledIfSystemProperty(named = "shaderTest", matches = "true")
    void testShadersAndCpuVersions()
    {
        final DisplayRequest display = Game.display()
                                           .withScreenMode(ScreenMode.WINDOWED)
                                           .withWindowSize(new WindowSize(WIDTH * 2, HEIGHT * 2));
        final LwjglPlatform platform = new LwjglPlatform(WIDTH, HEIGHT, display, new Log().getSink());
        final GlRenderBackend renderer = new GlRenderBackend(platform, Game.createResources());
        EffectFilter.register(renderer);
        platform.attach(renderer);

        final List<Case> cases = cases();
        final List<String> problems = new ArrayList<>();
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 16);
        final int[] plain = new int[WIDTH * HEIGHT];
        final int[] shaded = new int[WIDTH * HEIGHT];
        final int[] expected = new int[WIDTH * HEIGHT];
        final int[] state = new int[2];
        final GameLoop[] loop = new GameLoop[1];
        loop[0] = new GameLoop(Game.loop(Scale.RATE, 0), new Log(), step ->
        {
            // Nothing to step
        }, (alpha, delta) ->
        {
            if (state[0] == 0)
            {
                state[0] = renderer.getTextureStore().create(WIDTH, HEIGHT, picture());
            }
            if (state[1] >= cases.size())
            {
                loop[0].stop();
                return;
            }
            final Case current = cases.get(state[1]);
            commands.clear();
            commands.add(state[0], 0, 0, WIDTH, HEIGHT).position(0.0F, 0.0F).layer(0);
            renderer.present(commands);
            renderer.capture(FrameSource.LOGICAL, plain);

            current.set(renderer);
            commands.effect(0, current.effect().getFilter());
            renderer.present(commands);
            renderer.capture(FrameSource.LOGICAL, shaded);

            current.cpu().apply(plain, WIDTH, HEIGHT, expected, WIDTH, HEIGHT);
            final int far = far(expected, shaded);
            if (far > OUTLIERS || far(plain, shaded) < OUTLIERS * 2)
            {
                problems.add(current.effect() + " at " + current.clock() + ": " + far + " pixels differ, "
                             + far(plain, shaded) + " changed");
            }
            state[1]++;
        });
        platform.start(loop[0], loop[0].getInbox());

        assertEquals(cases.size(), state[1]);
        assertTrue(problems.isEmpty(), problems::toString);
    }

    /**
     * An effect and its values.
     * 
     * @param effect The effect.
     * @param x The horizontal place.
     * @param y The vertical place.
     * @param clock The time.
     * @param strength The strength.
     * @param extras The values of the parameters of the effect.
     */
    private record Case(EffectFilter effect, float x, float y, float clock, float strength, float... extras)
    {
        /**
         * Give the values to a renderer.
         * 
         * @param renderer The renderer.
         */
        void set(GlRenderBackend renderer)
        {
            renderer.setParameter(effect.getFilter(), EffectFilter.ORIGIN_X.name(), x);
            renderer.setParameter(effect.getFilter(), EffectFilter.ORIGIN_Y.name(), y);
            renderer.setParameter(effect.getFilter(), EffectFilter.CLOCK.name(), clock);
            renderer.setParameter(effect.getFilter(), EffectFilter.STRENGTH.name(), strength);
            for (int i = 0; i < extras.length; i++)
            {
                renderer.setParameter(effect.getFilter(), effect.getExtras().get(i).name(), extras[i]);
            }
        }

        /**
         * Create the CPU version with the values.
         * 
         * @return The CPU version.
         */
        CpuFilter cpu()
        {
            final CpuFilter filter = effect.getCpuFilter();
            filter.setParameter(EffectFilter.ORIGIN_X.name(), x);
            filter.setParameter(EffectFilter.ORIGIN_Y.name(), y);
            filter.setParameter(EffectFilter.CLOCK.name(), clock);
            filter.setParameter(EffectFilter.STRENGTH.name(), strength);
            for (int i = 0; i < extras.length; i++)
            {
                filter.setParameter(effect.getExtras().get(i).name(), extras[i]);
            }
            return filter;
        }
    }
}
