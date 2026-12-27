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
package com.b3dgs.lionheart.cinematic.effect;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CpuFilter;
import com.b3dgs.lionengine.render.CustomFilter;
import com.b3dgs.lionengine.render.FilterKind;
import com.b3dgs.lionengine.render.FilterParameter;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A dynamic effect of a cinematic: a custom post filter of the engine, run after a layer on the frame drawn so far
 * ({@code CommandBuffer.effect}). Each effect has both versions, for every renderer: a fragment shader of
 * {@code cinematics/effects/} for those drawing on the GPU, and the same arithmetic on the CPU for the others.
 * 
 * <p>
 * Every effect takes the parameters {@link #ORIGIN_X}, {@link #ORIGIN_Y}, {@link #CLOCK} and {@link #STRENGTH}, then
 * its own ({@link #getExtras()}). The values are those of the renderer ({@code RenderBackend.setParameter}), one set
 * per effect: a frame shows an effect once.
 * </p>
 */
public final class EffectFilter implements CustomFilter
{
    /** The farthest place, pixels. */
    public static final float FARTHEST = 4096.0F;
    /** The farthest place the other way, pixels. */
    public static final float OPPOSITE = -4096.0F;
    /** The horizontal place of the effect, pixels of the frame. */
    public static final FilterParameter ORIGIN_X = new FilterParameter("originX", 0.0F, OPPOSITE, FARTHEST);
    /** The vertical place of the effect, pixels of the frame from its top. */
    public static final FilterParameter ORIGIN_Y = new FilterParameter("originY", 0.0F, OPPOSITE, FARTHEST);
    /** The time, seconds. */
    public static final FilterParameter CLOCK = new FilterParameter("clock", 0.0F, 0.0F, FARTHEST);
    /** The strength, 0 for the frame unchanged. */
    public static final FilterParameter STRENGTH = new FilterParameter("strength", 0.0F, 0.0F, 1.0F);
    /** The lit border of the clouds, which glows. */
    public static final EffectFilter RIM = new EffectFilter(CpuEffects.RIM, RimCpu.EXTRAS);
    /** The light of the sun crossing the clouds, which shimmers along its rays. */
    public static final EffectFilter RAYS = new EffectFilter(CpuEffects.RAYS, RaysCpu.EXTRAS);
    /** The same for a second light of a frame. */
    public static final EffectFilter RAYS_2 = new EffectFilter(CpuEffects.RAYS, "-2", RaysCpu.EXTRAS);
    /** The same for a third light of a frame. */
    public static final EffectFilter RAYS_3 = new EffectFilter(CpuEffects.RAYS, "-3", RaysCpu.EXTRAS);
    /** The same for a fourth light of a frame. */
    public static final EffectFilter RAYS_4 = new EffectFilter(CpuEffects.RAYS, "-4", RaysCpu.EXTRAS);
    /** The same for a fifth light of a frame. */
    public static final EffectFilter RAYS_5 = new EffectFilter(CpuEffects.RAYS, "-5", RaysCpu.EXTRAS);
    /** The same for a sixth light of a frame. */
    public static final EffectFilter RAYS_6 = new EffectFilter(CpuEffects.RAYS, "-6", RaysCpu.EXTRAS);
    /** The same for a seventh light of a frame. */
    public static final EffectFilter RAYS_7 = new EffectFilter(CpuEffects.RAYS, "-7", RaysCpu.EXTRAS);
    /** The same for an eighth light of a frame. */
    public static final EffectFilter RAYS_8 = new EffectFilter(CpuEffects.RAYS, "-8", RaysCpu.EXTRAS);
    /** The flame of a candle, which dances, and its light. */
    public static final EffectFilter CANDLE = new EffectFilter(CpuEffects.CANDLE, CandleCpu.EXTRAS);
    /** The dust that falls from a door shut for long, as it opens. */
    public static final EffectFilter FALL = new EffectFilter(CpuEffects.FALL, FallCpu.EXTRAS);
    /** The haze of a hall, which drifts and passes by as the view moves forward. */
    public static final EffectFilter HAZE = new EffectFilter(CpuEffects.HAZE, HazeCpu.EXTRAS);
    /** The dust floating in a hall, which passes by as the view moves forward. */
    public static final EffectFilter DUST = new EffectFilter(CpuEffects.DUST, DustCpu.EXTRAS);
    /** The wind of a beat of wings. */
    public static final EffectFilter WIND = new EffectFilter(CpuEffects.WIND, WindCpu.EXTRAS);
    /** The dust a beat of wings raises from the ground. */
    public static final EffectFilter BLOWN = new EffectFilter(CpuEffects.BLOWN, BlownCpu.EXTRAS);
    /** The breaths of wind of a flight. */
    public static final EffectFilter BREEZE = new EffectFilter(CpuEffects.BREEZE, BreezeCpu.EXTRAS);

    /** Namespace of the filters of the game. */
    private static final String NAMESPACE = "lionheart:";
    /** Folder of the fragment shaders. */
    private static final String FOLDER = "cinematics/effects/";
    /** Extension of a fragment shader. */
    private static final String EXTENSION = ".frag";
    /** The effects. */
    private static final List<EffectFilter> ALL = List.of(RIM,
                                                          RAYS,
                                                          RAYS_2,
                                                          RAYS_3,
                                                          RAYS_4,
                                                          RAYS_5,
                                                          RAYS_6,
                                                          RAYS_7,
                                                          RAYS_8,
                                                          FALL,
                                                          CANDLE,
                                                          HAZE,
                                                          DUST,
                                                          WIND,
                                                          BLOWN,
                                                          BREEZE);
    /** The rays, one effect for each light a frame can show. */
    private static final List<EffectFilter> LIGHTS = List.of(RAYS,
                                                             RAYS_2,
                                                             RAYS_3,
                                                             RAYS_4,
                                                             RAYS_5,
                                                             RAYS_6,
                                                             RAYS_7,
                                                             RAYS_8);

    /** The identifier of the filter. */
    private final OutputFilter filter;
    /** The fragment shader. */
    private final ResourceKey shader;
    /** The parameters of the effect, after those of every effect. */
    private final List<FilterParameter> extras;
    /** The parameters. */
    private final List<FilterParameter> parameters;
    /** The name of the effect. */
    private final String name;

    /**
     * Create an effect.
     * 
     * @param name The name: of the filter in the namespace of the game, of the shader in its folder, of the CPU
     *            version ({@link CpuEffects}).
     * @param extras The parameters of the effect, after those of every effect.
     */
    private EffectFilter(String name, List<FilterParameter> extras)
    {
        this(name, "", extras);
    }

    /**
     * Create one more effect of a name, with its own values on the renderer: a frame shows it beside the first.
     * 
     * @param name The name: of the shader in its folder, of the CPU version ({@link CpuEffects}).
     * @param suffix The end of the name of the filter after the name, empty for the first effect of the name.
     * @param extras The parameters of the effect, after those of every effect.
     */
    private EffectFilter(String name, String suffix, List<FilterParameter> extras)
    {
        super();

        filter = new OutputFilter(NAMESPACE + name + suffix, FilterKind.POST);
        shader = new ResourceKey(FOLDER + name + EXTENSION);
        this.extras = extras;
        final List<FilterParameter> all = new ArrayList<>(List.of(ORIGIN_X, ORIGIN_Y, CLOCK, STRENGTH));
        all.addAll(extras);
        parameters = List.copyOf(all);
        this.name = name;
    }

    /**
     * Get the effects.
     * 
     * @return The effects.
     */
    static List<EffectFilter> all()
    {
        return ALL;
    }

    /**
     * Get the effects of the rays: a frame shows one light with each.
     * 
     * @return The effects, the first one first.
     */
    public static List<EffectFilter> lights()
    {
        return LIGHTS;
    }

    /**
     * Register the effects on a renderer, once, before the first frame that shows one. The renderer reads the shaders
     * from its resources then, if it draws on the GPU.
     * 
     * @param renderer The renderer.
     * @throws IllegalArgumentException If the renderer already has them.
     */
    public static void register(RenderBackend renderer)
    {
        for (final EffectFilter effect : ALL)
        {
            renderer.register(effect);
        }
    }

    /**
     * Get the parameters of the effect.
     * 
     * @return The parameters, after those of every effect, in the order of the values of an effect of a shot.
     */
    public List<FilterParameter> getExtras()
    {
        return extras;
    }

    @Override
    public OutputFilter getFilter()
    {
        return filter;
    }

    @Override
    public ResourceKey getFragmentShader()
    {
        return shader;
    }

    @Override
    public List<FilterParameter> getParameters()
    {
        return parameters;
    }

    @Override
    public CpuFilter getCpuFilter()
    {
        return CpuEffects.create(name);
    }

    @Override
    public String toString()
    {
        return filter.id();
    }
}
