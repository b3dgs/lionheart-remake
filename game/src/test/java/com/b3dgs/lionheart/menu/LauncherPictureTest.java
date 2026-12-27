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
package com.b3dgs.lionheart.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.platform.awt.AwtSurface;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.FrameSource;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the pictures of the launcher menu, drawn with the AWT renderer: every panel in the six languages, in the frame
 * of the base view and in the one of the wide view. With {@code -Dlionheart.frames=<folder>}, each picture is written
 * there.
 */
final class LauncherPictureTest
{
    /** Property of the folder where the pictures are written. */
    private static final String FRAMES = "lionheart.frames";
    /** Capacity of the buffer of the frame. */
    private static final int CAPACITY = 1024;
    /** Mask of the colour, without the alpha. */
    private static final int RGB = 0xFFFFFF;
    /** Shift of the alpha. */
    private static final int ALPHA = 24;
    /** The panels, by the name of their picture. */
    private static final Map<String, BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> PANELS = createPanels();

    /**
     * Create the panels.
     * 
     * @return The panels, by the name of their picture.
     */
    private static Map<String, BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> createPanels()
    {
        final Map<String, BiFunction<LauncherModel, LauncherNavigator, LauncherPanel>> panels = new LinkedHashMap<>();
        panels.put("home", LauncherPanels::home);
        panels.put("options", LauncherPanels::options);
        panels.put("display", LauncherPanels::display);
        panels.put("sound", LauncherPanels::sound);
        panels.put("controls", LauncherPanels::controls);
        panels.put("keys", (model, navigator) -> LauncherPanels.keys(model, navigator, 0));
        panels.put("keys-second", (model, navigator) -> LauncherPanels.keys(model, navigator, 1));
        panels.putAll(ShownNetwork.createPanels());
        return panels;
    }

    /**
     * Create a page in a language, on a platform without touch controls.
     * 
     * @param language The language.
     * @param mode The number of modes from the story.
     * @param panel The panel shown, {@code null} for the first one.
     * @return The page.
     */
    private static LauncherPage page(String language,
                                     int mode,
                                     BiFunction<LauncherModel, LauncherNavigator, LauncherPanel> panel)
    {
        final LauncherModel model = new LauncherFixture().model(new LauncherModel.Features(filter -> true,
                                                                                           false,
                                                                                           true,
                                                                                           true,
                                                                                           language),
                                                                true);
        model.changeLanguage(-1);
        model.changeLanguage(1);
        if (mode != 0)
        {
            model.changeMode(mode);
        }
        final LauncherPage page = new LauncherPage(LauncherPanels.first(model));
        if (panel != null)
        {
            page.open(() -> panel.apply(model, page));
        }
        return page;
    }

    /**
     * Draw a page.
     * 
     * @param page The page.
     * @param size The size of the frame.
     * @return The colours of the frame.
     */
    private static int[] draw(LauncherPage page, ViewSize size)
    {
        final HeadlessPlatform platform = new HeadlessPlatform(size.width(),
                                                               size.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        final Canvas canvas = new Canvas();
        platform.setCapability(AwtSurface.class, () -> canvas);
        final AwtRenderBackend backend = new AwtRenderBackend(platform);
        platform.attach(backend);
        final MenuFade fade = new MenuFade();
        fade.fadeUp();
        for (int i = 0; i <= MenuFade.STEPS; i++)
        {
            fade.step();
        }
        try (LauncherScreen screen = new LauncherScreen(LauncherFixture.RESOURCES,
                                                        backend.getTextureStore(),
                                                        new LauncherLayout(size.width(), size.height(), true)))
        {
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            screen.render(commands, page, fade);
            backend.present(commands);
            final int[] pixels = new int[size.width() * size.height()];
            backend.capture(FrameSource.LOGICAL, pixels);
            return pixels;
        }
    }

    /**
     * Write a picture if the folder of the pictures is given.
     * 
     * @param name The name of the picture, without extension.
     * @param pixels The colours.
     * @param size The size of the picture.
     * @throws IOException If the file cannot be written.
     */
    private static void write(String name, int[] pixels, ViewSize size) throws IOException
    {
        final String folder = System.getProperty(FRAMES);
        if (folder != null)
        {
            final BufferedImage image = new BufferedImage(size.width(), size.height(), BufferedImage.TYPE_INT_RGB);
            image.setRGB(0, 0, size.width(), size.height(), pixels, 0, size.width());
            Files.createDirectories(Path.of(folder));
            ImageIO.write(image, "png", Path.of(folder, name + ".png").toFile());
        }
    }

    /**
     * Count the pixels of the frame picture that a frame does not show as they are.
     * 
     * @param pixels The colours of the frame.
     * @param size The size of the frame.
     * @param picture The frame picture.
     * @return The number of pixels hidden by a text, or not drawn.
     */
    private static int hidden(int[] pixels, ViewSize size, PixelBuffer picture)
    {
        final int left = (size.width() - picture.getWidth()) / 2;
        final int top = (size.height() - picture.getHeight()) / 2;
        int hidden = 0;
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                final int pixel = picture.getPixel(x, y);
                if (pixel >>> ALPHA != 0 && ((pixels[(top + y) * size.width() + left + x] ^ pixel) & RGB) != 0)
                {
                    hidden++;
                }
            }
        }
        return hidden;
    }

    /**
     * Test every panel in every language and in both frames: the whole frame picture is drawn, and no text nor the logo
     * is over it.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testPanels() throws IOException
    {
        final PixelBuffer picture = new ImageCache(LauncherFixture.RESOURCES,
                                                   new RecordingBackend())
                                                       .load(new ResourceKey("menu/launcher-frame.png")).copyToBuffer();
        final List<String> problems = new ArrayList<>();
        for (final Map.Entry<String, ViewSize> view : Map.of("base", new ViewSize(640, 480), "wide", new ViewSize(852, 480))
                                                         .entrySet())
        {
            for (final String language : Strings.LANGUAGES)
            {
                for (final String panel : PANELS.keySet())
                {
                    final String name = view.getKey() + "-" + panel + "-" + language;
                    final LauncherPage page = page(language, 0, "home".equals(panel) ? null : PANELS.get(panel));
                    final int[] pixels = draw(page, view.getValue());
                    write(name, pixels, view.getValue());
                    final int hidden = hidden(pixels, view.getValue(), picture);
                    if (hidden > 0)
                    {
                        problems.add(name + ": " + hidden + " pixels");
                    }
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    /**
     * Test the first panel of the speedrun and of the random mode, which show a row more: the other rows and the
     * actions are drawn at the same places.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testModes() throws IOException
    {
        final ViewSize size = new ViewSize(852, 480);
        final int[] story = draw(page(Strings.REFERENCE, 0, null), size);
        for (int mode = 1; mode <= 3; mode++)
        {
            final LauncherPage page = page(Strings.REFERENCE, mode, null);
            final int[] pixels = draw(page, size);
            write("mode-" + mode, pixels, size);
            final LauncherPlan plan = new LauncherLayout(size.width(), size.height(), true).plan(page.getPanel(),
                                                                                                 (text, large) -> 1);
            final int actions = plan.getRowY(page.getPanel().countRows()) * size.width();
            int differences = 0;
            for (int i = actions; i < pixels.length; i++)
            {
                differences += pixels[i] == story[i] ? 0 : 1;
            }
            assertEquals(0, differences, "the actions of the mode " + mode);
            assertTrue(plan.getHintY() < plan.getRowY(page.getPanel().countRows()));
        }
    }
}
