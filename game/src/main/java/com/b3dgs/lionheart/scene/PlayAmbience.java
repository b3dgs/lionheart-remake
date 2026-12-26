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

import java.util.List;

import com.b3dgs.lionheart.sound.AmbientSound;
import com.b3dgs.lionheart.sound.AmbientSounds;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ambience.AmbienceEar;

/**
 * Gives a sound to what the ambience of the views drawn on this machine does (docs/remake/sound.md, "Sounds of the
 * ambience"): nothing of it goes through the events of the play, so nothing of it is sent in a network game.
 */
final class PlayAmbience implements AmbienceEar
{
    /** The sounds. */
    private final AmbientSounds sounds;

    /**
     * Create the listener, the samples read.
     * 
     * @param sounds The sounds of the ambience.
     */
    PlayAmbience(AmbientSounds sounds)
    {
        super();

        this.sounds = sounds;
        sounds.prepare();
    }

    /**
     * Follow a step of the drawing, after the one of the effects of the play.
     * 
     * @param pictures The pictures of the views, stepped, none while they are black.
     */
    void step(List<StagePicture> pictures)
    {
        for (final StagePicture picture : pictures)
        {
            picture.tellAmbience(this);
        }
        sounds.step();
    }

    @Override
    public void hearThunder(int variant, double x, double y)
    {
        sounds.ask(AmbientSound.THUNDER, variant, 0, x, y);
    }

    @Override
    public void hearDrop(int size, double x, double y)
    {
        sounds.ask(AmbientSound.DROP, size, AmbientSounds.DROP_REST, x, y);
    }

    @Override
    public void hearSplash(int size, int rest, double x, double y)
    {
        sounds.ask(AmbientSound.SPLASH, size, rest, x, y);
    }
}
