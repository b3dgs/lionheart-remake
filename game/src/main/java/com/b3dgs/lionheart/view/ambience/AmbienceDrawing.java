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

// CHECKSTYLE OFF: ClassDataAbstractionCoupling
/**
 * The ambience of a theme ({@link ThemeAmbience}, docs/remake/themes.md, "Ambience") in the view of a player: an effect
 * of its kind in the {@link Air} of the view, whose wind and strength come and go with the gusts of the theme. It moves
 * in the step, from a seeded source of the drawing ({@link #SEED}) that the play never reads. What it is drawn with is
 * given to the renderer in its first steps, one piece a step; nothing is created later by a step nor a picture.
 */
public final class AmbienceDrawing implements AutoCloseable
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Seed of the random source of the ambience, a source of the drawing (game.md, "Rules of the code"). */
    static final long SEED = 0xF1A_4E5L;
    /** Shortest time between a gust and a calm, seconds. */
    private static final double SHORTEST = 4.0;
    /** Longest time between a gust and a calm, seconds. */
    private static final double LONGEST = 11.0;

    /** Part of the breaths of the wind that go by behind the tiles. */
    private static final double WIND_BEHIND = 0.5;

    /** The ambience of the theme. */
    private final ThemeAmbience theme;
    /** The air of the view. */
    private final Air air;
    /** The gusts, {@code null} for a steady ambience. */
    private final Swell gusts;
    /** What moves and draws the kind. */
    private final AmbienceEffect effect;
    /** {@code true} once the effect has all its pieces and moved. */
    private boolean started;

    /**
     * Create the ambience of a view, nothing in it before the first step.
     * 
     * @param theme The ambience of the theme.
     * @param setup What it is drawn from.
     */
    public AmbienceDrawing(ThemeAmbience theme, AmbienceSetup setup)
    {
        super();

        this.theme = theme;
        air = new Air(setup);
        final RandomSource random = new RandomSource(SEED);
        effect = switch (theme.kind())
        {
            case SNOW -> new ParticleDrawing(theme, setup, random);
            case LEAVES -> new LeafDrawing(theme, setup, random);
            case FOG -> new FogDrawing(theme, setup, random);
            case DUST, SAND -> new DustDrawing(theme, setup, random);
            case RAIN -> new RainDrawing(theme, setup, random);
            case DROPS -> new DropDrawing(theme, setup, random);
            case WISPS, FIREFLIES, EMBERS -> createLights(theme, setup, random);
            case WIND -> new WindDrawing(theme, theme.density(), WIND_BEHIND, setup, random);
        };
        gusts = theme.gusts() > 0.0 ? new Swell(new RandomSource(SEED + 1L), SHORTEST, LONGEST) : null;
    }

    /**
     * Create the effect of a kind that has lights of its own.
     * 
     * @param theme The ambience of the theme.
     * @param setup What it is drawn from.
     * @param random The source of the ambience.
     * @return The effect.
     */
    private static AmbienceEffect createLights(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        return switch (theme.kind())
        {
            case FIREFLIES -> new FireflyDrawing(theme, setup, random);
            case EMBERS -> new EmberDrawing(theme, setup, random);
            default -> new WispDrawing(theme, setup, random);
        };
    }

    /**
     * Tell if this goes on in a stage: the same ambience there.
     * 
     * @param other The ambience of the theme of the stage, {@code null} for none.
     * @return {@code true} if it is.
     */
    public boolean isSame(ThemeAmbience other)
    {
        return theme.equals(other);
    }

    /**
     * Go on over the tiles of another stage, as if the camera had not moved.
     * 
     * @param setup What the ambience is drawn from there.
     */
    public void enter(AmbienceSetup setup)
    {
        air.enter(setup);
        air.setPart(1.0);
    }

    /**
     * Set the part of the ambience shown while the colours slide to or from another theme.
     * 
     * @param part The part, from 0 to 1.
     */
    public void setPart(double part)
    {
        air.setPart(part);
    }

    /**
     * Make all its pieces, before it is shown: else each of the first steps makes one.
     */
    public void prepare()
    {
        boolean making = true;
        while (making)
        {
            making = effect.makeNext();
        }
    }

    /**
     * Move the ambience by one step in what the view shows at its end.
     * 
     * @param view The view.
     * @param water The line of the top of the waves, pixels of the level from its bottom, y upwards;
     *            {@link Double#NEGATIVE_INFINITY} without water.
     */
    public void step(AmbienceView view, double water)
    {
        air.follow(view, water);
        double now = 1.0;
        if (gusts != null)
        {
            gusts.step();
            now = gusts.get();
        }
        final double calm = 1.0 - theme.gusts();
        air.blow(theme.wind() * (calm + 2.0 * theme.gusts() * now), calm + theme.gusts() * now);
        started = started || !effect.makeNext();
        if (started)
        {
            effect.step(air);
        }
    }

    /**
     * Tell what the last step did that is heard: the lightnings and the drops. Nothing while none of it is shown.
     * 
     * @param ear Hears it.
     */
    public void tell(AmbienceEar ear)
    {
        if (started && air.getPart() > 0.0)
        {
            effect.tell(air, ear);
        }
    }

    /**
     * Draw the ambience, after the scene: each part goes to its layer.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param view The view.
     * @param alpha The part of the step drawn, from 0 to 1.
     * @param palette The line palette of the tiles of the view: everything is drawn with it.
     */
    public void render(CommandBuffer commands, AmbienceView view, double alpha, int palette)
    {
        if (started)
        {
            air.show(view, alpha, palette);
            effect.render(commands, air);
        }
    }

    /**
     * Get the light that the ambience throws on the scene, a lightning, to be mixed in the colours of its lines before
     * they are given to the renderer.
     * 
     * @param alpha The part of the step drawn, from 0 to 1.
     * @return The part of the light in the colours, from 0, none, to {@value Lightning#BRIGHTEST}.
     */
    public double getFlash(double alpha)
    {
        return started ? effect.getFlash(alpha) * air.getPart() : 0.0;
    }

    /**
     * Get the register of the light: the lightest one of the ambience.
     * 
     * @return The register of the palette of the tiles.
     */
    public int getFlashRegister()
    {
        return theme.getRegister(0, 1);
    }

    /**
     * Get the releases of what the renderer was given and of what it will be, one handle each.
     * 
     * @return The releases, to run on the runtime thread in place of {@link #close()}.
     */
    public List<Runnable> getReleases()
    {
        return effect.getReleases();
    }

    @Override
    public void close()
    {
        getReleases().forEach(Runnable::run);
    }
}
