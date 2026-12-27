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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.StageKind;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordedStage;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test the drawing of the dynamic effects of a cinematic: each effect of a shot runs on the screen of the cinematic
 * after the layer of what is drawn before it, with its values given to the renderer in pixels of the frame, and what
 * comes after it is drawn one layer above; a shot is drawn on one layer, as before the option, without effects or
 * without a renderer that has them.
 */
final class EffectsDrawingTest
{
    /** Height of the frame. */
    private static final int HEIGHT = 240;
    /** Width of the frame of the original. */
    private static final int WIDTH = 320;
    /** Width of the widest frame. */
    private static final int WIDE = 426;
    /** First line of the screen of the first part in the frame: its raster line 76, the frame starting at 48. */
    private static final int TOP = 28;
    /** Lines of the screen of the first part. */
    private static final int LINES = 144;
    /** Most textures looked at. */
    private static final int TEXTURES = 10_000;
    /** Tolerance of a value. */
    private static final float DELTA = 0.001F;
    /** The texts. */
    private static final StringTable STRINGS = Strings.load(Intro.RESOURCES, Strings.REFERENCE);

    /**
     * Draw the shot of a frame of the intro with its effects.
     * 
     * @param renderer The renderer of the textures.
     * @param effects The renderer of the effects, {@code null} for none.
     * @param width The width of the frame.
     * @param frame The frame of the recording.
     * @return The shot drawn.
     */
    private static Shot draw(RenderBackend renderer, RenderBackend effects, int width, int frame)
    {
        final CinematicPlayer player = Intro.effects(1L);
        Intro.until(player, frame);
        final CommandBuffer commands = new CommandBuffer(width, HEIGHT, 4096);
        try (CinematicDrawing drawing = new CinematicDrawing(Intro.RESOURCES,
                                                             renderer.getTextureStore(),
                                                             Intro.PICTURES,
                                                             HEIGHT,
                                                             effects))
        {
            drawing.render(commands, player.getShot(), STRINGS, width);
            renderer.present(commands);
        }
        return player.getShot();
    }

    /**
     * Draw a frame of the intro on the CPU and read it.
     * 
     * @param effects {@code true} to draw the effects.
     * @param width The width of the frame.
     * @param frame The frame of the recording.
     * @return The pixels of the frame.
     */
    private static int[] pixels(boolean effects, int width, int frame)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(width, HEIGHT, Game.display(), new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend renderer = new AwtRenderBackend(platform);
        EffectFilter.register(renderer);
        platform.attach(renderer);
        draw(renderer, effects ? renderer : null, width, frame);
        final int[] pixels = new int[width * HEIGHT];
        renderer.capture(FrameSource.LOGICAL, pixels);
        return pixels;
    }

    /**
     * Test the landscape in the frame of the original: the lit border of the clouds, then one effect for each light on
     * the screen of the first part, each after its own layer from that of the landscape, its place and its values given
     * to the renderer; the texts and the objects one layer above the last.
     */
    @Test
    void testEffectAfterItsLayer()
    {
        final RecordingBackend renderer = new RecordingBackend();
        EffectFilter.register(renderer);
        final Shot shot = draw(renderer, renderer, WIDTH, 500);
        final OutputFilter rays = EffectFilter.RAYS.getFilter();

        final List<RecordedStage> stages = renderer.getStages(0);
        assertEquals(6, stages.size());
        assertEquals(EffectFilter.RIM.getFilter(), stages.get(0).filter());
        assertEquals(EffectFilter.lights().stream().limit(5).map(EffectFilter::getFilter).toList(),
                     stages.stream().skip(1).map(RecordedStage::filter).toList());
        assertEquals(CinematicDrawing.LAYER + 5, stages.get(5).layer());
        assertEquals(StageKind.EFFECT, stages.get(0).kind());
        assertEquals(CinematicDrawing.LAYER, stages.get(0).layer());
        assertEquals(new Viewport(0, TOP, WIDTH, LINES), stages.get(0).viewport());

        final List<RecordedCommand> commands = renderer.getFrame(0);
        assertEquals(CinematicDrawing.LAYER, commands.get(0).getLayer());
        assertTrue(commands.size() >= 2);
        for (final RecordedCommand command : commands.subList(1, commands.size()))
        {
            assertEquals(CinematicDrawing.LAYER + 6, command.getLayer());
        }

        final OutputFilter rim = EffectFilter.RIM.getFilter();
        assertEquals(0.0F, renderer.getParameter(rim, "originX"), DELTA);
        assertEquals(TOP, renderer.getParameter(rim, "originY"), DELTA);
        assertEquals(217 / 255.0F, renderer.getParameter(rim, "red"), DELTA);
        assertEquals(167.0F, renderer.getParameter(rays, "originX"), DELTA);
        assertEquals(TOP + 90.0F, renderer.getParameter(rays, "originY"), DELTA);
        assertEquals(shot.getStep() / 50.0F, renderer.getParameter(rays, "clock"), DELTA);
        assertEquals(1.0F, renderer.getParameter(rays, "strength"), DELTA);
        assertEquals(125.0F, renderer.getParameter(rays, "reach"), DELTA);
        assertEquals(62.0F, renderer.getParameter(rays, "spread"), DELTA);
        assertEquals(15.0F, renderer.getParameter(EffectFilter.RAYS_2.getFilter(), "originX"), DELTA);
        assertEquals(1.0F, renderer.getParameter(EffectFilter.RAYS_2.getFilter(), "tone"), DELTA);
    }

    /**
     * Test the end of a drawing: nothing it gave to the renderer is left, the images of its pictures included.
     */
    @Test
    void testClose()
    {
        final RecordingBackend renderer = new RecordingBackend();
        draw(renderer, null, WIDTH, 500);
        for (int texture = 0; texture < TEXTURES; texture++)
        {
            assertFalse(renderer.isAlive(texture), "texture " + texture);
        }
    }

    /**
     * Test a wider frame: the screen of the cinematic is centred in it, and the effect with it.
     */
    @Test
    void testWideFrame()
    {
        final RecordingBackend renderer = new RecordingBackend();
        EffectFilter.register(renderer);
        draw(renderer, renderer, WIDE, 500);

        assertEquals(new Viewport((WIDE - WIDTH) / 2, TOP, WIDTH, LINES), renderer.getStages(0).get(0).viewport());
        assertEquals((WIDE - WIDTH) / 2 + 167.0F,
                     renderer.getParameter(EffectFilter.RAYS.getFilter(), "originX"),
                     DELTA);
    }

    /**
     * Test the hall: the candle, the haze then the dust, each after its own layer, the hero who walks in above them.
     */
    @Test
    void testSeveralEffects()
    {
        final RecordingBackend renderer = new RecordingBackend();
        EffectFilter.register(renderer);
        draw(renderer, renderer, WIDTH, 3600);

        final List<RecordedStage> stages = renderer.getStages(0);
        assertEquals(List.of(EffectFilter.CANDLE.getFilter(), EffectFilter.HAZE.getFilter(), EffectFilter.DUST.getFilter()),
                     stages.stream().map(RecordedStage::filter).toList());
        assertEquals(List.of(CinematicDrawing.LAYER, CinematicDrawing.LAYER + 1, CinematicDrawing.LAYER + 2),
                     stages.stream().map(RecordedStage::layer).toList());
        final List<RecordedCommand> commands = renderer.getFrame(0);
        assertEquals(CinematicDrawing.LAYER + 3, commands.get(commands.size() - 1).getLayer());
        assertEquals(CinematicDrawing.LAYER, commands.get(commands.size() - 2).getLayer());
    }

    /**
     * Test what draws no effect: a drawing without a renderer of the effects, and a renderer on which they are not
     * registered. Everything is then on the layer of the original, and no stage is added.
     */
    @Test
    void testNoEffectDrawn()
    {
        final RecordingBackend none = new RecordingBackend();
        draw(none, null, WIDTH, 500);
        final RecordingBackend unregistered = new RecordingBackend();
        draw(unregistered, unregistered, WIDTH, 500);

        for (final RecordingBackend renderer : List.of(none, unregistered))
        {
            assertTrue(renderer.getStages(0).isEmpty());
            for (final RecordedCommand command : renderer.getFrame(0))
            {
                assertEquals(CinematicDrawing.LAYER, command.getLayer());
            }
        }
    }

    /**
     * Test the pixels on the CPU: the effects change pixels of the landscape and only inside the screen of the cinematic;
     * the frame of the original is the middle of the widest frame, effect included.
     */
    @Test
    void testPixels()
    {
        final int[] plain = pixels(false, WIDTH, 500);
        final int[] dynamic = pixels(true, WIDTH, 500);
        final int[] wide = pixels(true, WIDE, 500);

        int changed = 0;
        for (int i = 0; i < plain.length; i++)
        {
            final int y = i / WIDTH;
            changed += plain[i] == dynamic[i] ? 0 : 1;
            assertTrue(plain[i] == dynamic[i] || y >= TOP && y < TOP + LINES, "Line " + y);
        }
        assertTrue(changed > 5000, "Pixels " + changed);

        final int[] middle = new int[plain.length];
        for (int y = 0; y < HEIGHT; y++)
        {
            System.arraycopy(wide, y * WIDE + (WIDE - WIDTH) / 2, middle, y * WIDTH, WIDTH);
        }
        assertArrayEquals(dynamic, middle);
    }

    /**
     * Test that the light of the landscape is seen to move: half a second later, before the picture scrolls, a part of
     * the pixels the original leaves as they were changed by an amount the eye sees.
     */
    @Test
    void testLightMoves()
    {
        final int[] plain = pixels(false, WIDTH, 590);
        final int[] plainLater = pixels(false, WIDTH, 615);
        final int[] first = pixels(true, WIDTH, 590);
        final int[] later = pixels(true, WIDTH, 615);

        int seen = 0;
        for (int i = 0; i < first.length; i++)
        {
            int most = 0;
            for (int shift = 0; shift <= 16; shift += 8)
            {
                most = Math.max(most, Math.abs((first[i] >> shift & 0xFF) - (later[i] >> shift & 0xFF)));
            }
            seen += plain[i] == plainLater[i] && most > 24 ? 1 : 0;
        }
        assertTrue(seen > WIDTH * LINES / 100, "Pixels " + seen);
    }
}
