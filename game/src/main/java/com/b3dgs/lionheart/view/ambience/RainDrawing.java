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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticlePainter;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * A rain by showers ({@link Showers}) that leans with the wind, over the actors and the heroes: drops that end on
 * the ground or on the water in a splash ({@link RainField}), and the lightnings of the storms ({@link Lightning}).
 */
final class RainDrawing implements AmbienceEffect
{
    /** Opacity of the drops of a drizzle. */
    private static final double FAINT = 0.45;
    /** Opacity of the drops of a downpour. */
    private static final double THICK = 0.7;
    /** Opacity of a splash. */
    private static final double SPLASH = 0.95;
    /** Columns between the splashes of the end of a bolt. */
    private static final double SPARKS = 4.0;
    /** Index of the picture of the drops and of the splashes. */
    private static final int DROPS = 0;
    /** Index of the picture of the lightnings. */
    private static final int BOLT = 1;

    /** The pictures. */
    private final TilePictures pictures;
    /** The layer before the tiles, over the actors and the heroes. */
    private final int layer;
    /** The weather. */
    private final Showers showers;
    /** The drops. */
    private final RainField field;
    /** The lightnings. */
    private final Lightning lightning;
    /** Draws a drop. */
    private final ParticlePainter painter = this::renderDrop;
    /** The air of the picture. */
    private Air shown;
    /** The columns of the lean of the drops of the picture. */
    private int lean;

    /**
     * Create the rain.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    RainDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        layer = setup.before();
        pictures = new TilePictures(setup.textures(),
                                    List.of(() -> RainPictures.create(theme.getRegister(0, 1)),
                                            () -> BoltPictures.create(theme.getRegister(1, 2),
                                                                      theme.getRegister(0, 2))));
        showers = new Showers(new RandomSource(random.nextLong()));
        lightning = new Lightning(setup.height(), new RandomSource(random.nextLong()));
        field = new RainField(setup, theme.density(), random);
    }

    @Override
    public void step(Air air)
    {
        showers.step();
        field.step(air, showers.getStrength());
        if (lightning.step(air, showers.isStorm() ? showers.getStrength() : 0.0))
        {
            for (int i = -1; i <= 1; i++)
            {
                field.addSplash(air, lightning.getEndX() + i * SPARKS, lightning.getEndY(), true);
            }
        }
    }

    @Override
    public void tell(Air air, AmbienceEar ear)
    {
        if (lightning.isFallen())
        {
            ear.hearThunder(lightning.getVariant(),
                            air.getSideX(lightning.getEndX()),
                            air.getSideY(lightning.getEndY()));
        }
        field.tell(air, ear);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        final double part = air.getPart();
        renderLightning(commands, air);
        shown = air;
        lean = Math.clamp(Math.round(field.getLean(air) * RainPictures.HEIGHT), -RainPictures.LEAN, RainPictures.LEAN);
        field.render(commands, air, painter);
        for (int i = 0; i < RainField.SPLASH_COUNT; i++)
        {
            final int picture = field.getSplashPicture(i);
            if (picture < RainField.SPLASHES)
            {
                add(commands,
                    air,
                    picture * RainPictures.CELL + RainPictures.CELL / 2 - RainPictures.SPLASH_SIDE,
                    RainPictures.LENGTH_COUNT + (field.isSplashLarge(i) ? 1 : 0),
                    2 * RainPictures.SPLASH_SIDE + 1,
                    RainPictures.SPLASH_HEIGHT,
                    Math.round(field.getSplashX(air, i)) - RainPictures.SPLASH_SIDE,
                    Math.round(field.getSplashY(air, i)) - RainPictures.SPLASH_HEIGHT,
                    SPLASH * part);
            }
        }
    }

    /**
     * Draw a drop.
     * 
     * @param commands The buffer.
     * @param drops The drops of its pace.
     * @param index The index of the drop.
     * @param x The column of its head.
     * @param y The line of its head.
     */
    private void renderDrop(CommandBuffer commands, ParticleEmitter drops, int index, double x, double y)
    {
        final int tail = Math.max(0, lean);
        final double size = field.getSize(drops, index);
        final int row = (int) Math.round(size * (RainPictures.LENGTH_COUNT - 1));
        final int length = RainPictures.getLength(row);
        add(commands,
            shown,
            (lean + RainPictures.LEAN) * RainPictures.CELL + RainPictures.CELL / 2 - tail,
            row,
            Math.abs(lean) + 1,
            length,
            Math.round(x) - tail,
            Math.round(y) - length,
            RainField.getOpacity(drops, index) * Values.lerp(FAINT, THICK, size) * shown.getPart());
    }

    /**
     * Draw the lower lines of a line of cells of the picture of the drops, if they are seen.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param x The first column of the part.
     * @param row The line of cells.
     * @param width The columns of the part.
     * @param height The lines of the part.
     * @param left The column where it is drawn.
     * @param top The line where it is drawn.
     * @param opacity The opacity.
     */
    private void add(CommandBuffer commands,
                     Air air,
                     int x,
                     int row,
                     int width,
                     int height,
                     long left,
                     long top,
                     double opacity)
    {
        if (Math.clamp(left, 1 - width, air.getDrawnWidth() - 1) == left
            && Math.clamp(top, 1 - height, air.getHeight() - 1) == top)
        {
            pictures.add(commands, air, DROPS, x, (row + 1) * RainPictures.HEIGHT - height, width, height)
                    .position((float) left, (float) top)
                    .alpha((float) opacity)
                    .layer(layer);
        }
    }

    /**
     * Draw the lightning, if any.
     * 
     * @param commands The buffer.
     * @param air The air.
     */
    private void renderLightning(CommandBuffer commands, Air air)
    {
        final double opacity = lightning.getOpacity(air.getAlpha()) * air.getPart();
        for (int i = 0; i < lightning.getCount(); i++)
        {
            final int row = lightning.getShape(i) + (lightning.isBranch(i) ? BoltPictures.SHAPES : 0);
            final long column = Math.round(lightning.getDrawnX(air, i)) - BoltPictures.CELL / 2;
            pictures.add(commands,
                         air,
                         BOLT,
                         (lightning.getLean(i) + BoltPictures.LEAN) * BoltPictures.CELL,
                         row * BoltPictures.HEIGHT,
                         BoltPictures.CELL,
                         lightning.getHeight(i))
                    .position((float) column,
                              (float) Math.round(lightning.getDrawnY(air, i)))
                    .alpha((float) opacity)
                    .layer(layer);
        }
    }

    @Override
    public double getFlash(double alpha)
    {
        return lightning.getFlash(alpha);
    }

    @Override
    public boolean makeNext()
    {
        return pictures.makeNext() || field.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>(pictures.getReleases());
        releases.addAll(field.getReleases());
        return releases;
    }
}
