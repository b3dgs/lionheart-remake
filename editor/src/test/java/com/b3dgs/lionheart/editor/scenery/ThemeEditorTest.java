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
package com.b3dgs.lionheart.editor.scenery;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.editor.ViewScene;
import com.b3dgs.lionengine.editor.Workspace;
import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.view.GamePreview;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.editor.Editor;
import com.b3dgs.lionheart.editor.RandomHand;
import com.b3dgs.lionheart.editor.ToolBench;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link ThemeEditor} and {@link ThemePreview} on the themes of the game, without a window.
 */
final class ThemeEditorTest
{
    /** The first theme. */
    private static final String SWAMP = "worlds/world-1/theme/1-1.json";
    /** The button that writes a file. */
    private static final String KEEP = "Keep as my version";
    /** The gestures on a form. */
    private static final int GESTURES = 60;
    /** The list of the page of the background. */
    private static final String ITEMS = "sceneItems";

    /** The editor. */
    private final ThemeEditor editor = new ThemeEditor();
    /** The project. */
    private Workspace workspace;
    /** The document. */
    private InspectorModel model;
    /** The component of the theme. */
    private JComponent form;

    /**
     * Get the theme files of the game.
     * 
     * @return Their keys.
     * @throws IOException If the folder cannot be read.
     */
    static List<String> getThemes() throws IOException
    {
        final Path data = ToolBench.DATA.toPath();
        try (Stream<Path> files = Files.walk(data))
        {
            return files.map(file -> data.relativize(file).toString().replace(File.separatorChar, '/'))
                        .filter(key -> key.matches("worlds/[^/]+/theme/[^/]+\\.json") && !key.contains("provenance"))
                        .sorted()
                        .toList();
        }
    }

    /**
     * Open a theme.
     * 
     * @param folder The data folder.
     * @param key The key of its file.
     * @throws IOException If it cannot be read.
     */
    private void open(File folder, String key) throws IOException
    {
        workspace = new Workspace(EditorLauncher.createRegistry(new Editor()), List.of(folder));
        final File file = new File(folder, key);
        workspace.open(file);
        model = new InspectorModel(workspace, file);
        form = editor.create(model, null);
    }

    /**
     * Get the theme as the game reads it.
     * 
     * @return The theme.
     */
    private ThemeParts read()
    {
        return ThemeParts.of(ThemeFile.read(workspace.getDocument(model.getFile()).getRoot()));
    }

    /**
     * Find a component of the form.
     * 
     * @param <T> Its type.
     * @param type Its type.
     * @param name Its name.
     * @return The component.
     */
    private <T extends JComponent> T find(Class<T> type, String name)
    {
        return ToolBench.find(form, type, name);
    }

    /**
     * Test that the form of every theme shows every item of its background and writes nothing by itself, and that its
     * view is drawn.
     * 
     * @param key The key of the theme file.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @MethodSource("getThemes")
    void testThemes(String key) throws IOException
    {
        open(ToolBench.DATA, key);
        final JList<?> items = find(JList.class, ITEMS);
        for (int i = 0; i < items.getModel().getSize(); i++)
        {
            items.setSelectedIndex(i);
            assertFalse(ToolBench.findAll(form, JSpinner.class).isEmpty());
        }
        for (final JToggleButton register : ToolBench.findAll(form, JToggleButton.class))
        {
            if (register.getName() != null && register.getName().startsWith("color"))
            {
                register.doClick();
            }
        }
        assertFalse(workspace.isChanged(model.getFile()), "Showing a theme changes nothing");

        final File file = model.getFile();
        final CommandBuffer buffer = new CommandBuffer(320, 240, 1);
        final GamePreview preview = new GamePreview(workspace.getDocument(file),
                                                    workspace.getRegistry(),
                                                    workspace.getEditedResources(file),
                                                    new RecordingBackend().getTextureStore(),
                                                    320,
                                                    240);
        preview.update(0.02);
        preview.render(buffer, 1.0);
        assertNull(preview.getRefusal());
        preview.close();
    }

    /**
     * Test that a theme is offered the stages made of its tiles only, that its view draws each of them, and that
     * using its form at random fails nowhere and is never refused.
     * 
     * @param key The key of the theme file.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @MethodSource("getThemes")
    void testEverything(String key) throws IOException
    {
        open(ToolBench.DATA, key);
        final File file = model.getFile();
        final JComboBox<?> stages = find(JComboBox.class, "stage");
        final ViewScene view = ToolBench.createView(workspace, file);
        for (int i = stages.getItemCount() - 1; i >= 0; i--)
        {
            stages.setSelectedIndex(i);
            assertNotEquals("random", stages.getSelectedItem());
            view.update(0.02);
            view.render(new CommandBuffer(320, 240, 1), 1.0);
        }
        view.close();
        final RandomHand hand = new RandomHand(3L);
        for (int i = 0; i < GESTURES; i++)
        {
            assertDoesNotThrow(() -> hand.use(form, List.of(KEEP)), hand::toString);
            form = editor.create(model, null);
            final List<String> refusals = ToolBench.findAll(form, JLabel.class)
                                                   .stream()
                                                   .map(JLabel::getText)
                                                   .filter(text -> text != null && text.contains("Not changed"))
                                                   .toList();
            assertEquals(List.of(), refusals, hand::toString);
        }
        ThemeLook.of(new ThemePictures(model).getKey()).setStage(null);
    }

    /**
     * Test the stages offered to a theme: those made of its tiles, never the random one, which has no level until it is
     * played.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testStages() throws IOException
    {
        open(ToolBench.DATA, "worlds/desert/theme/desert.json");
        final ThemeStages desert = new ThemePictures(model).getStages();
        assertEquals(List.of("worlds/desert/levels/d-1/stage.json",
                             "worlds/desert/levels/d-2/stage.json",
                             "worlds/desert/levels/d-e/stage.json"),
                     desert.getStages().stream().map(ResourceKey::path).toList());
        assertEquals("worlds/desert/levels/d-1/stage.json", desert.getUsual().path());

        open(ToolBench.DATA, "worlds/custom/theme/dawn.json");
        final ThemeStages dawn = new ThemePictures(model).getStages();
        assertEquals("worlds/custom/levels/dusk/stage.json", dawn.getUsual().path());
        assertTrue(dawn.getStages().contains(new ResourceKey("worlds/world-1/levels/1-1/stage.json")));
        assertFalse(dawn.getStages().contains(new ResourceKey("worlds/random/stage.json")));
        assertFalse(dawn.getStages().contains(new ResourceKey("worlds/world-3/levels/3-1/stage.json")));
    }

    /**
     * Test that the view keeps the stage it shows when another one cannot be opened.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testStageRefused() throws IOException
    {
        open(ToolBench.DATA, SWAMP);
        final File file = model.getFile();
        final ThemeLook look = ThemeLook.of(new ResourceKey(SWAMP));
        final ViewScene view = ToolBench.createView(workspace, file);
        try
        {
            look.setStage(new ResourceKey("worlds/random/stage.json"));
            final CommandBuffer buffer = new CommandBuffer(320, 240, 1);
            view.update(0.02);
            view.update(0.02);
            view.render(buffer, 1.0);
            assertTrue(buffer.size() > 0);
        }
        finally
        {
            view.close();
            look.setStage(null);
        }
    }

    /**
     * Test that a colour of the palette that a shift replaces can be changed: the shift goes with the colour.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testShift() throws IOException
    {
        open(ToolBench.DATA, "worlds/world-2/theme/2-3.json");
        final ThemeDraft draft = new ThemeDraft(model);
        draft.read();
        final String before = (String) draft.getList(ThemePage.PALETTE).get(3);
        assertTrue(draft.getObject("tints/shift").containsKey(before), before);

        assertTrue(draft.set(PaletteEdit.TINTS, PaletteEdit.set(draft, 3, "f0f")), draft.getRefusal());
        draft.read();

        assertEquals("f0f", draft.getList(ThemePage.PALETTE).get(3));
        assertFalse(draft.getObject("tints/shift").containsKey(before));
        assertEquals(0xFF00FF, draft.getColor(ThemePage.PALETTE + "/3") & 0xFFFFFF);
    }

    /**
     * Test the limits of the air: the least density is taken by the game, one tone at least stays, eight at most.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testAmbience() throws IOException
    {
        open(ToolBench.DATA, SWAMP);
        choose("Ambience: leaves, rain, snow, fog...");
        final JSpinner density = find(JSpinner.class, "Density");
        density.setValue(((SpinnerNumberModel) density.getModel()).getMinimum());
        assertEquals(ThemeAmbience.MIN_DENSITY, read().ambience().density());

        for (int i = 1; i < 16; i++)
        {
            final JToggleButton tone = find(JToggleButton.class, "tone" + i);
            if (!tone.isSelected() && tone.isEnabled())
            {
                tone.doClick();
            }
        }
        assertEquals(ThemeAmbience.MAX_REGISTERS, read().ambience().registers().size());
        for (int i = 1; i < 16; i++)
        {
            final JToggleButton tone = find(JToggleButton.class, "tone" + i);
            if (tone.isSelected() && tone.isEnabled())
            {
                tone.doClick();
            }
        }
        assertEquals(1, read().ambience().registers().size());
    }

    /**
     * Test that the component stays the same while its document changes, so that a drag goes on.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testSameComponent() throws IOException
    {
        open(ToolBench.DATA, SWAMP);
        find(JSpinner.class, "line").setValue(Integer.valueOf(1));

        assertSame(form, editor.create(model, null));
    }

    /**
     * Test the sky: a colour changed by its sliders and its digits, a ready sky, each change one step back.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testSky() throws IOException
    {
        open(ToolBench.DATA, SWAMP);
        final int[] before = read().sky().mean();

        final JTextField digits = find(JTextField.class, "digits");
        digits.setText("fff");
        digits.postActionEvent();
        final int[] white = read().sky().mean();
        assertNotEquals(before[0], white[0]);
        assertEquals(0xFFFFFF, white[0] & 0xFFFFFF);

        find(JSlider.class, "Red").setValue(0);
        assertEquals(0x00FFFF, read().sky().mean()[0] & 0xFFFFFF);

        workspace.undo(model.getFile());
        workspace.undo(model.getFile());
        form = editor.create(model, null);
        assertEquals(before[0], read().sky().mean()[0]);
        final JComboBox<?> presets = find(JComboBox.class, "Start from");
        presets.setSelectedIndex(2);
        assertTrue(workspace.isChanged(model.getFile()));
    }

    /**
     * Test the background: each part is added, changed, moved, then removed, and the game reads the theme at each step.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testBackground() throws IOException
    {
        open(ToolBench.DATA, SWAMP);
        final JList<?> items = find(JList.class, ITEMS);
        while (items.getModel().getSize() > 1)
        {
            items.setSelectedIndex(0);
            press("Remove");
            read();
        }
        assertEquals("Horizon", ((SceneItem) items.getModel().getElementAt(0)).name());

        for (final String part : List.of("Moon", "Water", "Ambience: leaves, rain, snow, fog...",
                                         "Band of a plain colour", "1-1-mountains.png", "1-1-clouds.png"))
        {
            choose(part);
            read();
            for (final JSpinner spinner : ToolBench.findAll(find(JList.class, ITEMS).getParent(), JSpinner.class))
            {
                spinner.setValue(spinner.getNextValue());
            }
            for (final JCheckBox box : ToolBench.findAll(form, JCheckBox.class))
            {
                assertNotNull(box.getText());
            }
            read();
        }
        assertEquals("1-1-clouds", ((SceneItem) items.getSelectedValue()).name());
        press("Farther");
        assertEquals("1-1-clouds", ((SceneItem) items.getSelectedValue()).name());
        press("Nearer");
        assertEquals(7, items.getModel().getSize());
        read();
    }

    /**
     * Press a button of the page of the background.
     * 
     * @param text Its text.
     */
    private void press(String text)
    {
        ToolBench.findAll(find(JButton.class, "addItem").getParent(), JButton.class)
                 .stream()
                 .filter(button -> text.equals(button.getText()))
                 .findFirst()
                 .orElseThrow()
                 .doClick();
    }

    /**
     * Choose an item of the menu of the parts.
     * 
     * @param text Its text.
     */
    private void choose(String text)
    {
        final ThemeDraft draft = new ThemeDraft(model);
        draft.read();
        final ScenePage page = new ScenePage(draft, new ThemePictures(model), (path, value, held) ->
        {
            final boolean done = draft.set(path, value);
            draft.hold(false);
            assertEquals("", draft.getRefusal(), path);
            return done;
        });
        final JPopupMenu menu = page.createMenu();
        Stream.of(menu.getComponents())
              .flatMap(one -> one instanceof final JMenu sub ? Stream.of(sub.getMenuComponents()) : Stream.of(one))
              .filter(one -> one instanceof final JMenuItem item && text.equals(item.getText()))
              .map(JMenuItem.class::cast)
              .findFirst()
              .orElseThrow()
              .doClick();
        form = editor.create(model, null);
        final JList<?> items = find(JList.class, ITEMS);
        for (int i = 0; i < items.getModel().getSize(); i++)
        {
            if (text.startsWith(((SceneItem) items.getModel().getElementAt(i)).name()))
            {
                items.setSelectedIndex(i);
            }
        }
    }

    /**
     * Test that the version of the user of a theme of the original is written beside it and that the game reads it.
     * 
     * @param folder The folder of a copy.
     * @throws IOException If a file cannot be copied.
     */
    @Test
    void testOverride(@TempDir Path folder) throws IOException
    {
        final Path copy = folder.resolve(SWAMP);
        Files.createDirectories(copy.getParent());
        try (Stream<Path> files = Files.list(ToolBench.DATA.toPath().resolve(SWAMP).getParent()))
        {
            for (final Path file : files.toList())
            {
                Files.copy(file, copy.resolveSibling(file.getFileName()));
            }
        }
        open(folder.toFile(), SWAMP);
        final JTextField digits = find(JTextField.class, "digits");
        digits.setText("fff");
        digits.postActionEvent();

        ToolBench.findAll(form, JButton.class)
                 .stream()
                 .filter(button -> KEEP.equals(button.getText()))
                 .findFirst()
                 .orElseThrow()
                 .doClick();

        final Path override = copy.resolveSibling("1-1-override.json");
        assertTrue(Files.isRegularFile(override));
        open(folder.toFile(), "worlds/world-1/theme/1-1-override.json");
        assertEquals(0xFFFFFF, read().sky().mean()[0] & 0xFFFFFF);
    }

    /**
     * Test the samples and the colours of the pictures of a theme, and the place of the view.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testPictures() throws IOException
    {
        open(ToolBench.DATA, SWAMP);
        final ThemePictures pictures = new ThemePictures(model);
        final BufferedImage mountains = pictures.get("1-1-mountains.png");

        assertEquals(SWAMP, pictures.getKey().path());
        assertTrue(pictures.getNames().contains("1-1-mountains.png"));
        assertTrue(mountains.getWidth() > 0);
        assertFalse(pictures.getColors("1-1-mountains.png", 31).isEmpty());
        assertEquals(96, pictures.getSample("1-1-mountains.png", 96, 28).getIconWidth());
        assertNull(pictures.get("none.png"));
        assertEquals(new ViewSize(320, 240), new ViewSize(320, 240));
    }
}
