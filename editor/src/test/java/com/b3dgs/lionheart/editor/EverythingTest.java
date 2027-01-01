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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.edit.EditDocument;
import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.editor.ViewScene;
import com.b3dgs.lionengine.editor.Workspace;
import com.b3dgs.lionengine.editor.swing.GameTool;
import com.b3dgs.lionengine.editor.swing.GameToolFactory;
import com.b3dgs.lionengine.editor.view.PreviewScenes;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.editor.checkpoint.CheckpointTool;
import com.b3dgs.lionheart.editor.ground.GroundLibrary;
import com.b3dgs.lionheart.editor.ground.GroundTool;
import com.b3dgs.lionheart.editor.object.ObjectTool;

/**
 * Open everything the editor can open and use each tool at random on every level, without a window: nothing fails, and
 * nothing offered is refused. A failure tells the seed and the last gestures.
 */
final class EverythingTest
{
    /** The gestures on a level with a tool. */
    private static final int GESTURES = 8;
    /** The kinds of gestures. */
    private static final int KINDS = 6;
    /** How far a drag goes, tiles. */
    private static final int FAR = 30;
    /** The seed. */
    private static final long SEED = 7L;

    /** The grounds, learned once for each tileset. */
    private static final GroundLibrary GROUNDS = new GroundLibrary();

    /** The files of the game. */
    private static List<String> keys;

    /**
     * List the files of the game.
     * 
     * @throws IOException If the folder cannot be read.
     */
    @BeforeAll
    static void list() throws IOException
    {
        keys = getKeys();
    }

    /**
     * Get the files of the game.
     * 
     * @return Their keys.
     * @throws IOException If the folder cannot be read.
     */
    private static List<String> getKeys() throws IOException
    {
        final Path data = ToolBench.DATA.toPath();
        try (Stream<Path> files = Files.walk(data))
        {
            return files.map(file -> data.relativize(file).toString().replace(File.separatorChar, '/'))
                        .filter(key -> key.endsWith(".json"))
                        .sorted()
                        .toList();
        }
    }

    /**
     * Get the levels of the game.
     * 
     * @return Their keys.
     * @throws IOException If the folder cannot be read.
     */
    static List<String> getLevels() throws IOException
    {
        return getKeys().stream().filter(key -> key.startsWith("worlds/") && key.endsWith("/level.json")).toList();
    }

    /**
     * Test that every file opens, and that the view of each one that has a view is drawn.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testViews() throws IOException
    {
        final Workspace workspace = new Workspace(EditorLauncher.createRegistry(new Editor()), List.of(ToolBench.DATA));
        int views = 0;
        for (final String key : keys)
        {
            final File file = new File(ToolBench.DATA, key);
            final EditDocument document = open(workspace, file);
            if (document != null && PreviewScenes.has(workspace.getRegistry(), document.getFormat()))
            {
                assertDoesNotThrow(() -> draw(workspace, file), key);
                views++;
            }
        }
        assertTrue(views > keys.size() / 4, () -> "Views among " + keys.size() + " files");
    }

    /**
     * Open a file.
     * 
     * @param workspace The project.
     * @param file The file.
     * @return Its document, {@code null} for a file the editor does not edit, as the sources of the pictures.
     * @throws IOException If it cannot be read.
     */
    private static EditDocument open(Workspace workspace, File file) throws IOException
    {
        EditDocument document = null;
        try
        {
            document = workspace.open(file);
        }
        catch (final DefinitionException exception)
        {
            assertTrue(exception.getMessage().startsWith("No edit format"), exception::getMessage);
        }
        return document;
    }

    /**
     * Draw the view of a file.
     * 
     * @param workspace The project.
     * @param file The file.
     */
    private static void draw(Workspace workspace, File file)
    {
        final CommandBuffer buffer = new CommandBuffer(320, 240, 1);
        final ViewScene scene = ToolBench.createView(workspace, file);
        for (int i = 0; i < 2; i++)
        {
            scene.update(0.02);
            buffer.clear();
            scene.render(buffer, 1.0);
        }
        scene.close();
    }

    /**
     * Test that the objects and the checkpoints of a level can be used at random: no gesture fails, and no change is
     * refused.
     * 
     * @param level The level.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @MethodSource("getLevels")
    void testTools(String level) throws IOException
    {
        for (final GameToolFactory factory : List.<GameToolFactory>of(context -> new GroundTool(context, GROUNDS),
                                                                      ObjectTool::new,
                                                                      CheckpointTool::new))
        {
            final ToolBench bench = new ToolBench(ToolBench.DATA, level);
            GROUNDS.learn(GroundLibrary.getSources(bench.getWorkspace()), getTileset(bench.getLevel()));
            final GameTool tool = factory.create(bench);
            bench.show(tool);
            final RandomHand hand = new RandomHand(SEED);
            for (int i = 0; i < GESTURES; i++)
            {
                assertDoesNotThrow(() -> use(bench, tool, hand), () -> tool.getName() + ", " + hand);
                assertEquals(List.of(), bench.getRefusals(), () -> tool.getName() + ", " + hand);
            }
        }
    }

    /**
     * Get the tiles of a level.
     * 
     * @param level The level.
     * @return The key of the tileset of its ground.
     */
    private static ResourceKey getTileset(Level level)
    {
        return level.layers()
                    .stream()
                    .filter(TileLayer.class::isInstance)
                    .map(layer -> ((TileLayer) layer).tileset())
                    .findFirst()
                    .orElseThrow();
    }

    /**
     * Use a tool once at random.
     * 
     * @param bench The tab.
     * @param tool The tool.
     * @param hand The hand.
     */
    private static void use(ToolBench bench, GameTool tool, RandomHand hand)
    {
        final int width = bench.getLevel().width();
        final int height = bench.getLevel().height();
        final double x = hand.pick(2 * width) / 2.0;
        final double y = hand.pick(2 * height) / 2.0;
        switch (hand.pick(KINDS))
        {
            case 0, 1 ->
            {
                final double toX = x + hand.pick(FAR) - FAR / 2;
                final double toY = y + hand.pick(FAR) - FAR / 2;
                hand.tell("drag " + x + ' ' + y + " to " + toX + ' ' + toY);
                bench.drag(hand.pick(KINDS) == 0, x, y, toX, toY);
            }
            case 2 ->
            {
                hand.tell("click " + x + ' ' + y);
                bench.click(x, y);
            }
            case 3, 4 ->
            {
                Stream.of(tool.getPalette(), tool.getProperties())
                      .filter(Objects::nonNull)
                      .forEach(form -> hand.use(form, List.of()));
            }
            default ->
            {
                hand.tell("undo");
                if (bench.getChanges() > 0)
                {
                    bench.undo();
                }
            }
        }
        bench.draw();
    }
}
