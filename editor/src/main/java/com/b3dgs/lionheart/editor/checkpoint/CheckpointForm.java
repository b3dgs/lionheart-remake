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
package com.b3dgs.lionheart.editor.checkpoint;

import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.ToDoubleFunction;

import javax.swing.JComponent;

import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionheart.editor.form.Form;
import com.b3dgs.lionheart.editor.form.FormNumber;

/**
 * The properties of the selected checkpoint, or of the start: where the hero comes back, and the area that keeps it.
 */
final class CheckpointForm
{
    /** The most tiles of a place. */
    private static final double FAR = 10_000.0;
    /** A pixel, tiles. */
    private static final double PIXEL = 1.0 / 16;
    /** The unit. */
    private static final String TILES = "tiles";

    /** The tool. */
    private final CheckpointTool tool;
    /** The form. */
    private final Form form = new Form();
    /** What is shown: the name of the checkpoint, empty for the start, {@code null} for none. */
    private String shown = "";

    /**
     * Create the form.
     * 
     * @param tool The tool.
     */
    CheckpointForm(CheckpointTool tool)
    {
        super();
        this.tool = tool;
    }

    /**
     * Get the component of the form.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return form.getComponent();
    }

    /**
     * Show the selected place.
     */
    void show()
    {
        final LevelCheckpoint checkpoint = tool.getSelected();
        final String name;
        if (checkpoint != null)
        {
            name = checkpoint.name();
        }
        else
        {
            name = tool.isStartSelected() ? "" : null;
        }
        if (name != null && name.equals(shown))
        {
            form.refresh();
        }
        else
        {
            shown = name;
            form.clear();
            create(checkpoint);
        }
    }

    /**
     * Make the rows.
     * 
     * @param checkpoint The checkpoint, {@code null} for none.
     */
    private void create(LevelCheckpoint checkpoint)
    {
        if (checkpoint != null)
        {
            form.addTitle(EditorIcon.CHECKPOINT,
                          checkpoint.name(),
                          "Once the hero met its area, he comes back at its restart, unless he met a later one.");
            form.addSection("Restart of the hero");
            addNumber("Column", "The middle of the hero", checkpoint::restartX, x -> CheckpointTool
                .moveRestart(tool.getSelected(), x, tool.getSelected().restartY()));
            addNumber("Height", "The feet of the hero", checkpoint::restartY, y -> CheckpointTool
                .moveRestart(tool.getSelected(), tool.getSelected().restartX(), y));
            addLand();
            addArea();
            form.addButton(EditorIcon.REMOVE, "Remove the checkpoint", "Delete key over the level", tool::remove);
        }
        else if (shown != null)
        {
            form.addTitle(EditorIcon.ENTRY, "Start", "Where the hero starts the level. Drag it to move it.");
            addLand();
        }
        else
        {
            form.addNote("Click a checkpoint of the level or of the list to change it. Drag it to move it, its "
                         + "point to move the restart alone.");
        }
    }

    /**
     * Add the button that puts the place on the ground.
     */
    private void addLand()
    {
        form.addButton(EditorIcon.DOWN, "Put it on the ground", "The ground at the place or under it", tool::land);
    }

    /**
     * Add the area.
     */
    private void addArea()
    {
        form.addSection("Area to meet");
        final String tip = "A high area is met by a jump too";
        addArea("Left", tip, LevelArea::x, (area, x) -> new LevelArea(x, area.y(), area.width(), area.height()));
        addArea("Bottom", tip, LevelArea::y, (area, y) -> new LevelArea(area.x(), y, area.width(), area.height()));
        addArea("Width", tip, LevelArea::width, (area, w) -> new LevelArea(area.x(), area.y(), w, area.height()));
        addArea("Height of the area",
                tip,
                LevelArea::height,
                (area, h) -> new LevelArea(area.x(), area.y(), area.width(), h));
    }

    /**
     * Add a number of the area.
     * 
     * @param label The label.
     * @param tip The tool tip.
     * @param value Gives the value of an area.
     * @param change Gives the area with another value.
     */
    private void addArea(String label,
                         String tip,
                         ToDoubleFunction<LevelArea> value,
                         AreaChange change)
    {
        addNumber(label,
                  tip,
                  () -> value.applyAsDouble(tool.getSelected().area()),
                  number -> CheckpointTool.withArea(tool.getSelected(),
                                                    change.change(tool.getSelected().area(), number)));
    }

    /**
     * Add a number of the checkpoint.
     * 
     * @param label The label.
     * @param tip The tool tip.
     * @param value Gives the value.
     * @param change Gives the checkpoint with another value.
     */
    private void addNumber(String label, String tip, DoubleSupplier value, DoubleFunction<LevelCheckpoint> change)
    {
        form.addNumber(label,
                       new FormNumber(0.0, FAR, PIXEL, TILES, tip),
                       value,
                       number -> tool.change(change.apply(number)));
    }

    /**
     * Gives an area with another value.
     */
    @FunctionalInterface
    private interface AreaChange
    {
        /**
         * Change an area.
         * 
         * @param area The area.
         * @param value The value.
         * @return The area.
         */
        LevelArea change(LevelArea area, double value);
    }
}
