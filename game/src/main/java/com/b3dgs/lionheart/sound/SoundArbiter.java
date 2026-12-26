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
package com.b3dgs.lionheart.sound;

/**
 * The choice between the effects asked in a step (audio.md, "Request: PlayFX"): an effect is accepted if its
 * priority is not lower than the one of the last accepted, or else if the lock of the last accepted is over. Only
 * the last accepted waits for the step, a second accepted before it replaces the first. The priority stays at the
 * last accepted value even when its lock is over. The lock counts steps here, where the original counts ticks of
 * 49.53 per second.
 */
public final class SoundArbiter
{
    /** Priority of the last accepted effect, the first accepts any (the original starts at 0 with no lock). */
    private int priority;
    /** Steps left of the lock of the last accepted effect. */
    private int still;
    /** The effect waiting for the step, {@code null} if none. */
    private SoundEffect pending;

    /**
     * Create the arbiter, with nothing locked.
     */
    public SoundArbiter()
    {
        super();
    }

    /**
     * Ask an effect.
     * 
     * @param effect The effect.
     * @return {@code true} if it is accepted and waits for the step.
     */
    public boolean offer(SoundEffect effect)
    {
        if (effect.priority() >= priority || still <= 0)
        {
            priority = effect.priority();
            still = effect.lock();
            pending = effect;
            return true;
        }
        return false;
    }

    /**
     * Tell if an effect waits for the step.
     * 
     * @return {@code true} if an effect was accepted in this step.
     */
    public boolean isWaiting()
    {
        return pending != null;
    }

    /**
     * Tell if nothing was asked that is still to be heard before another one: no effect waits and no lock holds.
     * 
     * @return {@code true} if so.
     */
    public boolean isFree()
    {
        return pending == null && still <= 0;
    }

    /**
     * End the step: take the effect to play, then count one step of the lock.
     * 
     * @return The effect to play, {@code null} if none was accepted.
     */
    public SoundEffect step()
    {
        final SoundEffect result = pending;
        pending = null;
        if (still > 0)
        {
            still--;
        }
        return result;
    }

    /**
     * Forget the lock and the waiting effect, at the load of a stage.
     */
    public void reset()
    {
        priority = 0;
        still = 0;
        pending = null;
    }
}
