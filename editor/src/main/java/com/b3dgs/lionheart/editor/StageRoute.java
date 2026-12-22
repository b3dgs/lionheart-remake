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
package com.b3dgs.lionheart.editor;

import java.util.Locale;

import com.b3dgs.lionheart.reach.Answer;

/**
 * The answer of {@link StageRoutes} for a checkpoint or an exit, and its line.
 * 
 * @param name The name of the checkpoint or of the exit.
 * @param from The name of the start of the route.
 * @param answer The answer.
 */
record StageRoute(String name, String from, Answer answer)
{
    /** What a line without route tells. */
    static final String NO_ROUTE = "no route found";

    @Override
    public String toString()
    {
        final Locale locale = Locale.ROOT;
        final Integer steps = Integer.valueOf(answer.route().getSteps());
        if (answer.found())
        {
            return String.format(locale,
                                 "%s: reached from %s in %d steps, %d hit points lost",
                                 name,
                                 from,
                                 steps,
                                 Integer.valueOf(answer.arrival().hurts()));
        }
        return String.format(locale,
                             "%s: %s from %s within %d tries, nearest place %.1f, %.1f in %d steps",
                             name,
                             NO_ROUTE,
                             from,
                             Integer.valueOf(answer.tries()),
                             Double.valueOf(answer.arrival().place().x()),
                             Double.valueOf(answer.arrival().place().feet()),
                             steps);
    }
}
