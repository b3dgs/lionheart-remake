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
package com.b3dgs.lionheart.scene;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.input.Actions;

/**
 * The input of a playtest, step by step, and a trace of its play: a hash of the place and the hit points of the hero
 * and of the number of actors at each step, to tell two plays apart.
 */
final class PlaytestTrace
{
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Multiplier of the hash. */
    private static final long PRIME = 1_099_511_628_211L;

    /** The script. */
    private final JsonObject script;
    /** The events of the input. */
    private final JsonArray events;
    /** The keys held. */
    private final boolean[] down = new boolean[Actions.LIST.size()];
    /** The input of the step. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
    /** The next event. */
    private int next;
    /** The hash of the trace. */
    private long hash = 1_469_598_103_934_665_603L;

    /**
     * Read a playtest.
     * 
     * @param resources The resources.
     * @param file The file, under {@code playtests/}.
     */
    PlaytestTrace(Resources resources, String file)
    {
        final ResourceKey key = new ResourceKey("playtests/" + file);
        script = new JsonReader().read(resources.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        events = script.get("input").asArray();
    }

    /**
     * Get the stage of the playtest.
     * 
     * @return The stage.
     */
    ResourceKey getStage()
    {
        return new ResourceKey(script.get("level").asString());
    }

    /**
     * Get the steps of the playtest.
     * 
     * @return The steps.
     */
    int getSteps()
    {
        return script.get("steps").asInt();
    }

    /**
     * Find an action by its name.
     * 
     * @param name The name.
     * @return The action.
     */
    private static Action action(String name)
    {
        for (final Action action : Actions.LIST)
        {
            if (action.name().equals(name))
            {
                return action;
            }
        }
        throw new IllegalArgumentException(name);
    }

    /**
     * Get the input of a step, the steps given in order from 0.
     * 
     * @param step The step.
     * @return The input of the step.
     */
    List<ActionFrame> input(int step)
    {
        final boolean[] held = down.clone();
        while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
        {
            final JsonObject event = events.get(next).asObject();
            down[action(event.get("action").asString()).id()] = event.get("down").asBoolean();
            next++;
        }
        final ActionFrame input = inputs.get(0);
        input.clear();
        for (final Action action : Actions.LIST)
        {
            final int i = action.id();
            input.setDigital(action, down[i], down[i] && !held[i], !down[i] && held[i]);
        }
        return inputs;
    }

    /**
     * Add the state of a play after a step to the trace.
     * 
     * @param play The play.
     */
    void observe(StagePlay play)
    {
        add(Double.doubleToLongBits(play.getPlace(0).getX()));
        add(Double.doubleToLongBits(play.getPlace(0).getY()));
        add(play.getStock(0).getHitPoints());
        add(play.getActors().getCount());
        add(play.isEnded() ? 1 : 0);
    }

    /**
     * Add a value to the hash.
     * 
     * @param value The value.
     */
    private void add(long value)
    {
        hash = (hash ^ value) * PRIME;
    }

    /**
     * Get the hash of the trace.
     * 
     * @return The hash, in hexadecimal.
     */
    String getHash()
    {
        return Long.toHexString(hash);
    }

    /**
     * Play a playtest in a view to its end or its last step.
     * 
     * @param resources The resources.
     * @param file The file, under {@code playtests/}.
     * @param play The play of its stage, closed by the caller.
     * @return The trace.
     */
    static PlaytestTrace play(Resources resources, String file, StagePlay play)
    {
        final PlaytestTrace trace = new PlaytestTrace(resources, file);
        for (int step = 0; step < trace.getSteps() && !play.isEnded(); step++)
        {
            play.step(trace.input(step));
            trace.observe(play);
        }
        return trace;
    }
}
