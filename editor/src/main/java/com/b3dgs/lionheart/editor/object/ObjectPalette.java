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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.b3dgs.lionengine.editor.swing.EditorIcon;

/**
 * The palette of the objects of a stage: their pictures with their names, by group, filtered by a search. What other
 * objects make is hidden unless it is asked for or already placed.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
final class ObjectPalette
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** What separates the words searched. */
    private static final Pattern SPACES = Pattern.compile(" +");
    /** The side of a picture. */
    private static final int PICTURE = 44;
    /** The width of a cell. */
    private static final int WIDTH = 92;
    /** The height of a cell. */
    private static final int HEIGHT = 86;
    /** Space around the parts. */
    private static final int GAP = 6;
    /** What the search asks. */
    private static final String ASKED = "Search an object";
    /** Step of the scroll bar. */
    private static final int SCROLL = 24;
    /** Size of a name, relative to the text. */
    private static final float SMALL = 0.85F;

    /** What takes the object chosen. */
    private final Consumer<StageObject> chosen;
    /** The palette. */
    private final JPanel component = new JPanel(new BorderLayout(0, GAP));
    /** The search. */
    private final JTextField search = new JTextField();
    /** Shows what other objects make. */
    private final JCheckBox parts = new JCheckBox("Show the parts other objects make");
    /** The groups, one under the other. */
    private final JPanel groups = new JPanel();
    /** What to do now. */
    private final JLabel hint = new JLabel(" ");
    /** The list of each group. */
    private final Map<ObjectGroup, JList<StageObject>> lists = new EnumMap<>(ObjectGroup.class);
    /** The title of each group. */
    private final Map<ObjectGroup, JLabel> titles = new EnumMap<>(ObjectGroup.class);
    /** The objects of the stage. */
    private List<StageObject> objects = List.of();
    /** The number of records of each object, by index. */
    private Map<Integer, Integer> uses = Map.of();
    /** {@code true} if a stage plays the level. */
    private boolean staged = true;
    /** The object chosen, {@code null} for none. */
    private StageObject choice;
    /** {@code true} while the lists are changed, not by the user. */
    private boolean changing;

    /**
     * Create the palette.
     * 
     * @param chosen What takes the object chosen, {@code null} for none.
     */
    ObjectPalette(Consumer<StageObject> chosen)
    {
        super();
        this.chosen = chosen;
        search.putClientProperty("JTextField.placeholderText", ASKED);
        search.putClientProperty("JTextField.leadingIcon", EditorIcon.SEARCH);
        search.putClientProperty("JTextField.showClearButton", Boolean.TRUE);
        search.getAccessibleContext().setAccessibleName(ASKED);
        search.getDocument().addDocumentListener(new Searching());
        parts.setToolTipText("The shots, the explosions and the links: their makers place them by themselves");
        parts.addActionListener(event -> filter());
        groups.setLayout(new BoxLayout(groups, BoxLayout.PAGE_AXIS));
        for (final ObjectGroup group : ObjectGroup.values())
        {
            addGroup(group);
        }
        final JPanel aligned = new JPanel(new BorderLayout());
        aligned.add(groups, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(aligned, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                                                   ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(SCROLL);
        scroll.getViewport().addChangeListener(event -> fit(scroll.getViewport().getWidth()));
        final JPanel bottom = new JPanel(new BorderLayout(0, GAP));
        bottom.add(parts, BorderLayout.NORTH);
        bottom.add(hint, BorderLayout.SOUTH);
        component.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        component.add(search, BorderLayout.NORTH);
        component.add(scroll, BorderLayout.CENTER);
        component.add(bottom, BorderLayout.SOUTH);
        tell();
    }

    /**
     * Add the title and the list of a group.
     * 
     * @param group The group.
     */
    private void addGroup(ObjectGroup group)
    {
        final JLabel title = new JLabel(group.getLabel());
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        title.setBorder(BorderFactory.createEmptyBorder(GAP, 0, 2, 0));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        final JList<StageObject> list = new JList<>(new DefaultListModel<>());
        title.setLabelFor(list);
        list.setName("objects-" + group.name());
        list.getAccessibleContext().setAccessibleName(group.getLabel());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        list.setVisibleRowCount(0);
        list.setFixedCellWidth(WIDTH);
        list.setFixedCellHeight(HEIGHT);
        list.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.setCellRenderer(new ObjectCells(PICTURE, SMALL, this::getUses));
        list.addListSelectionListener(event ->
        {
            if (!changing && !event.getValueIsAdjusting())
            {
                take(list.getSelectedValue(), list);
            }
        });
        lists.put(group, list);
        titles.put(group, title);
        groups.add(title);
        groups.add(list);
    }

    /**
     * Get the number of records of an object.
     * 
     * @param object The object.
     * @return The number of records.
     */
    private Integer getUses(StageObject object)
    {
        return uses.getOrDefault(Integer.valueOf(object.enemy()), Integer.valueOf(0));
    }

    /**
     * Tell whether an object is offered.
     * 
     * @param object The object.
     * @param words The words of the search.
     * @return {@code true} if the search finds it, and it is no part hidden.
     */
    private boolean isOffered(StageObject object, String... words)
    {
        final boolean wanted = object.kind().text().group() != ObjectGroup.PARTS
                               || parts.isSelected()
                               || words.length > 0
                               || getUses(object).intValue() > 0;
        return wanted && object.matches(words);
    }

    /**
     * Give each list the height its cells need in a width.
     * 
     * @param width The width.
     */
    private void fit(int width)
    {
        final int columns = Math.max(1, width / WIDTH);
        lists.forEach((group, list) ->
        {
            final int rows = (list.getModel().getSize() + columns - 1) / columns;
            final Dimension size = new Dimension(Math.max(WIDTH, width), rows * HEIGHT);
            if (!size.equals(list.getPreferredSize()))
            {
                list.setPreferredSize(size);
                list.setMaximumSize(new Dimension(Integer.MAX_VALUE, size.height));
                list.revalidate();
            }
        });
    }

    /**
     * Take the object chosen in a list: the others lose their selection.
     * 
     * @param object The object, {@code null} for none.
     * @param from The list.
     */
    private void take(StageObject object, JList<StageObject> from)
    {
        changing = true;
        lists.values().stream().filter(list -> list != from).forEach(JList::clearSelection);
        changing = false;
        choice = object;
        tell();
        chosen.accept(object);
    }

    /**
     * Choose an object.
     * 
     * @param object The object, {@code null} for none.
     */
    void choose(StageObject object)
    {
        changing = true;
        lists.values().forEach(JList::clearSelection);
        if (object != null)
        {
            lists.get(object.kind().text().group()).setSelectedValue(object, true);
        }
        changing = false;
        choice = object;
        tell();
        chosen.accept(object);
    }

    /**
     * Show the objects of a stage.
     * 
     * @param playing {@code true} if a stage plays the level.
     * @param shown The objects.
     * @param counts The number of records of each object, by index.
     */
    void show(boolean playing, StageObjects shown, Map<Integer, Integer> counts)
    {
        staged = playing;
        uses = Map.copyOf(counts);
        if (!objects.equals(shown.getAll()))
        {
            objects = shown.getAll();
            filter();
        }
        groups.repaint();
        tell();
    }

    /**
     * Show the objects the search finds.
     */
    private void filter()
    {
        final String text = search.getText().trim().toLowerCase(Locale.ROOT);
        final String[] words = text.isEmpty() ? new String[0] : SPACES.split(text);
        changing = true;
        for (final Map.Entry<ObjectGroup, JList<StageObject>> entry : lists.entrySet())
        {
            final List<StageObject> found = new ArrayList<>();
            for (final StageObject object : objects)
            {
                if (object.kind().text().group() == entry.getKey() && isOffered(object, words))
                {
                    found.add(object);
                }
            }
            final DefaultListModel<StageObject> model = new DefaultListModel<>();
            model.addAll(found);
            entry.getValue().setModel(model);
            entry.getValue().setVisible(!found.isEmpty());
            titles.get(entry.getKey()).setVisible(!found.isEmpty());
        }
        if (choice != null)
        {
            lists.get(choice.kind().text().group()).setSelectedValue(choice, false);
        }
        changing = false;
        fit(groups.getWidth());
    }

    /**
     * Tell what to do now.
     */
    private void tell()
    {
        final String text;
        if (!staged)
        {
            text = "No stage file plays this level: it has no object.";
        }
        else if (objects.isEmpty())
        {
            text = "The stage has no object yet: fill \"actors\" of its stage.json.";
        }
        else if (choice == null)
        {
            text = "Choose an object, then click in the level. Click an object of the level to change it.";
        }
        else
        {
            text = "Click to place: " + choice.name() + ". Escape to stop.";
        }
        hint.setText("<html>" + text + "</html>");
    }

    /**
     * Get the component of the palette.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        return component;
    }

    /**
     * Get the objects shown of a group.
     * 
     * @param group The group.
     * @return The list.
     */
    JList<StageObject> getList(ObjectGroup group)
    {
        return lists.get(group);
    }

    /**
     * Get the search.
     * 
     * @return The field.
     */
    JTextField getSearch()
    {
        return search;
    }

    /**
     * Filters the objects at each change of the search.
     */
    private final class Searching implements DocumentListener
    {
        /**
         * Create the listener.
         */
        Searching()
        {
            super();
        }

        @Override
        public void insertUpdate(DocumentEvent event)
        {
            filter();
        }

        @Override
        public void removeUpdate(DocumentEvent event)
        {
            filter();
        }

        @Override
        public void changedUpdate(DocumentEvent event)
        {
            filter();
        }
    }
}
