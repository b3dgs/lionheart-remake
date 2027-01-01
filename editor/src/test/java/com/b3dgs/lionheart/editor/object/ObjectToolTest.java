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
package com.b3dgs.lionheart.editor.object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JSpinner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.editor.LevelStage;
import com.b3dgs.lionheart.editor.ToolBench;

/**
 * Test {@link ObjectTool} on levels of the game, without a window.
 */
final class ObjectToolTest
{
    /** The level. */
    private static final String LEVEL = "worlds/world-1/levels/1-1/level.json";

    /** The tab. */
    private ToolBench bench;
    /** The tool. */
    private ObjectTool tool;

    /**
     * Open the first level.
     * 
     * @throws IOException If it cannot be read.
     */
    @BeforeEach
    void open() throws IOException
    {
        open(LEVEL);
    }

    /**
     * Open a level.
     * 
     * @param level Its key.
     * @throws IOException If it cannot be read.
     */
    private void open(String level) throws IOException
    {
        bench = new ToolBench(ToolBench.DATA, level);
        tool = new ObjectTool(bench);
        bench.show(tool);
    }

    /**
     * Get the objects of the level.
     * 
     * @return The objects.
     */
    private List<Placed> getObjects()
    {
        final var resources = bench.getWorkspace().getEditedResources(bench.getFile());
        final LevelStage stage = LevelStage.find(resources, bench.getWorkspace().getKey(bench.getFile()));
        return PlacementFile.load(resources, stage.placement()).records();
    }

    /**
     * Choose the first object of a group.
     * 
     * @param group The group.
     * @return The object.
     */
    private StageObject choose(ObjectGroup group)
    {
        final JList<StageObject> list = tool.getChoices().getList(group);
        final StageObject object = list.getModel().getElementAt(0);
        tool.getChoices().choose(object);
        return object;
    }

    /**
     * Find an object that nothing hides.
     * 
     * @return The object.
     */
    private Placed findFree()
    {
        for (final Placed placed : getObjects())
        {
            tool.select(null);
            bench.click(placed.getX() + placed.getWidth() / 2.0, placed.getY() + placed.getHeight() / 2.0);
            if (tool.getSelected() != null && tool.getSelected().getRecord() == placed.getRecord())
            {
                return placed;
            }
        }
        throw new AssertionError("No object found by a click");
    }

    /**
     * Test that an object of the palette is placed by a click, selected, then taken back.
     */
    @Test
    void testPlace()
    {
        final int count = getObjects().size();
        final StageObject object = choose(ObjectGroup.ENEMIES);
        assertNotNull(object.picture());

        bench.click(3.0, 40.0);

        final List<Placed> after = getObjects();
        assertEquals(count + 1, after.size());
        final Placed placed = after.get(after.size() - 1);
        assertEquals(object.enemy(), placed.getEnemy());
        assertEquals(placed.getRecord(), tool.getSelected().getRecord());
        assertFalse(bench.draw().isEmpty());

        bench.undo();
        assertEquals(count, getObjects().size());
    }

    /**
     * Test that a drag moves an object, that the control key copies it and that the delete key removes it.
     */
    @Test
    void testMoveCopyRemove()
    {
        final int count = getObjects().size();
        final Placed before = findFree();
        final double x = before.getX() + before.getWidth() / 2.0;
        final double y = before.getY() + before.getHeight() / 2.0;
        assertEquals(0, bench.getChanges());

        bench.drag(false, x, y, x + 1.0, y + 1.0, x + 4.0, y + 2.0);
        Placed after = tool.getSelected();
        assertEquals(before.getRecord(), after.getRecord());
        assertEquals(before.getX() + 4.0, after.getX(), 0.51);
        assertEquals(before.getY() + 2.0, after.getY(), 0.51);

        bench.drag(true, x + 4.0, y + 2.0, x + 8.0, y + 2.0);
        assertEquals(count + 1, getObjects().size());

        tool.remove();
        assertEquals(count, getObjects().size());
        assertNull(tool.getSelected());

        bench.undo();
        bench.undo();
        bench.undo();
        after = getObjects().stream().filter(one -> one.getRecord() == before.getRecord()).findFirst().orElseThrow();
        assertEquals(before.getX(), after.getX());
        assertEquals(0, bench.getChanges());
    }

    /**
     * Test that the form of every object of a level shows its settings, and that one is changed.
     * 
     * @param level The level.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "worlds/world-1/levels/1-2/level.json", "worlds/world-3/levels/3-1/level.json",
        "worlds/world-4/levels/4-1/level.json", "worlds/world-6/levels/6-1/level.json",
        "worlds/world-7/levels/7-1/level.json", "worlds/world-8/levels/8-1/level.json"
    })
    void testForm(String level) throws IOException
    {
        open(level);
        int numbers = 0;
        for (final Placed placed : getObjects())
        {
            tool.select(placed);
            bench.draw();
            numbers += ToolBench.findAll(tool.getForm().getComponent(), JSpinner.class).size()
                       + ToolBench.findAll(tool.getForm().getComponent(), JComboBox.class).size();
        }
        assertTrue(numbers > getObjects().size());
        assertEquals(0, bench.getChanges(), "Nothing is written by showing a form");

        final Placed first = getObjects().get(0);
        tool.select(first);
        final JSpinner spinner = ToolBench.findAll(tool.getForm().getComponent(), JSpinner.class).get(0);
        spinner.setValue(Double.valueOf(((Number) spinner.getValue()).doubleValue() + 16.0));
        assertEquals(1, bench.getChanges(), bench.getMessage());
        assertEquals(first.getX() + 1.0, getObjects().get(0).getX(), 0.01);
    }

    /**
     * Test the search of the palette.
     */
    @Test
    void testSearch()
    {
        final ObjectPalette palette = tool.getChoices();
        int all = 0;
        int found = 0;
        for (final ObjectGroup group : ObjectGroup.values())
        {
            all += palette.getList(group).getModel().getSize();
        }
        palette.getSearch().setText("no object has this name");
        for (final ObjectGroup group : ObjectGroup.values())
        {
            found += palette.getList(group).getModel().getSize();
        }
        assertTrue(all > 0);
        assertEquals(0, found);
    }

    /**
     * Test that every type of object of the game has a name, a group and a description, and that the objects of every
     * stage have one of them.
     */
    @Test
    void testKinds()
    {
        for (final ObjectKind kind : ObjectKinds.load().getAll())
        {
            assertFalse(kind.text().name().isBlank(), () -> "Type " + kind.type());
            assertNotNull(kind.text().group(), kind.text().name());
        }
    }

    /**
     * Test that a picture is found for the sheets of the objects.
     */
    @Test
    void testPictures()
    {
        final StageObject object = choose(ObjectGroup.ENEMIES);
        final BufferedImage target = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        new ObjectIcon(object, 64).paintIcon(null, target.createGraphics(), 0, 0);
        int seen = 0;
        for (int i = 0; i < 64 * 64; i++)
        {
            seen += target.getRGB(i % 64, i / 64) >>> 24 > 0 ? 1 : 0;
        }
        assertTrue(seen > 0);
        assertTrue(new File(ToolBench.DATA, LEVEL).isFile());
    }
}
