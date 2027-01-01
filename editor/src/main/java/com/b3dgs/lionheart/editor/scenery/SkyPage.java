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
import java.util.List;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JPanel;

import com.b3dgs.lionengine.editor.swing.Form;
import com.b3dgs.lionengine.editor.swing.color.ColorKey;
import com.b3dgs.lionengine.editor.swing.color.GradientEditor;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeSky;

/**
 * The page of the sky: a few key colours, the lines between them mixed, or a ready one to start from.
 */
final class SkyPage implements ThemePage, GradientEditor.Listener
{
    /** Path of the sky. */
    private static final String SKY = "sky";
    /** Path of the part of the camera that moves it. */
    private static final String DIVISOR = "sky/divisor";
    /** The least lines shown. */
    private static final int LINES = 224;

    /** The theme. */
    private final ThemeDraft draft;
    /** Changes it. */
    private final Change change;
    /** The form. */
    private final Form form = new Form();
    /** The colours. */
    private final GradientEditor editor = new GradientEditor(this);

    /**
     * Create the page.
     * 
     * @param draft The theme.
     * @param change Changes it.
     */
    SkyPage(ThemeDraft draft, Change change)
    {
        super();
        this.draft = draft;
        this.change = change;
        form.addChoice("Start from",
                       "Replace the sky by a ready one, then change its colours",
                       SkyPreset.getNames(),
                       () -> -1,
                       this::take);
        form.addWide(editor.getComponent(), 0);
        form.addCheck("Colours of the Amiga (4,096)",
                      "The colours computed between the keys are rounded to those of the Amiga, in bands",
                      this::isAmiga,
                      amiga -> change.set(DEPTH,
                                          Integer.valueOf(amiga.booleanValue() ? ThemeColor.AMIGA_DEPTH
                                                                               : ThemeColor.FULL_DEPTH)));
        form.addChoice("Follows the camera",
                       "How much the sky goes up and down with the height of the camera",
                       List.of("As much as the tiles", "By half", "By a third", "By a quarter", "By a fifth"),
                       () -> (int) draft.getNumber(DIVISOR, ThemeSky.DEFAULT_DIVISOR) - 1,
                       index -> change.set(DIVISOR, Integer.valueOf(index + 1)));
        show();
    }

    /**
     * Get the component of the page.
     * 
     * @return The component.
     */
    JComponent getComponent()
    {
        final JPanel page = new JPanel(new BorderLayout());
        page.add(form.getRows(), BorderLayout.NORTH);
        return page;
    }

    /**
     * Tell whether the computed colours are those of the Amiga.
     * 
     * @return {@code true} if they are.
     */
    private boolean isAmiga()
    {
        return (int) draft.getNumber(DEPTH, ThemeColor.FULL_DEPTH) == ThemeColor.AMIGA_DEPTH;
    }

    /**
     * Take a ready sky, on the lines of the one shown.
     * 
     * @param index Its index.
     */
    private void take(int index)
    {
        final List<ColorKey> keys = CopperSteps.readSky(draft.getObject(SKY));
        final int end = Math.max(1, keys.get(keys.size() - 1).line());
        change(SkyPreset.values()[index].getKeys(end), false);
    }

    @Override
    public void change(List<ColorKey> keys, boolean held)
    {
        final Map<String, Object> sky = draft.getObject(SKY);
        CopperSteps.writeSky(sky, keys);
        change.set(SKY, sky, held);
    }

    @Override
    public void refresh()
    {
        show();
    }

    @Override
    public void show()
    {
        final List<ColorKey> keys = CopperSteps.readSky(draft.getObject(SKY));
        editor.show(keys,
                    Math.max(LINES, keys.get(keys.size() - 1).line() + 1),
                    isAmiga(),
                    ThemePage.getColors(draft));
        form.refresh();
    }
}
