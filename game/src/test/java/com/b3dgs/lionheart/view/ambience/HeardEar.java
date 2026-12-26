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
package com.b3dgs.lionheart.view.ambience;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps what the ambience tells in a step, for the tests.
 */
final class HeardEar implements AmbienceEar
{
    /** What was heard, the oldest first. */
    private final List<Heard> heard = new ArrayList<>();

    /**
     * Create the listener.
     */
    HeardEar()
    {
        super();
    }

    /**
     * Take what was heard.
     * 
     * @return What was heard since the last call.
     */
    List<Heard> take()
    {
        final List<Heard> taken = List.copyOf(heard);
        heard.clear();
        return taken;
    }

    @Override
    public void hearThunder(int variant, double x, double y)
    {
        heard.add(new Heard(true, variant, x, y));
    }

    @Override
    public void hearDrop(int size, double x, double y)
    {
        heard.add(new Heard(false, size, x, y));
    }

    /**
     * A sound told.
     * 
     * @param thunder {@code true} for a thunder, {@code false} for a drop.
     * @param variant The variant of the thunder, the size of the drop.
     * @param x The column in the view.
     * @param y The line in the view.
     */
    record Heard(boolean thunder, int variant, double x, double y)
    {
        // Record.
    }
}
