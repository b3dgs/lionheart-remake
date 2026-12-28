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

import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFolder;

/**
 * The files of the game in the class path, under {@link Game#RESOURCES}, behind the data folder of the player if there
 * is one.
 * 
 * @param data The data folder of the player ({@link Game#openDataFolder}), {@code null} for none.
 */
record PackagedFiles(DataFolder data) implements GameFiles
{
    /**
     * Create the provider of the files of the package.
     * 
     * @return The provider.
     */
    private static ResourceProvider createPackaged()
    {
        return new ClassPathProvider(Game.class.getClassLoader(), Game.RESOURCES);
    }

    @Override
    public Resources createResources()
    {
        return data == null ? new Resources(createPackaged()) : new Resources(data, createPackaged());
    }

    @Override
    public Resources createResources(ResourceProvider first)
    {
        return data == null ? new Resources(first, createPackaged())
                            : new Resources(first, data.behind(first), createPackaged());
    }
}
