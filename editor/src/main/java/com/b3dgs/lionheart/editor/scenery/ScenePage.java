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
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.color.ColorSquare;
import com.b3dgs.lionheart.editor.scenery.SceneItem.Kind;

/**
 * The page of what stands behind the tiles: the list of its items, the nearest first, with what adds, orders and
 * removes them, and the form of the one selected.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class ScenePage implements ThemePage
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Space between the parts. */
    private static final int GAP = 6;
    /** Width of a sample. */
    private static final int SAMPLE_WIDTH = 96;
    /** Height of a sample. */
    private static final int SAMPLE_HEIGHT = 28;
    /** The items shown without scrolling. */
    private static final int ROWS = 7;
    /** End of the path of a plain colour. */
    private static final String COLOR = '/' + CopperSteps.COLOR;
    /** Path of the horizon. */
    private static final String HORIZON = Kind.HORIZON.getPath();

    /** The theme. */
    private final ThemeDraft draft;
    /** Changes it. */
    private final Change change;
    /** The pictures. */
    private final ThemePictures pictures;
    /** The items. */
    private final JList<SceneItem> list = new JList<>();
    /** The form of the item selected. */
    private final Form form = new Form();
    /** The fields of the form. */
    private final SceneFields fields;
    /** Moves nearer. */
    private final JButton nearer = createButton(EditorIcon.UP, "Nearer", "Draw the layer over the one before it");
    /** Moves farther. */
    private final JButton farther = createButton(EditorIcon.DOWN, "Farther", "Draw the layer behind the next one");
    /** Removes. */
    private final JButton removing = createButton(EditorIcon.REMOVE, "Remove", "Remove the item, its picture is kept");
    /** The page. */
    private final JPanel component = new JPanel(new BorderLayout(GAP, GAP));
    /** The item of the form, {@code null} for none. */
    private SceneItem shown;
    /** {@code true} while the list is changed, not by the user. */
    private boolean changing;

    /**
     * Create the page.
     * 
     * @param draft The theme.
     * @param pictures The pictures.
     * @param change Changes the theme.
     */
    ScenePage(ThemeDraft draft, ThemePictures pictures, Change change)
    {
        super();
        this.draft = draft;
        this.pictures = pictures;
        this.change = change;
        fields = new SceneFields(draft, pictures, change, form);
        list.setName("sceneItems");
        list.getAccessibleContext().setAccessibleName("What stands behind the tiles, the nearest first");
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(ROWS);
        list.setCellRenderer(new Cells());
        list.addListSelectionListener(event ->
        {
            if (!changing && !event.getValueIsAdjusting())
            {
                showItem();
            }
        });
        final JButton adding = createButton(EditorIcon.ADD, "Add", "Add a layer, a ground, a moon or a water");
        adding.setName("addItem");
        adding.addActionListener(event -> createMenu().show(adding, 0, adding.getHeight()));
        nearer.addActionListener(event -> move(-1));
        farther.addActionListener(event -> move(1));
        removing.addActionListener(event -> remove());
        final JPanel buttons = new JPanel(new GridLayout(2, 2, GAP, GAP));
        buttons.add(adding);
        buttons.add(removing);
        buttons.add(nearer);
        buttons.add(farther);
        final JPanel top = new JPanel(new BorderLayout(GAP, GAP));
        top.add(new JScrollPane(list), BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        component.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        component.add(top, BorderLayout.NORTH);
        component.add(form.getRows(), BorderLayout.CENTER);
        show();
    }

    /**
     * Create a button.
     * 
     * @param icon The icon.
     * @param text The text.
     * @param tip The tool tip.
     * @return The button.
     */
    private static JButton createButton(Icon icon, String text, String tip)
    {
        final JButton button = new JButton(text, icon);
        button.setToolTipText(tip);
        return button;
    }

    /**
     * Get the component of the page.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        final JPanel page = new JPanel(new BorderLayout());
        page.add(component, BorderLayout.NORTH);
        return page;
    }

    /**
     * Create the menu of what can be added.
     * 
     * @return The menu.
     */
    JPopupMenu createMenu()
    {
        final JPopupMenu menu = new JPopupMenu();
        final JMenu layer = new JMenu("Layer of a picture");
        layer.setIcon(EditorIcon.SCENERY);
        final JMenu ground = new JMenu("Ground in perspective");
        ground.setIcon(EditorIcon.MAP);
        ground.setEnabled(draft.get(Kind.GROUND.getPath()) == null);
        for (final String name : pictures.getNames())
        {
            layer.add(createItem(name, pictures.getSample(name, SAMPLE_WIDTH, SAMPLE_HEIGHT), () -> addLayer(name)));
            ground.add(createItem(name,
                                  pictures.getSample(name, SAMPLE_WIDTH, SAMPLE_HEIGHT),
                                  () -> addPart(Kind.GROUND, SceneParts.createGround(name))));
        }
        menu.add(layer);
        menu.add(createItem("Band of a plain colour",
                            EditorIcon.RECTANGLE,
                            () -> add(SceneParts.createPlain(draft.getSize(SceneItem.LAYERS)))));
        menu.add(ground);
        menu.addSeparator();
        addPart(menu, Kind.LIGHT, "Moon", SceneParts.create(SceneParts.LIGHT));
        addPart(menu, Kind.WATER, "Water", SceneParts.create(SceneParts.WATER));
        addPart(menu, Kind.WATER, "Lava", SceneParts.create(SceneParts.LAVA));
        addPart(menu, Kind.AMBIENCE, "Ambience: leaves, rain, snow, fog...", SceneParts.create(SceneParts.AMBIENCE));
        return menu;
    }

    /**
     * Add to the menu a part a theme has once.
     * 
     * @param menu The menu.
     * @param kind The part.
     * @param text The text.
     * @param part Its values.
     */
    private void addPart(JPopupMenu menu, Kind kind, String text, Object part)
    {
        final JMenuItem item = createItem(text, EditorIcon.EFFECT, () -> addPart(kind, part));
        item.setEnabled(draft.get(kind.getPath()) == null);
        menu.add(item);
    }

    /**
     * Create an item of the menu.
     * 
     * @param text The text.
     * @param icon The icon.
     * @param action What it does.
     * @return The item.
     */
    private static JMenuItem createItem(String text, Icon icon, Runnable action)
    {
        final JMenuItem item = new JMenuItem(text, icon);
        item.addActionListener(event -> action.run());
        return item;
    }

    /**
     * Add a layer of a picture: a copy of the layer that has it already, with its colours, if there is one.
     * 
     * @param name The name of the picture.
     */
    private void addLayer(String name)
    {
        final BufferedImage picture = pictures.get(name);
        final List<SceneItem> same = SceneItem.read(draft)
                                              .stream()
                                              .filter(item -> item.kind() == Kind.LAYER && item.picture().equals(name))
                                              .toList();
        if (!same.isEmpty())
        {
            final Map<String, Object> copy = draft.getObject(same.get(0).path());
            copy.put(ThemePath.NAME, same.get(0).name() + "-copy");
            copy.put(ThemePath.ORDER, Integer.valueOf(draft.getSize(SceneItem.LAYERS)));
            add(copy);
        }
        else if (picture != null)
        {
            add(SceneParts.createLayer(name,
                                       picture.getWidth(),
                                       picture.getHeight(),
                                       draft.getSize(SceneItem.LAYERS)));
        }
    }

    /**
     * Add a layer, the nearest one.
     * 
     * @param layer The layer.
     */
    private void add(Object layer)
    {
        draft.hold(true);
        addHorizon();
        final int count = draft.getSize(SceneItem.LAYERS);
        change.set(SceneItem.LAYERS + '/' + count, layer);
        select(SceneItem.LAYERS + '/' + count);
    }

    /**
     * Add a part a theme has once.
     * 
     * @param kind The part.
     * @param part Its values.
     */
    private void addPart(Kind kind, Object part)
    {
        draft.hold(true);
        if (kind == Kind.GROUND || kind == Kind.LIGHT)
        {
            addHorizon();
        }
        change.set(kind.getPath(), part);
        select(kind.getPath());
    }

    /**
     * Add the horizon to a theme without layers.
     */
    private void addHorizon()
    {
        if (draft.get(ThemePath.LAYERS) == null)
        {
            change.set(ThemePath.LAYERS,
                       Map.of(SceneParts.HORIZON, SceneParts.create(SceneParts.HORIZON), "list", List.of()),
                       true);
        }
    }

    /**
     * Move the layer selected.
     * 
     * @param by The places, below 0 for nearer.
     */
    private void move(int by)
    {
        final SceneItem item = list.getSelectedValue();
        final List<SceneItem> layers = SceneItem.read(draft)
                                                .stream()
                                                .filter(one -> one.kind() == Kind.LAYER)
                                                .toList();
        final int from = layers.indexOf(item);
        final int to = from + by;
        if (from >= 0 && to >= 0 && to < layers.size())
        {
            final List<SceneItem> moved = new ArrayList<>(layers);
            moved.remove(from);
            moved.add(to, item);
            final List<Object> written = new ArrayList<>();
            for (int i = moved.size() - 1; i >= 0; i--)
            {
                final Map<String, Object> layer = draft.getObject(moved.get(i).path());
                layer.put(ThemePath.ORDER, Integer.valueOf(written.size()));
                written.add(layer);
            }
            change.set(SceneItem.LAYERS, written);
            select(SceneItem.LAYERS + '/' + (moved.size() - 1 - to));
        }
    }

    /**
     * Remove the item selected.
     */
    private void remove()
    {
        final SceneItem item = list.getSelectedValue();
        if (item != null)
        {
            change.set(item.path(), null);
            showItem();
        }
    }

    /**
     * Select an item.
     * 
     * @param path Its path.
     */
    private void select(String path)
    {
        for (int i = 0; i < list.getModel().getSize(); i++)
        {
            if (list.getModel().getElementAt(i).path().equals(path))
            {
                list.setSelectedIndex(i);
                list.ensureIndexIsVisible(i);
            }
        }
        showItem();
    }

    /**
     * Show the form of the item selected.
     */
    private void showItem()
    {
        final SceneItem item = list.getSelectedValue();
        final boolean layer = item != null && item.kind() == Kind.LAYER;
        nearer.setEnabled(layer);
        farther.setEnabled(layer);
        removing.setEnabled(item != null && !HORIZON.equals(item.path()));
        if (item == null ? shown != null : !item.equals(shown))
        {
            shown = item;
            form.clear();
            if (item != null)
            {
                fields.add(item);
            }
        }
        form.refresh();
    }

    @Override
    public void show()
    {
        final List<SceneItem> items = SceneItem.read(draft);
        final int index = Math.max(0, list.getSelectedIndex());
        changing = true;
        final DefaultListModel<SceneItem> model = new DefaultListModel<>();
        model.addAll(items);
        list.setModel(model);
        if (!items.isEmpty())
        {
            list.setSelectedIndex(Math.min(index, items.size() - 1));
        }
        changing = false;
        showItem();
    }

    /**
     * The cells of the list: the sample of a picture and the name.
     */
    @SuppressWarnings("serial")
    private final class Cells extends DefaultListCellRenderer
    {
        /**
         * Create the renderer.
         */
        Cells()
        {
            super();
        }

        @Override
        public Component getListCellRendererComponent(JList<?> owner,
                                                      Object value,
                                                      int index,
                                                      boolean selected,
                                                      boolean focus)
        {
            super.getListCellRendererComponent(owner, value, index, selected, focus);
            final SceneItem item = (SceneItem) value;
            setText(item.name());
            setIcon(getSample(item));
            setIconTextGap(GAP);
            return this;
        }

        /**
         * Get the sample of an item.
         * 
         * @param item The item.
         * @return Its sample.
         */
        private Icon getSample(SceneItem item)
        {
            final Icon icon = switch (item.kind())
            {
                case AMBIENCE -> EditorIcon.EFFECT;
                case WATER -> new ColorSquare(SAMPLE_HEIGHT, draft.getColor(item.path() + COLOR), false);
                case HORIZON -> EditorIcon.SIDES;
                default -> item.picture().isEmpty()
                           ? new ColorSquare(SAMPLE_HEIGHT, draft.getColor(item.path() + COLOR), false)
                           : pictures.getSample(item.picture(), SAMPLE_WIDTH, SAMPLE_HEIGHT);
            };
            return new CenteredIcon(icon, SAMPLE_WIDTH, SAMPLE_HEIGHT);
        }
    }
}
