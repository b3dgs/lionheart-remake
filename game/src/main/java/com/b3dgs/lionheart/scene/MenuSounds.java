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

import com.b3dgs.lionheart.menu.MenuSound;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Tracks;

/**
 * The sounds of the menu scenes: the tune effect of the menu and the tunes of the sound test (menu.md, "Options"), each
 * created when it is first heard and closed before the play.
 */
final class MenuSounds implements MenuSound
{
    /** The services of the play, whose audio creates the sounds. */
    private final PlayServices services;
    /** The sound test, {@code null} until a tune is chosen. */
    private Sounds tunes;
    /** The sounds of the ping of the menu, {@code null} until the first ping. */
    private Sounds pings;

    /**
     * Create the sounds, silent.
     * 
     * @param services The services whose audio creates the sounds.
     */
    MenuSounds(PlayServices services)
    {
        this.services = services;
    }

    /**
     * Play the tune effect of the menu: effect -1 of the module {@code options_ping}, silent while a tune of the sound
     * test is loaded (menu.md, "Input").
     */
    @Override
    public void ping()
    {
        if (tunes == null)
        {
            if (pings == null)
            {
                pings = services.audio().createSounds();
                pings.setEffects(Tracks.MENU);
            }
            pings.getEffects().play(Tracks.MENU_PING, SoundPan.CENTER);
            pings.step();
        }
    }

    @Override
    public void tune(int number)
    {
        stopTunes();
        if (number > 0)
        {
            tunes = services.audio().createSounds();
            tunes.play(Tracks.soundTest(number));
        }
    }

    /**
     * Stop the sounds of the menu before the play or at the end of the game: the ping and the tune of the sound test.
     */
    void stop()
    {
        stopTunes();
        if (pings != null)
        {
            pings.close();
            pings = null;
        }
    }

    /**
     * Tell if a tune of the sound test is loaded.
     * 
     * @return {@code true} from the choice of a tune until it is stopped.
     */
    boolean hasTune()
    {
        return tunes != null;
    }

    /**
     * Stop the tune of the sound test.
     */
    void stopTunes()
    {
        if (tunes != null)
        {
            tunes.close();
            tunes = null;
        }
    }
}
