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

import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Leaves of the trees of the stage that fall now and then, from side to side, carried by the wind ({@link LeafField}):
 * small ones behind the tiles, others over the actors and the heroes. Their pictures ({@link LeafPictures})
 * have the registers of the foliage of the tiles, so a leaf has the tones of the tree beside it, line by line.
 */
final class LeafDrawing implements AmbienceEffect
{
    /** The pictures. */
    private final TilePictures pictures;
    /** The leaves behind the tiles. */
    private final LeafField far;
    /** The leaves before the tiles, over the actors and the heroes. */
    private final LeafField near;
    /** The layer behind the tiles. */
    private final int behind;
    /** The layer before the tiles, over the actors and the heroes. */
    private final int before;

    /**
     * Create the leaves.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    LeafDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        pictures = new TilePictures(setup.textures(), List.of(() -> LeafPictures.create(theme)));
        far = new LeafField(theme.density() / 2.0, LeafField.FAR, random);
        near = new LeafField(theme.density() / 2.0, LeafField.NEAR, random);
        behind = setup.behind();
        before = setup.before();
    }

    @Override
    public void step(Air air)
    {
        far.step(air);
        near.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        render(commands, air, far, behind);
        render(commands, air, near, before);
    }

    /**
     * Draw the leaves of a depth.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param field The leaves.
     * @param layer The layer.
     */
    private void render(CommandBuffer commands, Air air, LeafField field, int layer)
    {
        final int size = LeafPictures.SIZE;
        for (int i = 0; i < LeafField.COUNT; i++)
        {
            final double opacity = field.getOpacity(air, i);
            final long column = Math.round(field.getDrawnX(air, i)) - size / 2;
            final long line = Math.round(field.getDrawnY(air, i)) - size / 2;
            if (field.isHere(i)
                && opacity > 0.0
                && Math.clamp(column, -size, air.getDrawnWidth()) == column
                && Math.clamp(line, -size, air.getHeight()) == line)
            {
                pictures.add(commands, air, 0, field.getPicture(i) * size, field.getShape(i) * size, size, size)
                        .position((float) column, (float) line)
                        .alpha((float) opacity)
                        .layer(layer);
            }
        }
    }

    @Override
    public boolean makeNext()
    {
        return pictures.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        return pictures.getReleases();
    }
}
