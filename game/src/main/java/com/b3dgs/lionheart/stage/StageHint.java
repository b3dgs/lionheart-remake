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
package com.b3dgs.lionheart.stage;

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.input.Actions;

/**
 * A hint of a stage, an item of the member {@code hints} of its file ({@link StageFile#hints()}): a text shown to a
 * player while the middle of his hero is in a part of the width of the level (docs/remake/training.md).
 * 
 * <pre>
 * {"from": 36, "to": 47, "text": "training.jump", "actions": ["jump"]}
 * </pre>
 * 
 * @param from The left of the part, cells from the left of the level, included.
 * @param to The right of the part, cells from the left of the level, excluded.
 * @param text The key of the text in the strings files.
 * @param actions The actions whose buttons take the place of the placeholders of the text, in their order.
 */
public record StageHint(double from, double to, String text, List<Action> actions)
{
    /** The actions a text can name. */
    private static final List<Action> NAMED = List.of(Actions.LEFT,
                                                      Actions.RIGHT,
                                                      Actions.UP,
                                                      Actions.DOWN,
                                                      Actions.JUMP,
                                                      Actions.ATTACK);
    /** Members of a hint. */
    private static final Schema SCHEMA = new Schema();
    /** Left of the part. */
    private static final Parameter<Double> FROM_MEMBER = SCHEMA.real("from")
                                                        .description("Left of the part of the level, cells.")
                                                        .min(Double.valueOf(0.0))
                                                        .required();
    /** Right of the part. */
    private static final Parameter<Double> TO_MEMBER = SCHEMA.real("to")
                                                      .description("Right of the part of the level, cells, excluded.")
                                                      .min(Double.valueOf(0.0))
                                                      .required();
    /** Text. */
    private static final Parameter<String> TEXT_MEMBER = SCHEMA.text("text")
                                                        .description("Key of the text in the strings.")
                                                        .minLength(1)
                                                        .required();
    /** Actions named by the text. */
    private static final Parameter<List<String>> ACTIONS_MEMBER = SCHEMA.choice("actions",
                                                                         NAMED.stream()
                                                                              .map(Action::name)
                                                                              .toArray(String[]::new))
                                                                 .description("Actions of its placeholders, in order.")
                                                                 .list()
                                                                 .defaultValue(List.of());

    /**
     * Keep the values.
     * 
     * @param from The left of the part, cells, included.
     * @param to The right of the part, cells, excluded.
     * @param text The key of the text in the strings files.
     * @param actions The actions of the placeholders of the text, in their order.
     */
    public StageHint
    {
        actions = List.copyOf(actions);
    }

    /**
     * Get the schema of a hint, for the schema of the stage file.
     * 
     * @return The schema.
     */
    static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a hint.
     * 
     * @param configuration The object of the hint.
     * @return The hint.
     * @throws com.b3dgs.lionengine.DefinitionException If the hint is refused, or its right is not after its left.
     */
    static StageHint read(Configuration configuration)
    {
        final double from = FROM_MEMBER.read(configuration).doubleValue();
        final double to = TO_MEMBER.read(configuration).doubleValue();
        if (to <= from)
        {
            throw configuration.createError(TO_MEMBER.getName(), "Not after the left of the hint: " + to);
        }
        final List<Action> actions = ACTIONS_MEMBER.read(configuration).stream().map(StageHint::getAction).toList();
        return new StageHint(from, to, TEXT_MEMBER.read(configuration), actions);
    }

    /**
     * Get an action a text can name.
     * 
     * @param name The name of the action, one of the choices of the member.
     * @return The action.
     */
    private static Action getAction(String name)
    {
        return NAMED.stream().filter(action -> action.name().equals(name)).findFirst().orElseThrow();
    }

    /**
     * Tell if the hint shows for a place.
     * 
     * @param x The place, cells from the left of the level.
     * @return {@code true} if it is in the part of the hint.
     */
    public boolean isAt(double x)
    {
        return x >= from && x < to;
    }
}
