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

import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.editor.ProjectPaths;
import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.inspector.InspectorRow;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * The source of a theme in the window of the editor, under the choices of its file (the hour, the warmth, the contrast
 * and the limits, shown by the engine): the base theme and the button that makes the theme from the choices shown,
 * saved or not. Before it writes over a file changed by hand, it asks. Swing event thread only.
 */
final class ThemePanel extends JPanel
{
    /** Text of the button. */
    private static final String MAKE = "Make the theme";
    /** Nothing done yet, the line kept. */
    private static final String EMPTY = " ";
    /** Space between the components, pixels. */
    private static final int GAP = 6;
    /** Trace of what the line shows of a failure, with its cause. */
    private static final Logger LOG = Logger.getLogger(ThemePanel.class.getName());

    /** The document. */
    private final transient InspectorModel model;
    /** Asks if the files changed by hand are written over. */
    private final transient Predicate<List<String>> confirm;
    /** The choices of the theme on the disk, by document. */
    private final transient Map<File, ThemeChoices> made;
    /** The base theme. */
    private final JTextField base = new JTextField();
    /** What was done. */
    private final JLabel status = new JLabel(EMPTY);

    /**
     * Create the panel.
     * 
     * @param model The document.
     * @param row The source of the document.
     * @param made The choices of the theme on the disk, by document: those of the last theme made, at first those of
     *            the document. The window creates a panel at each change, and may save the choices before the theme.
     * @param confirm Asks if the files changed by hand are written over, {@code true} to lose the changes,
     *            {@code null} for a dialog.
     */
    ThemePanel(InspectorModel model, InspectorRow row, Map<File, ThemeChoices> made, Predicate<List<String>> confirm)
    {
        super(new BorderLayout(GAP, GAP));

        this.model = model;
        this.made = made;
        made.computeIfAbsent(model.getFile(), file -> getChoices());
        this.confirm = confirm == null ? this::ask : confirm;
        base.setText(row.getValue().asObject().get(ThemeChoices.THEME).asString());
        base.setToolTipText(ThemeChoices.getSourceSchema().get(0).getDescription());
        base.addActionListener(event -> changeBase(base.getText()));
        final JButton make = new JButton(MAKE);
        make.addActionListener(event -> make());
        add(base, BorderLayout.CENTER);
        add(make, BorderLayout.LINE_END);
        add(status, BorderLayout.PAGE_END);
    }

    /**
     * Find a row by the name of its member.
     * 
     * @param rows The rows.
     * @param name The name.
     * @return The row.
     * @throws IllegalArgumentException If there is none.
     */
    private static InspectorRow find(List<InspectorRow> rows, String name)
    {
        return rows.stream()
                   .filter(row -> name.equals(row.getName()))
                   .findFirst()
                   .orElseThrow(() -> new IllegalArgumentException("No member " + name));
    }

    /**
     * Get what was done.
     * 
     * @return The text shown.
     */
    String getStatus()
    {
        return status.getText();
    }

    /**
     * Post the base theme.
     * 
     * @param theme The theme file.
     */
    void changeBase(String theme)
    {
        try
        {
            model.change(find(model.getRows(), ThemeChoices.SOURCE), ThemeChoices.createSource(theme));
            base.setText(theme);
            status.setText(EMPTY);
        }
        catch (final DefinitionException | IllegalArgumentException exception)
        {
            status.setText(exception.getMessage());
            LOG.log(Level.FINE, "Base not changed", exception);
        }
    }

    /**
     * Get the choices shown, saved or not.
     * 
     * @return The choices.
     */
    private ThemeChoices getChoices()
    {
        final List<InspectorRow> rows = model.getRows();
        final JsonValue limits = find(rows, ThemeChoices.LIMITS_NAME).getValue();
        final JsonValue ambience = find(rows, ThemeChoices.AMBIENCE_NAME).getValue();
        return new ThemeChoices(Hour.of(find(rows, ThemeChoices.HOUR_NAME).getValue().asString()),
                                find(rows, ThemeChoices.WARMTH_NAME).getValue().asDouble(),
                                find(rows, ThemeChoices.CONTRAST_NAME).getValue().asDouble(),
                                limits == null || limits.asBoolean(),
                                new ResourceKey(find(rows, ThemeChoices.SOURCE).getValue()
                                                                               .asObject()
                                                                               .get(ThemeChoices.THEME)
                                                                               .asString()),
                                ambience == null ? ThemeChoices.NO_AMBIENCE : ambience.asString());
    }

    /**
     * Get the key of the document.
     * 
     * @return The one of the keys of the data folder that ends the path of its file.
     * @throws IOException If the data folder cannot be read.
     */
    private ResourceKey getKey() throws IOException
    {
        final String path = '/' + model.getFile().getPath().replace(File.separatorChar, '/');
        return model.getResourceKeys()
                    .stream()
                    .filter(key -> path.endsWith('/' + key))
                    .max(Comparator.comparingInt(String::length))
                    .map(ResourceKey::new)
                    .orElseThrow(() -> new IllegalArgumentException("Not in a data folder: " + path));
    }

    /**
     * Make the theme from the choices shown.
     */
    void make()
    {
        try
        {
            final ThemeChoices choices = getChoices();
            final ResourceKey key = getKey();
            final ResourceKey theme = ThemeFiles.themeOf(key);
            final ThemeFiles files = new ThemeFiles(ProjectPaths.getResourceFolder(model.getFile(), key));
            final ThemeChoices last = made.get(model.getFile());
            final List<String> changed = files.make(theme, choices, last, false);
            boolean done = changed.isEmpty();
            if (!done && confirm.test(changed))
            {
                files.make(theme, choices, last, true);
                done = true;
            }
            if (done)
            {
                made.put(model.getFile(), choices);
                status.setText("Made " + theme.path() + ". Save this file to keep its choices.");
            }
            else
            {
                status.setText("Not made: the files changed by hand are kept.");
            }
        }
        catch (final IOException | DefinitionException | ResourceException | IllegalArgumentException exception)
        {
            status.setText(exception.getMessage());
            LOG.log(Level.FINE, "Theme not made", exception);
        }
    }

    /**
     * Ask if the files changed by hand are written over.
     * 
     * @param changed The files.
     * @return {@code true} to lose the changes.
     */
    private boolean ask(List<String> changed)
    {
        final String text = "These files are not the ones the choices gave: changed by hand?\n"
                            + String.join("\n", changed) + "\nWrite over them?";
        return JOptionPane.showConfirmDialog(this,
                                             text,
                                             MAKE,
                                             JOptionPane.OK_CANCEL_OPTION,
                                             JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
