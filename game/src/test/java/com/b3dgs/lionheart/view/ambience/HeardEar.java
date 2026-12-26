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
    /** The thunders and the drops heard, the oldest first. */
    private final List<Heard> heard = new ArrayList<>();
    /** The splashes of the rain heard, the oldest first. */
    private final List<Splash> splashes = new ArrayList<>();

    /**
     * Create the listener.
     */
    HeardEar()
    {
        super();
    }

    /**
     * Take the thunders and the drops heard.
     * 
     * @return What was heard since the last call.
     */
    List<Heard> take()
    {
        final List<Heard> taken = List.copyOf(heard);
        heard.clear();
        return taken;
    }

    /**
     * Take the splashes of the rain heard.
     * 
     * @return What was heard since the last call.
     */
    List<Splash> takeSplashes()
    {
        final List<Splash> taken = List.copyOf(splashes);
        splashes.clear();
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

    @Override
    public void hearSplash(int size, int rest, double x, double y)
    {
        splashes.add(new Splash(size, rest, x, y));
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

    /**
     * A splash of the rain told.
     * 
     * @param size Its size.
     * @param rest The rest after it, steps.
     * @param x The column in the view.
     * @param y The line in the view.
     */
    record Splash(int size, int rest, double x, double y)
    {
        // Record.
    }
}
