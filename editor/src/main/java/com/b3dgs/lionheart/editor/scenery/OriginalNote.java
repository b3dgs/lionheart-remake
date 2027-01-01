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
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import com.b3dgs.lionengine.editor.swing.EditorIcon;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.theme.ThemeFile;

/**
 * The note over a theme converted from the original game: the file is written again by the converter, so that changes
 * belong in an override beside it, which the game reads instead (docs/decisions/0008-converted-files.md).
 */
final class OriginalNote
{
    /** Space between the parts. */
    private static final int GAP = 6;
    /** The worlds of the original. */
    private static final String WORLDS = "worlds/world-";

    /**
     * No instance.
     */
    private OriginalNote()
    {
        super();
    }

    /**
     * Tell whether a file is converted from the original.
     * 
     * @param key Its key.
     * @return {@code true} if it is.
     */
    static boolean isOriginal(ResourceKey key)
    {
        return key.path().startsWith(WORLDS) && DataFiles.getReplaced(key) == null;
    }

    /**
     * Create the note of a theme.
     * 
     * @param draft The theme.
     * @param pictures Its pictures.
     * @return The note, empty for a theme of the remake.
     */
    static JComponent create(ThemeDraft draft, ThemePictures pictures)
    {
        final JPanel note = new JPanel(new BorderLayout(GAP, GAP));
        if (isOriginal(pictures.getKey()))
        {
            final File override = new File(pictures.getFile().getParentFile(),
                                           new File(DataFiles.getOverride(pictures.getKey()).path()).getName());
            final JLabel text = new JLabel("<html>This file comes from the original game and may be converted again:"
                                           + " keep your changes in a file of your own, that the game reads"
                                           + " instead.</html>",
                                           EditorIcon.WARNING,
                                           SwingConstants.LEADING);
            final JButton button = new JButton("Keep as my version", EditorIcon.SAVE);
            button.setToolTipText("Write " + override.getName() + " with the theme shown");
            button.addActionListener(event ->
            {
                text.setText(write(draft, override));
                button.setEnabled(!override.exists());
            });
            button.setEnabled(!override.exists());
            note.add(text, BorderLayout.CENTER);
            note.add(button, BorderLayout.SOUTH);
        }
        return note;
    }

    /**
     * Write the override.
     * 
     * @param draft The theme.
     * @param file The file.
     * @return What was done.
     */
    private static String write(ThemeDraft draft, File file)
    {
        String done;
        try
        {
            Files.write(file.toPath(), draft.toBytes(ThemeFile.FORMAT, ThemeFile.VERSION));
            done = "<html>Written. Open " + file.getName() + " to go on, and close this file without saving it.</html>";
        }
        catch (final IOException exception)
        {
            done = exception.getMessage();
            System.getLogger(OriginalNote.class.getName())
                  .log(System.Logger.Level.WARNING, "Override not written", exception);
        }
        return done;
    }
}
