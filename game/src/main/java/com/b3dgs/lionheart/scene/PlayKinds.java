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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The kinds of the actors of a play by number, the same ones on the host and the guest of a network game: those of the
 * stage, then those of its boss part once it started. An actor type loaded by both is two kinds, as in the play: the
 * boss part has its own colours.
 */
final class PlayKinds
{
    /** Number of a kind that is not known. */
    static final int NONE = -1;

    /** The kinds, by number. */
    private final List<ActorKind> kinds = new ArrayList<>();
    /** The number of each kind. */
    private final Map<ActorKind, Integer> numbers = new IdentityHashMap<>();

    /**
     * Create the numbers, none.
     */
    PlayKinds()
    {
        super();
    }

    /**
     * Number the kinds of the play that have no number yet.
     * 
     * @param play The play, at its start or once its boss part started.
     */
    void add(StagePlay play)
    {
        add(play.getActors().getSet());
        add(BossPart.get(play.getActors()).getSet());
    }

    /**
     * Number the kinds of a set: its enemies by type, then its roles by name.
     * 
     * @param set The set, {@code null} for none.
     */
    private void add(ActorSet set)
    {
        if (set == null)
        {
            return;
        }
        new TreeMap<>(set.getEnemies()).values().forEach(this::add);
        for (final String role : StageFile.ROLES)
        {
            add(set.getRole(role));
        }
    }

    /**
     * Number a kind.
     * 
     * @param kind The kind, {@code null} for none.
     */
    private void add(ActorKind kind)
    {
        if (kind != null)
        {
            numbers.computeIfAbsent(kind, added ->
            {
                kinds.add(added);
                return Integer.valueOf(kinds.size() - 1);
            });
        }
    }

    /**
     * Get the number of a kind.
     * 
     * @param kind The kind.
     * @return The number, {@link #NONE} if it has none.
     */
    int getNumber(ActorKind kind)
    {
        final Integer number = numbers.get(kind);
        return number == null ? NONE : number.intValue();
    }

    /**
     * Get a kind.
     * 
     * @param number The number.
     * @return The kind, {@code null} if there is none.
     */
    ActorKind get(int number)
    {
        return number >= 0 && number < kinds.size() ? kinds.get(number) : null;
    }
}
