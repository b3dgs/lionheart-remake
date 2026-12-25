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
package com.b3dgs.lionheart.editor.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.editor.Workspace;
import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.inspector.InspectorRow;
import com.b3dgs.lionengine.editor.inspector.RowKind;
import com.b3dgs.lionheart.editor.Editor;

/**
 * Test {@link ThemePanel} on a copy of the themes, without a window.
 */
final class ThemePanelTest
{
    /** The data folder of the copy. */
    @TempDir
    private Path folder;
    /** The project. */
    private Workspace workspace;
    /** The document. */
    private InspectorModel model;
    /** The files asked about. */
    private final List<String> asked = new ArrayList<>();
    /** The choices of the themes on the disk. */
    private final Map<File, ThemeChoices> made = new HashMap<>();
    /** The answer. */
    private boolean lost;

    /**
     * Open the choices of the dusk of a copy.
     * 
     * @throws IOException If a file cannot be copied.
     */
    @BeforeEach
    void open() throws IOException
    {
        ThemeData.copy(folder);
        workspace = new Workspace(EditorLauncher.createRegistry(new Editor()),
                                                  List.of(folder.toFile()));
        final File file = folder.resolve(ThemeFiles.choicesOf(ThemeData.DUSK).path()).toFile();
        workspace.open(file);
        model = new InspectorModel(workspace, file);
    }

    /**
     * Find a row.
     * 
     * @param name The member.
     * @return The row.
     */
    private InspectorRow find(String name)
    {
        return model.getRows().stream().filter(row -> name.equals(row.getName())).findFirst().orElseThrow();
    }

    /**
     * Press the button of a panel.
     * 
     * @param panel The panel.
     * @throws Exception If the event fails.
     */
    private static void press(ThemePanel panel) throws Exception
    {
        SwingUtilities.invokeAndWait(panel::make);
    }

    /**
     * Create the panel.
     * 
     * @return The panel.
     */
    private ThemePanel create()
    {
        return new ThemePanel(model, find(ThemeChoices.SOURCE), made, changed ->
        {
            asked.addAll(changed);
            return lost;
        });
    }

    /**
     * Test that the source of the choices is the row of the panel, and that the button makes the theme from the choices
     * shown, saved before or not saved yet, without a question. The window creates a panel at each change.
     * 
     * @throws Exception If the event fails.
     */
    @Test
    void testMake() throws Exception
    {
        assertEquals(RowKind.CUSTOM, find(ThemeChoices.SOURCE).getKind());
        assertEquals(ThemeInspector.NAME, find(ThemeChoices.SOURCE).getInspector());
        create();

        model.change(find(ThemeChoices.HOUR_NAME), "dawn");
        workspace.save(model.getFile());
        ThemePanel panel = create();
        press(panel);
        assertTrue(panel.getStatus().startsWith("Made "), panel.getStatus());
        model.change(find(ThemeChoices.WARMTH_NAME), Double.valueOf(0.5));
        panel = create();
        press(panel);

        assertTrue(panel.getStatus().startsWith("Made "), panel.getStatus());
        assertEquals(List.of(), asked);
        final double contrast = new ThemeFiles(folder.toFile()).getKept(ThemeData.DUSK).contrast();
        final ThemeChoices shown = new ThemeChoices(Hour.DAWN, 0.5, contrast, true, ThemeChoices.DEFAULT.base());
        assertArrayEquals(ThemeMaker.make(ThemeData.RESOURCES, ThemeData.DUSK, shown).get(ThemeData.DUSK),
                          Files.readAllBytes(folder.resolve(ThemeData.DUSK.path())));
    }

    /**
     * Test the base theme typed: posted to the document, the file refused when it is none.
     * 
     * @throws Exception If the event fails.
     */
    @Test
    void testBase() throws Exception
    {
        final ThemePanel panel = create();

        SwingUtilities.invokeAndWait(() -> panel.changeBase("worlds/world-1/theme/1-2.json"));
        assertEquals(" ", panel.getStatus());
        press(panel);
        assertTrue(panel.getStatus().startsWith("Made "), panel.getStatus());
        final byte[] dusk = Files.readAllBytes(folder.resolve(ThemeData.DUSK.path()));

        SwingUtilities.invokeAndWait(() -> panel.changeBase("worlds/world-1/theme/none.json"));
        press(panel);
        assertTrue(panel.getStatus().contains("none.json"), panel.getStatus());
        assertArrayEquals(dusk, Files.readAllBytes(folder.resolve(ThemeData.DUSK.path())));
    }

    /**
     * Test that the panel asks before it writes over a theme changed by hand.
     * 
     * @throws Exception If the event fails.
     */
    @Test
    void testChangedByHand() throws Exception
    {
        final Path file = folder.resolve(ThemeData.DUSK.path());
        final String changed = Files.readString(file).replaceFirst("\"first\": \"[0-9a-f]+\"", "\"first\": \"fff\"");
        Files.writeString(file, changed);
        final ThemePanel panel = create();

        press(panel);
        assertEquals(List.of(ThemeData.DUSK.path()), asked);
        assertEquals(changed, Files.readString(file));
        assertTrue(panel.getStatus().startsWith("Not made"), panel.getStatus());

        lost = true;
        press(panel);
        assertArrayEquals(Files.readAllBytes(new File(ThemeData.FOLDER, ThemeData.DUSK.path()).toPath()),
                          Files.readAllBytes(file));
    }
}
