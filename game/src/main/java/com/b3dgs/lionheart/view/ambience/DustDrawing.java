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
import java.util.function.Supplier;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Dust in the wind, by puffs ({@link Puffs}): grains and low clouds ({@link DustField}), thick just over a floor and
 * thinner with the height. The floor is the surface of the water or of the lava; for sand it is the ground, near which
 * the grains run, and breaths of wind ({@link WindDrawing}) go by behind the tiles.
 */
final class DustDrawing implements AmbienceEffect
{
    /** Depths of the grains. */
    private static final int DEPTHS = 2;
    /** Tones: half of the grains, the clouds, the other grains. */
    private static final int TONES = 3;
    /** The grains of a dust, the farthest first. */
    private static final DustField.Look[] DUST =
    {
        new DustField.Look(1, 76.8, 0.6, 0.8), new DustField.Look(1, 57.6, 1.0, 1.0)
    };
    /** The grains of a sand. */
    private static final DustField.Look[] SAND =
    {
        new DustField.Look(2, 20.0, 0.6, 0.8), new DustField.Look(3, 14.0, 1.0, 1.0)
    };
    /** The width of a cloud, pixels: half of a cloud of fog. */
    private static final int WIDTH = FogBanks.WIDTH / 2;
    /** The height of a cloud, pixels: half of a cloud of fog. */
    private static final int HEIGHT = FogBanks.HEIGHT / 2;
    /** Pixels under the line of the ground down to which sand runs: before the edge of the ground, that is dark. */
    private static final int SAND_DEPTH = 8;
    /** The clouds. */
    private static final DustField.Look CLOUDS = new DustField.Look(WIDTH, 0.0, 0.5, 1.0);
    /** Pixels from a cloud to the next one, on average. */
    private static final double APART = 90.0;
    /** Opacity under which a cloud is not seen. */
    private static final double FAINT = 0.04;
    /** The width of a piece of a cloud that lies on slopes, pixels. */
    private static final int PIECE = 8;
    /** What is left of a cloud from a piece to the next one after the end of its ground. */
    private static final double END = 0.6;
    /** Lines of wind by square meter. */
    private static final double LINES = 0.05;
    /** The air beside the largest view, more than half a cloud, pixels. */
    private static final double BORDER = 80.0;

    /** The pictures: the clouds, then a pixel by tone of the grains. */
    private final TilePictures pictures;
    /** Pixels under the line of its floor down to which the dust goes. */
    private final int depth;
    /** The puffs. */
    private final Puffs puffs;
    /** The clouds. */
    private final DustField banks;
    /** The grains by depth, the farthest first. */
    private final DustField[] grains = new DustField[DEPTHS];
    /** The layers by depth. */
    private final int[] layers;
    /** The breaths of wind, {@code null} for none. */
    private final WindDrawing wind;

    /**
     * Create the dust, none before the first step.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    DustDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        final boolean sand = theme.kind() == ThemeAmbience.Kind.SAND;
        depth = sand ? SAND_DEPTH : 0;
        final int register = theme.getRegister(1, TONES);
        final List<Supplier<TilePicture>> makers = new ArrayList<>();
        for (int i = 0; i < FogBanks.COUNT; i++)
        {
            final long seed = random.nextLong();
            makers.add(() -> createCloud(register, new RandomSource(seed)));
        }
        makers.add(() -> TilePicture.dots(theme.getRegister(0, TONES), theme.getRegister(2, TONES)));
        pictures = new TilePictures(setup.textures(), makers);
        layers = new int[]
        {
            setup.behind(), setup.before()
        };
        final double width = setup.width() + 2.0 * BORDER;
        puffs = new Puffs(width, random);
        banks = new DustField(width,
                              (int) Math.ceil(width / APART),
                              CLOUDS,
                              sand,
                              puffs,
                              random);
        for (int i = 0; i < DEPTHS; i++)
        {
            final DustField.Look look = sand ? SAND[i] : DUST[i];
            final double area = Scale.toMeters(width) * Scale.toMeters(look.height());
            final int count = (int) Math.ceil(theme.density() * area);
            grains[i] = new DustField(width, count, look, sand, puffs, random);
        }
        wind = sand ? new WindDrawing(theme, LINES, setup.behind(), setup, random) : null;
    }

    /**
     * Create the picture of a cloud: a cloud of fog, smaller.
     * 
     * @param register The register.
     * @param random The source of its shape.
     * @return The picture.
     */
    private static TilePicture createCloud(int register, RandomSource random)
    {
        final byte[] fog = FogBanks.create(random);
        final byte[] pixels = new byte[WIDTH * HEIGHT];
        for (int i = 0; i < pixels.length; i++)
        {
            final int column = i % WIDTH * FogBanks.WIDTH / WIDTH;
            final int line = i / WIDTH * FogBanks.HEIGHT / HEIGHT;
            pixels[i] = fog[line * FogBanks.WIDTH + column];
        }
        return TilePicture.shaded(WIDTH, HEIGHT, register, pixels);
    }

    @Override
    public void step(Air air)
    {
        puffs.step(air);
        banks.step(air);
        for (final DustField field : grains)
        {
            field.step(air);
        }
        if (wind != null)
        {
            wind.step(air);
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        if (wind != null)
        {
            wind.render(commands, air);
        }
        for (int i = 0; i < banks.getCount(); i++)
        {
            renderCloud(commands, air, i);
        }
        for (int i = 0; i < DEPTHS; i++)
        {
            for (int j = 0; j < grains[i].getCount(); j++)
            {
                renderGrain(commands, air, i, j);
            }
        }
    }

    /**
     * Draw a cloud: whole on the water, by pieces on the ground.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param index The index of the cloud.
     */
    private void renderCloud(CommandBuffer commands, Air air, int index)
    {
        final double opacity = banks.getLook().opacity() * banks.getOpacity(air, index);
        final long left = Math.round(banks.getX(air, index)) - WIDTH / 2;
        final double column = air.getDrawnX((double) left, 1.0);
        if (opacity > FAINT && column > -WIDTH && column < air.getDrawnWidth())
        {
            if (banks.isOnGround(index))
            {
                renderPieces(commands, air, index, left, opacity);
            }
            else
            {
                renderPiece(commands, air, index, left, left, WIDTH, banks.getFloor(index), opacity);
            }
        }
    }

    /**
     * Draw a cloud on the ground piece by piece from its middle, each one at the height of its own column. The columns
     * do not move with the cloud, which goes through them, so nothing jumps on a slope. It fades where the ground ends
     * and where a wall starts.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param index The index of the cloud.
     * @param left The column of its left in the air.
     * @param opacity Its opacity.
     */
    private void renderPieces(CommandBuffer commands, Air air, int index, long left, double opacity)
    {
        final long middle = Math.floorDiv(left + WIDTH / 2, PIECE) * PIECE;
        for (int way = -PIECE; way <= PIECE; way += 2 * PIECE)
        {
            double floor = banks.getFloor(index);
            double strength = opacity;
            final long first = way < 0 ? middle - PIECE : middle;
            for (long piece = first; piece > left - PIECE && piece < left + WIDTH; piece += way)
            {
                final double next = DustField.getFloor(air, piece + PIECE / 2.0, floor);
                if (next < Double.POSITIVE_INFINITY)
                {
                    floor = next;
                }
                else
                {
                    strength *= END;
                }
                final long from = Math.max(piece, left);
                final int width = (int) (Math.min(piece + PIECE, left + WIDTH) - from);
                renderPiece(commands, air, index, left, from, width, floor, strength);
            }
        }
    }

    /**
     * Draw a piece of a cloud.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param index The index of the cloud.
     * @param left The column of the left of the cloud in the air.
     * @param from The column of the left of the piece in the air.
     * @param width The width of the piece, pixels of the screen.
     * @param floor The line of its floor in the air.
     * @param opacity Its opacity.
     */
    private void renderPiece(CommandBuffer commands,
                             Air air,
                             int index,
                             long left,
                             long from,
                             int width,
                             double floor,
                             double opacity)
    {
        final long column = Math.round(air.getDrawnX((double) from, 1.0));
        final long line = Math.round(air.getDrawnY(floor, 1.0)) - FogBanks.GROUND * HEIGHT / FogBanks.HEIGHT + depth;
        if (Math.clamp(column, 1 - width, air.getDrawnWidth() - 1) == column
            && Math.clamp(line, 1 - HEIGHT, air.getHeight() - 1) == line)
        {
            pictures.add(commands, air, index % FogBanks.COUNT, (int) (from - left), 0, width, HEIGHT)
                    .position((float) column, (float) line)
                    .alpha((float) opacity)
                    .layer(layers[1]);
        }
    }

    /**
     * Draw a grain.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param plane The index of the depth.
     * @param index The index of the grain.
     */
    private void renderGrain(CommandBuffer commands, Air air, int plane, int index)
    {
        final DustField field = grains[plane];
        final int size = field.getLook().width();
        final double opacity = field.getLook().opacity() * field.getOpacity(air, index);
        final long column = Math.round(field.getDrawnX(air, index));
        final long line = Math.round(field.getDrawnY(air, index)) + depth;
        if (opacity > 0.0
            && Math.clamp(column, -size, air.getDrawnWidth()) == column
            && Math.clamp(line, 0, air.getHeight() - 1) == line)
        {
            pictures.add(commands, air, FogBanks.COUNT, index % 2, 0, 1, 1)
                    .position((float) column, (float) line)
                    .scale((float) size, 1.0F)
                    .alpha((float) opacity)
                    .layer(layers[plane]);
        }
    }

    @Override
    public boolean makeNext()
    {
        return pictures.makeNext() || wind != null && wind.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>(pictures.getReleases());
        if (wind != null)
        {
            releases.addAll(wind.getReleases());
        }
        return releases;
    }
}
