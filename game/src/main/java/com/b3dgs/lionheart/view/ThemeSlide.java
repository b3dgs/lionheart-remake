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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.view.ambience.AmbienceEar;

/**
 * The colours of a {@link StagePicture} between its theme and another one (requirement T4, docs/remake/themes.md,
 * "Slide between two themes"). The colours of each line are mixed: sky, tiles, objects, waves, and the layers, the
 * ground and the light when both themes have the same pictures at the same places, the colours of their palettes
 * apart. Pictures that differ are both drawn in their own colours, each at the opacity of its part. The particles of
 * each theme come and go with their density. The steps go on in the step ({@link #step(double)}), the drawing only
 * reads them and creates nothing.
 */
final class ThemeSlide
{
    /** The scenery of the picture. */
    private final ThemeScenery own;
    /** The scenery of the other theme. */
    private final ThemeScenery other;
    /** Columns of the map of the other scenery right of the map shown. */
    private final int columns;
    /** Lines of the map of the other scenery below the top of the map shown. */
    private final int lines;
    /** {@code true} if the layers and the ground differ by their colours only. */
    private final boolean samePlayfield;
    /** {@code true} if the light differs by its colours only. */
    private final boolean sameLight;
    /** The steps. */
    private final SlideSteps steps;
    /** The theme the colours go to: {@code true} for the other one. */
    private boolean wanted;

    /**
     * Create the slide, at one of the themes.
     * 
     * @param own The scenery of the picture.
     * @param other The scenery of the other theme.
     * @param columns The columns of the map of the other scenery right of the map shown, 0 for the same map.
     * @param lines The lines of the map of the other scenery below the top of the map shown, 0 for the same map.
     * @param started {@code true} to start at the other theme.
     */
    ThemeSlide(ThemeScenery own, ThemeScenery other, int columns, int lines, boolean started)
    {
        super();

        this.own = own;
        this.other = other;
        this.columns = columns;
        this.lines = lines;
        samePlayfield = own.hasSamePlayfield(other);
        sameLight = own.hasSameLight(other);
        steps = new SlideSteps(started);
        change();
    }

    /**
     * Set the theme the colours go to from the next step on.
     * 
     * @param theme {@code true} for the other one, {@code false} for the one of the picture.
     */
    void setWanted(boolean theme)
    {
        wanted = theme;
    }

    /**
     * Go one step towards the theme wanted.
     * 
     * @param surface The line of the top of the waves, pixels of the level from its bottom, y upwards;
     *            {@link Double#NEGATIVE_INFINITY} without water.
     */
    void step(double surface)
    {
        final double part = steps.getPart();
        steps.step(wanted);
        if (Double.compare(part, steps.getPart()) != 0)
        {
            change();
        }
        other.step(surface);
    }

    /**
     * Tell what the ambience of the other theme did in the last step that is heard.
     * 
     * @param ear Hears it.
     */
    void tellAmbience(AmbienceEar ear)
    {
        other.tellAmbience(ear);
    }

    /**
     * Go to the theme wanted at once.
     */
    void settle()
    {
        steps.settle(wanted);
        change();
    }

    /**
     * Follow a change of the part of the other theme: the waves and the ambience.
     */
    private void change()
    {
        own.mixWaves(other, steps.getPart());
        own.setAmbience(1.0 - steps.getPart());
        other.setAmbience(steps.getPart());
    }

    /**
     * Get the part of the other theme in the colours.
     * 
     * @return The part, from 0 to 1.
     */
    double getPart()
    {
        return steps.getPart();
    }

    /**
     * Tell if the slide draws a picture of the other theme, and not its colours alone.
     * 
     * @return {@code true} if what the renderer was given for the other theme must be kept until the end.
     */
    boolean isDrawn()
    {
        return !samePlayfield || !sameLight || other.hasAmbience();
    }

    /**
     * Tell if the other theme is seen.
     * 
     * @return {@code false} if the colours are those of the picture alone.
     */
    private boolean isShown()
    {
        return steps.getPart() > 0.0;
    }

    /**
     * Slide the colours of the lines written for the frame, before they are given to the renderer.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     */
    void fill(int frameLine)
    {
        if (isShown())
        {
            other.follow(own, columns, lines);
            other.fill(frameLine);
            own.mix(other, frameLine, steps.getPart());
            if (samePlayfield)
            {
                own.mixPlayfield(other, frameLine, steps.getPart());
            }
            else
            {
                other.updatePlayfield();
            }
        }
    }

    /**
     * Lighten the colours of the lines by the lightning of one of the themes, before they are given to the renderer.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     * @param alpha The part of the step drawn, from 0 to 1.
     */
    void flash(int frameLine, double alpha)
    {
        final double first = own.getFlash(alpha);
        final double second = other.getFlash(alpha);
        final ThemeScenery lit = second > first ? other : own;
        final double part = Math.max(first, second);
        if (part > 0.0)
        {
            own.flash(frameLine, lit, part);
            if (isShown() && !samePlayfield)
            {
                other.flash(frameLine, lit, part);
                other.updatePlayfield();
            }
        }
    }

    /**
     * Draw the light of both themes.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     */
    void renderLight(CommandBuffer commands, int frameLine)
    {
        if (isShown() && sameLight)
        {
            own.renderLight(commands, frameLine, other, steps.getPart());
        }
        else
        {
            if (isShown())
            {
                other.renderLight(commands, frameLine, (float) steps.getPart());
            }
            if (steps.getPart() < 1.0)
            {
                own.renderLight(commands, frameLine, (float) (1.0 - steps.getPart()));
            }
        }
    }

    /**
     * Draw the layers and the ground of both themes, once if they differ by their colours only.
     * 
     * @param commands The buffer.
     * @param end The line of the view where the second playfield stops.
     */
    void renderPlayfield(CommandBuffer commands, int end)
    {
        if (samePlayfield || !isShown())
        {
            own.renderPlayfield(commands, end, 1.0F);
        }
        else
        {
            other.renderPlayfield(commands, end, (float) steps.getPart());
            if (steps.getPart() < 1.0)
            {
                own.renderPlayfield(commands, end, (float) (1.0 - steps.getPart()));
            }
        }
    }

    /**
     * Draw the ambience of the other theme, in the colours of the tiles as they are now.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param alpha The part of the step drawn, from 0 to 1.
     * @param palette The line palette of the tiles of the picture, their colours mixed.
     */
    void renderAmbience(CommandBuffer commands, double alpha, int palette)
    {
        other.renderAmbience(commands, alpha, palette);
    }

    /**
     * Switch the alternation of the sky of the other theme, as the one of the picture.
     */
    void toggleAlternation()
    {
        other.getAlternation().toggle();
    }
}
