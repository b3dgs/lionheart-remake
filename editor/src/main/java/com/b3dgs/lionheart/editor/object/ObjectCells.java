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

import java.awt.Component;
import java.util.function.Function;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.SwingConstants;

/**
 * The cells of the palette of the objects: the picture over the name, what it does in the tool tip.
 */
@SuppressWarnings("serial")
final class ObjectCells extends DefaultListCellRenderer
{
    /** The side of a picture. */
    private final int size;
    /** The size of the name, relative to the text. */
    private final double small;
    /** Gives the number of records of an object. */
    private final transient Function<StageObject, Integer> uses;

    /**
     * Create the renderer.
     * 
     * @param size The side of a picture.
     * @param small The size of the name, relative to the text.
     * @param uses Gives the number of records of an object.
     */
    ObjectCells(int size, double small, Function<StageObject, Integer> uses)
    {
        super();
        this.size = size;
        this.small = small;
        this.uses = uses;
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list,
                                                  Object value,
                                                  int index,
                                                  boolean selected,
                                                  boolean focus)
    {
        super.getListCellRendererComponent(list, "", index, selected, focus);
        final StageObject object = (StageObject) value;
        setIcon(new ObjectIcon(object, size));
        setText("<html><center>" + object.name() + "</center></html>");
        setFont(list.getFont().deriveFont((float) (small * list.getFont().getSize2D())));
        setHorizontalAlignment(SwingConstants.CENTER);
        setHorizontalTextPosition(SwingConstants.CENTER);
        setVerticalTextPosition(SwingConstants.BOTTOM);
        setVerticalAlignment(SwingConstants.TOP);
        setToolTipText("<html><b>" + object.name() + "</b><br>" + object.kind().text().about() + "<br>Placed: "
                       + uses.apply(object) + "</html>");
        return this;
    }
}
