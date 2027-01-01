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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.FormNumber;
import com.b3dgs.lionengine.editor.swing.color.ColorButton;
import com.b3dgs.lionengine.editor.swing.color.ColorDigits;
import com.b3dgs.lionengine.editor.swing.color.ColorKey;
import com.b3dgs.lionengine.editor.swing.color.ColorPicker;
import com.b3dgs.lionengine.editor.swing.color.ColorSquare;
import com.b3dgs.lionengine.editor.swing.color.GradientEditor;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The page of the colours: the palette of the tiles and of the objects. A colour is the same everywhere or changes with
 * the height in the map, as a copper list; each group can have a tint over its colours.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class ColorsPage implements ThemePage, GradientEditor.Listener
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Path of the lists. */
    private static final String GRADATION = "gradation";
    /** The part of a new tint. */
    private static final double HALF = 0.5;
    /** Name of the list of the tiles. */
    private static final String TILES = "foreground";
    /** Name of the list of the second playfield. */
    private static final String BEHIND = "background";
    /** Path of the tints of the groups. */
    private static final String GROUPS = "tints/groups/";
    /** Member of the strength of a tint. */
    private static final String AMOUNT = "/amount";
    /** The first register of the second playfield. */
    private static final int SECOND = 8;
    /** The registers in a row. */
    private static final int COLUMNS = 8;
    /** The side of the square of a register. */
    private static final int SIDE = 26;
    /** The lines of a new list, and the least shown. */
    private static final int LINES = 512;
    /** The percents of a whole. */
    private static final double PERCENT = 100.0;

    /** The theme. */
    private final ThemeDraft draft;
    /** Changes it. */
    private final Change change;
    /** The registers. */
    private final List<JToggleButton> registers = new ArrayList<>();
    /** The form of the register selected. */
    private final Form form = new Form();
    /** The colours of a register that changes with the height. */
    private final GradientEditor editor = new GradientEditor(this);
    /** The colour of a register that does not. */
    private final ColorPicker picker;
    /** The page. */
    private final JPanel component = new JPanel(new BorderLayout());
    /** The holder of the editor of the register. */
    private final JPanel holder = new JPanel(new BorderLayout());
    /** What shows a tint again. */
    private final List<Runnable> refreshes = new ArrayList<>();
    /** The register selected. */
    private int selected = 1;
    /** The keys last written. */
    private List<ColorKey> writtenKeys = List.of();
    /** The list they gave: while the theme has it, its keys are those and not those found again from it. */
    private List<?> written = List.of();

    /**
     * Create the page.
     * 
     * @param draft The theme.
     * @param change Changes it.
     */
    ColorsPage(ThemeDraft draft, Change change)
    {
        super();
        this.draft = draft;
        this.change = change;
        picker = new ColorPicker(this::paint);
        final JPanel grid = new JPanel(new GridLayout(0, COLUMNS, 2, 2));
        final ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < ThemeColor.COLORS; i++)
        {
            final int register = i;
            final JToggleButton button = new JToggleButton();
            button.setPreferredSize(new Dimension(SIDE, SIDE));
            button.setMargin(new Insets(2, 2, 2, 2));
            button.setName("color" + i);
            button.addActionListener(event -> select(register));
            group.add(button);
            registers.add(button);
            grid.add(button);
        }
        registers.get(selected).setSelected(true);
        form.addNote("The corner marks a colour that changes with the height in the map.");
        form.addWide(grid, 0);
        form.addCheck("Changes with the height",
                      "The colour goes from one to another from the top to the bottom of the map. Not for the colour 0,"
                                                 + " behind everything: see the sky",
                      this::isListed,
                      this::list);
        form.addWide(holder, 0);
        form.addSection("Tint over a group");
        addTint("Background", BEHIND);
        addTint("Tiles", TILES);
        addTint("Enemies", "enemies");
        component.add(form.getRows(), BorderLayout.NORTH);
        show();
    }

    /**
     * Get the component of the page.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return component;
    }

    /**
     * Add the tint of a group.
     * 
     * @param name The name shown.
     * @param group The name in the file.
     */
    private void addTint(String name, String group)
    {
        final String path = GROUPS + group;
        final ColorButton button = new ColorButton(name + " tint",
                                                   () -> draft.getColor(path + "/color"),
                                                   true,
                                                   (color, held) -> tint(path, color, held));
        form.addRow(name, "Colour of the tint", button.getComponent(), "");
        form.addNumber(name + ", strength",
                       FormNumber.whole(0, (int) PERCENT, "%", "0 for no tint"),
                       () -> draft.get(path) == null ? 0.0 : draft.getNumber(path + AMOUNT, 1.0) * PERCENT,
                       value -> strengthen(path, value / PERCENT));
        refreshes.add(button::refresh);
    }

    /**
     * Change the colour of a tint.
     * 
     * @param path Its path.
     * @param color The colour.
     * @param held {@code true} while the mouse drags.
     */
    private void tint(String path, int color, boolean held)
    {
        final Map<String, Object> tint = draft.getObject(path);
        tint.put(CopperSteps.COLOR, ColorDigits.format(color));
        tint.putIfAbsent(ThemePath.AMOUNT, Double.valueOf(HALF));
        change.set(path, tint, held);
    }

    /**
     * Change the strength of a tint.
     * 
     * @param path Its path.
     * @param amount The strength, from 0 to 1.
     */
    private void strengthen(String path, double amount)
    {
        final Map<String, Object> tint = draft.getObject(path);
        tint.putIfAbsent(CopperSteps.COLOR, ThemeColor.name(0));
        tint.put(ThemePath.AMOUNT, ThemeDraft.copyNumber(amount));
        change.set(path, amount > 0.0 ? tint : null);
    }

    /**
     * Change the colour of the register selected.
     * 
     * @param color The colour.
     * @param held {@code true} while the mouse drags.
     */
    private void paint(int color, boolean held)
    {
        change.set(PaletteEdit.TINTS, PaletteEdit.set(draft, selected, ThemeColor.name(color)), held);
    }

    /**
     * Select a register.
     * 
     * @param register The register.
     */
    private void select(int register)
    {
        selected = register;
        show();
    }

    /**
     * Get the list a register changes in.
     * 
     * @param register The register.
     * @return The name of the list: the one that has it, else the one of its playfield.
     */
    private String getList(int register)
    {
        final boolean behind = register > SECOND && draft.get("layers") != null;
        final String usual = behind ? BEHIND : TILES;
        final String other = behind ? TILES : BEHIND;
        return draft.getSize(getPath(other, register)) > 0 ? other : usual;
    }

    /**
     * Get the path of the changes of a register.
     * 
     * @param list The name of the list.
     * @param register The register.
     * @return The path.
     */
    private static String getPath(String list, int register)
    {
        return GRADATION + '/' + list + '/' + register;
    }

    /**
     * Get the changes of the register selected.
     * 
     * @return The changes, empty for a colour that is the same everywhere.
     */
    private List<Object> getChanges()
    {
        return draft.getList(getPath(getList(selected), selected));
    }

    /**
     * Get the keys of the register selected.
     * 
     * @return The keys, none for a colour that is the same everywhere.
     */
    private List<ColorKey> getKeys()
    {
        final List<Object> changes = getChanges();
        return !changes.isEmpty() && changes.equals(written) ? writtenKeys : CopperSteps.readRegister(changes);
    }

    /**
     * Tell whether the register selected changes with the height.
     * 
     * @return {@code true} if it does.
     */
    private boolean isListed()
    {
        return !getChanges().isEmpty();
    }

    /**
     * Make the register selected change with the height, or not.
     * 
     * @param listed {@code true} to change.
     */
    private void list(boolean listed)
    {
        if (selected == 0)
        {
            show();
        }
        else if (listed)
        {
            final int color = draft.getColor(PALETTE + '/' + selected);
            change(List.of(new ColorKey(0, color), new ColorKey(LINES, color)), false);
        }
        else
        {
            final List<ColorKey> keys = getKeys();
            final String list = getList(selected);
            final boolean alone = draft.getObject(GRADATION + '/' + list).size() == 1;
            draft.hold(true);
            paint(keys.get(0).color(), true);
            change.set(alone ? GRADATION + '/' + list : getPath(list, selected), null);
        }
    }

    @Override
    public void change(List<ColorKey> keys, boolean held)
    {
        final String list = getList(selected);
        final Map<String, Object> all = draft.getObject(GRADATION + '/' + list);
        all.putIfAbsent(Integer.toString(selected), List.of());
        final int turns = all.size();
        final List<?> before = (List<?>) all.get(Integer.toString(selected));
        int turn = selected;
        if (!before.isEmpty())
        {
            turn = ((Number) ((Map<?, ?>) before.get(0)).get(CopperSteps.LINE)).intValue();
        }
        writtenKeys = List.copyOf(keys);
        written = CopperSteps.writeRegister(keys, turn % turns, turns);
        all.put(Integer.toString(selected), written);
        change.set(GRADATION + '/' + list, all, held);
    }

    @Override
    public void refresh()
    {
        show();
    }

    @Override
    public void show()
    {
        for (int i = 0; i < registers.size(); i++)
        {
            final List<Object> changes = draft.getList(getPath(getList(i), i));
            final boolean listed = !changes.isEmpty();
            final int color = listed ? CopperSteps.readRegister(changes).get(0).color()
                                     : draft.getColor(PALETTE + '/' + i);
            final JToggleButton button = registers.get(i);
            button.setIcon(new ColorSquare(SIDE - 2 * COLUMNS, color, listed));
            button.setToolTipText("Colour " + i + (listed ? ", changes with the height" : ""));
            button.getAccessibleContext().setAccessibleName(button.getToolTipText());
        }
        final List<ColorKey> keys = getKeys();
        final JComponent shown = keys.isEmpty() ? picker.getComponent() : editor.getComponent();
        if (holder.getComponentCount() == 0 || holder.getComponent(0) != shown)
        {
            holder.removeAll();
            holder.add(shown);
            holder.revalidate();
            holder.repaint();
        }
        if (keys.isEmpty())
        {
            picker.show(draft.getColor(PALETTE + '/' + selected), true, ThemePage.getColors(draft));
        }
        else
        {
            editor.show(keys, Math.max(LINES, keys.get(keys.size() - 1).line() + 1), true, ThemePage.getColors(draft));
        }
        form.refresh();
        refreshes.forEach(Runnable::run);
    }
}
