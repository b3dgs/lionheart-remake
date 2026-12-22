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
package com.b3dgs.lionheart.reach;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.input.Actions;

/**
 * A route: the actions held at each step, from a place where the hero stands at rest. Two holds that follow each other
 * never hold the same actions. In a file it is the {@code steps} and the {@code input} of a playtest: an event for each
 * action pressed or released.
 * 
 * @param holds The holds, in their order.
 */
public record Route(List<Hold> holds)
{
    /** The route without a step. */
    public static final Route EMPTY = new Route(List.of());
    /** Member of the steps. */
    private static final String STEPS = "steps";
    /** Member of the events. */
    private static final String INPUT = "input";
    /** Member of the step of an event. */
    private static final String STEP = "step";
    /** Member of the action of an event. */
    private static final String ACTION = "action";
    /** Member of the way of an event: pressed or released. */
    private static final String DOWN = "down";

    /**
     * Create a route, the holds that follow each other with the same actions made one.
     */
    public Route
    {
        final List<Hold> merged = new ArrayList<>(holds.size());
        for (final Hold hold : holds)
        {
            final int last = merged.size() - 1;
            if (last >= 0 && merged.get(last).keys() == hold.keys())
            {
                merged.set(last, new Hold(hold.keys(), merged.get(last).steps() + hold.steps()));
            }
            else
            {
                merged.add(hold);
            }
        }
        holds = List.copyOf(merged);
    }

    /**
     * Read a route.
     * 
     * @param script The object with its {@code steps} and its {@code input}, as a playtest.
     * @return The route.
     * @throws IllegalArgumentException If an action is unknown.
     */
    public static Route read(JsonObject script)
    {
        final JsonArray events = script.get(INPUT).asArray();
        final int steps = script.get(STEPS).asInt();
        final List<Hold> holds = new ArrayList<>();
        int keys = 0;
        int from = 0;
        for (int i = 0; i < events.size(); i++)
        {
            final JsonObject event = events.get(i).asObject();
            final int step = Math.min(steps, event.get(STEP).asInt());
            if (step > from)
            {
                holds.add(new Hold(keys, step - from));
                from = step;
            }
            final int bit = Hold.bit(find(event.get(ACTION).asString()));
            keys = event.get(DOWN).asBoolean() ? keys | bit : keys & ~bit;
        }
        if (steps > from)
        {
            holds.add(new Hold(keys, steps - from));
        }
        return new Route(holds);
    }

    /**
     * Find an action by its name.
     * 
     * @param name The name.
     * @return The action.
     * @throws IllegalArgumentException If it is unknown.
     */
    private static Action find(String name)
    {
        for (final Action action : Actions.LIST)
        {
            if (action.name().equals(name))
            {
                return action;
            }
        }
        throw new IllegalArgumentException("Unknown action " + name);
    }

    /**
     * Get the length of the route.
     * 
     * @return The steps.
     */
    public int getSteps()
    {
        int steps = 0;
        for (final Hold hold : holds)
        {
            steps += hold.steps();
        }
        return steps;
    }

    /**
     * Get this route followed by another, which starts where this one ends at rest.
     * 
     * @param next The route after this one.
     * @return The route.
     */
    public Route then(Route next)
    {
        final List<Hold> all = new ArrayList<>(holds);
        all.addAll(next.holds);
        return new Route(all);
    }

    /**
     * Write the route in the object being written: its {@code steps} and its {@code input}, as a playtest.
     * 
     * @param json The writer, inside an object.
     */
    public void write(JsonWriter json)
    {
        json.name(STEPS).value(getSteps()).name(INPUT).beginArray();
        int step = 0;
        int before = 0;
        for (final Hold hold : holds)
        {
            for (final Action action : Actions.LIST)
            {
                final int bit = Hold.bit(action);
                if (((hold.keys() ^ before) & bit) != 0)
                {
                    json.beginObject().name(STEP).value(step).name(ACTION).value(action.name());
                    json.name(DOWN).value((hold.keys() & bit) != 0).endObject();
                }
            }
            before = hold.keys();
            step += hold.steps();
        }
        json.endArray();
    }
}
