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

import java.util.List;
import java.util.Objects;

import com.b3dgs.lionengine.graphics.Argb;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeGround;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLayers;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.ambience.AmbienceDrawing;
import com.b3dgs.lionheart.view.ambience.AmbienceEar;
import com.b3dgs.lionheart.view.ambience.AmbienceSetup;
import com.b3dgs.lionheart.view.ambience.Places;

// CHECKSTYLE OFF: ClassDataAbstractionCoupling
/**
 * What a theme draws in a {@link StagePicture}, apart from the tiles and the surface of the water, which are those of
 * the stage: the colours of each line ({@link Copper}) in the tints of the theme, the light, the layers, the 2.5D
 * ground and the ambience. A picture has one, and a second one while its colours slide to or from another theme
 * ({@link ThemeSlide}).
 */
final class ThemeScenery
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The part of a light in the colours of the tiles, of the objects and under the water: less than in the sky. */
    private static final double FLASH_NEAR = 0.5;

    /** The theme. */
    private final ThemeParts parts;
    /** The view. */
    private final PlayerView view;
    /** {@code true} with the flicker of the option "Original game". */
    private final boolean flicker;
    /** The store of the textures. */
    private final TextureStore textures;
    /** What the renderer was given. */
    private final StageTextures given;
    /** The lines of the picture. */
    private final Copper copper;
    /** The tints by group of the lines. */
    private final LineTints tints;
    /** The counters of the layers. */
    private final LayerCounters counters;
    /** The alternation of the sky. */
    private final SkyAlternation alternation;
    /** The drawing of the layers. */
    private final LayerDrawing layers;
    /** The drawing of the ground, {@code null} if none. */
    private final GroundDrawing ground;
    /** The drawing of the light, {@code null} if none. */
    private final LightDrawing light;
    /** What the ambience is drawn from. */
    private final AmbienceSetup air;
    /** The ambience, {@code null} if none. */
    private AmbienceDrawing ambience;
    /** {@code true} while the ambience is the one of the stage left, shown whole during the slide of the colours. */
    private boolean ambienceKept;
    /** Line palette of the sky. */
    private final int skyPalette;
    /** Line palette of the tiles. */
    private final int foregroundPalette;
    /** Line palette of the objects. */
    private final int objectsPalette;
    /** Line palette of the second playfield. */
    private final int backgroundPalette;
    /** Line palette of the waves, 0 without water. */
    private final int wavesPalette;
    /** Colours of the waves of the theme by line of the frame, empty without water. */
    private final int[] waves;
    /** {@code true} while the colours of the waves are not those the renderer has. */
    private boolean wavesChanged;

    /**
     * Create the scenery of a theme.
     * 
     * @param setup What the picture is drawn from.
     * @param view The view of the player.
     * @param options The options of the picture.
     * @param textures The texture store of the renderer.
     * @param given What the renderer was given for the theme.
     */
    ThemeScenery(PictureSetup setup,
                 PlayerView view,
                 PictureOptions options,
                 TextureStore textures,
                 StageTextures given)
    {
        super();

        parts = setup.parts();
        this.view = view;
        flicker = options.flicker();
        this.textures = textures;
        this.given = given;
        final int size = setup.map().getTileWidth();
        copper = new Copper(parts,
                            setup.map().getWidth() * size,
                            setup.map().getHeight() * setup.map().getTileHeight(),
                            view.getFarthest().width(),
                            view.getFarthest().height(),
                            setup.heroLine());
        tints = new LineTints(parts.groups(), given);
        counters = new LayerCounters(parts.layers());
        alternation = new SkyAlternation(parts.sky().interlace());
        skyPalette = given.getSkyPalette();
        foregroundPalette = given.getForegroundPalette();
        objectsPalette = given.getObjectsPalette();
        backgroundPalette = given.getBackgroundPalette();
        wavesPalette = given.getWavesPalette();
        waves = given.getWavesTable().clone();
        layers = new LayerDrawing(parts.layers(), view, copper, counters, given.getLayers(), backgroundPalette);
        ground = given.getGround() == null ? null
                                           : new GroundDrawing(parts,
                                                               given.getGround(),
                                                               view,
                                                               copper,
                                                               backgroundPalette,
                                                               options.groundContinued());
        light = parts.light() == null ? null : new LightDrawing(parts, given, view, copper, textures);
        final boolean ambient = parts.ambience() != null && options.ambience();
        air = new AmbienceSetup(textures,
                                view.getLargestDrawn().width(),
                                view.getLargestDrawn().height(),
                                setup.map(),
                                ambient ? Places.of(parts.ambience(), setup.map()) : Places.NONE,
                                StagePicture.LAYER_BACKGROUND,
                                StagePicture.LAYER_TILES,
                                StagePicture.LAYER_AMBIENCE,
                                StagePicture.LAYER_AMBIENCE);
        ambience = ambient ? new AmbienceDrawing(parts.ambience(), air) : null;
    }

    /**
     * Move the counters of the layers, the alternation of the sky and the ambience by one step.
     * 
     * @param surface The line of the top of the waves, pixels of the level from its bottom, y upwards;
     *            {@link Double#NEGATIVE_INFINITY} without water.
     */
    void step(double surface)
    {
        counters.step();
        alternation.step();
        if (ambience != null)
        {
            ambience.step(view, surface);
        }
    }

    /**
     * Tell what the ambience did in the last step that is heard.
     * 
     * @param ear Hears it.
     */
    void tellAmbience(AmbienceEar ear)
    {
        if (ambience != null)
        {
            ambience.tell(ear);
        }
    }

    /**
     * Set the part of the ambience of the theme that is shown. One that goes on from the stage left stays whole.
     * 
     * @param part The part, from 0 to 1.
     */
    void setAmbience(double part)
    {
        if (part >= 1.0)
        {
            ambienceKept = false;
        }
        if (ambience != null && !ambienceKept)
        {
            ambience.setPart(part);
        }
    }

    /**
     * Compute the lines of a frame ({@link Copper#compute}).
     * 
     * @param left The left of the view, in pixels of the map.
     * @param top The top of the view, in pixels of the map.
     * @param camera The camera of the view.
     * @param water The level of the water, {@code null} if none.
     */
    void compute(int left, int top, StageCamera camera, WaterLevel water)
    {
        copper.compute(left,
                       top,
                       camera.getOriginX(view),
                       camera.getOriginY(view),
                       alternation.getShown(flicker),
                       counters,
                       water);
    }

    /**
     * Compute the lines of a frame of another scenery, drawn in the same view.
     * 
     * @param shown The other scenery, its lines computed.
     * @param columns The columns of the map of this one right of the map shown.
     * @param lines The lines of the map of this one below the top of the map shown.
     */
    void follow(ThemeScenery shown, int columns, int lines)
    {
        copper.follow(shown.copper, columns, lines, alternation.getShown(flicker), counters);
    }

    /**
     * Write the colours of the lines computed in the tables of the palettes, in the tints of the theme.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     */
    void fill(int frameLine)
    {
        copper.copyTo(frameLine, given.getSkyTable(), given.getForegroundTable(), given.getBackgroundTable());
        tints.apply(frameLine, copper.getWaterLine(), view.getHeight());
    }

    /**
     * Slide the colours of the lines of the sky, the tiles and the objects to those of another scenery, written for the
     * same frame.
     * 
     * @param other The other scenery.
     * @param frameLine The line of the frame of the first line of the view.
     * @param part The part of the other one, from 0 to 1.
     */
    void mix(ThemeScenery other, int frameLine, double part)
    {
        final int end = frameLine + view.getHeight();
        final int first = frameLine * Copper.FOREGROUND_COLORS;
        final int last = end * Copper.FOREGROUND_COLORS;
        ThemeColor.mix(given.getSkyTable(), other.given.getSkyTable(), frameLine, end, part);
        if (given.getObjectsTable() != given.getForegroundTable())
        {
            ThemeColor.mix(given.getObjectsTable(), other.given.getObjectsTable(), first, last, part);
        }
        ThemeColor.mix(given.getForegroundTable(), other.given.getForegroundTable(), first, last, part);
    }

    /**
     * Slide the colours of the lines of the layers and of the ground to those of another scenery with the same
     * pictures, written for the same frame.
     * 
     * @param other The other scenery.
     * @param frameLine The line of the frame of the first line of the view.
     * @param part The part of the other one, from 0 to 1.
     */
    void mixPlayfield(ThemeScenery other, int frameLine, double part)
    {
        ThemeColor.mix(given.getBackgroundTable(),
                       other.given.getBackgroundTable(),
                       frameLine * Copper.BACKGROUND_COLORS,
                       (frameLine + view.getHeight()) * Copper.BACKGROUND_COLORS,
                       part);
    }

    /**
     * Slide the colours of the waves to those of another scenery, if both have water, else keep those of the theme.
     * 
     * @param other The other scenery.
     * @param part The part of the other one, from 0 to 1.
     */
    void mixWaves(ThemeScenery other, double part)
    {
        if (waves.length > 0 && waves.length == other.waves.length)
        {
            System.arraycopy(waves, 0, given.getWavesTable(), 0, waves.length);
            ThemeColor.mix(given.getWavesTable(), other.waves, 0, waves.length, part);
            wavesChanged = true;
        }
    }

    /**
     * Get the light that the ambience throws on the scene, a lightning.
     * 
     * @param alpha The part of the step drawn, from 0 to 1.
     * @return The part of the light in the colours, 0 for none.
     */
    double getFlash(double alpha)
    {
        return ambience == null ? 0.0 : ambience.getFlash(alpha);
    }

    /**
     * Lighten the colours of the lines written, before they are given to the renderer: each one goes to the colour of
     * the light on its line, a register of the tiles, the sky and the second playfield over the water more than the
     * rest.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     * @param lit The scenery whose ambience throws the light.
     * @param part The part of the light, from 0 to 1.
     */
    void flash(int frameLine, ThemeScenery lit, double part)
    {
        final AmbienceDrawing thrower = lit.ambience;
        if (thrower == null)
        {
            // No light without an ambience
            return;
        }
        final int register = thrower.getFlashRegister() - 1;
        final int[] tiles = given.getForegroundTable();
        final int[] objects = given.getObjectsTable();
        final double near = part * FLASH_NEAR;
        for (int line = frameLine; line < frameLine + view.getHeight(); line++)
        {
            final int first = line * Copper.FOREGROUND_COLORS;
            final int color = tiles[first + register];
            final double far = line - frameLine < copper.getWaterLine() ? part : near;
            lighten(given.getSkyTable(), line, 1, color, far);
            lighten(given.getBackgroundTable(), line * Copper.BACKGROUND_COLORS, Copper.BACKGROUND_COLORS, color, far);
            lighten(tiles, first, Copper.FOREGROUND_COLORS, color, near);
            if (objects != tiles)
            {
                lighten(objects, first, Copper.FOREGROUND_COLORS, color, near);
            }
        }
    }

    /**
     * Bring colours nearer to a light.
     * 
     * @param colors The colours, changed.
     * @param first The first one.
     * @param count Their number.
     * @param light The colour of the light.
     * @param part The part of the light, from 0 to 1.
     */
    private static void lighten(int[] colors, int first, int count, int light, double part)
    {
        for (int i = first; i < first + count; i++)
        {
            colors[i] = Argb.mix(colors[i], light, part);
        }
    }

    /**
     * Give the renderer the colours of the lines written.
     */
    void update()
    {
        textures.update(skyPalette);
        textures.update(foregroundPalette);
        if (objectsPalette != foregroundPalette)
        {
            textures.update(objectsPalette);
        }
        updatePlayfield();
        if (wavesChanged)
        {
            textures.update(wavesPalette);
            wavesChanged = false;
        }
    }

    /**
     * Give the renderer the colours of the lines of the layers and of the ground.
     */
    void updatePlayfield()
    {
        textures.update(backgroundPalette);
    }

    /**
     * Draw the light, if any, in the colours of the theme.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     * @param opacity The opacity.
     */
    void renderLight(CommandBuffer commands, int frameLine, float opacity)
    {
        if (light != null)
        {
            light.fill(frameLine, alternation.getShown(flicker));
            light.render(commands, opacity);
        }
    }

    /**
     * Draw the light, its colours slid to those of another scenery with the same light.
     * 
     * @param commands The buffer.
     * @param frameLine The line of the frame of the first line of the view.
     * @param other The other scenery.
     * @param part The part of the other one, from 0 to 1.
     */
    void renderLight(CommandBuffer commands, int frameLine, ThemeScenery other, double part)
    {
        if (light != null)
        {
            light.fill(frameLine, alternation.getShown(flicker));
            other.light.fill(frameLine, other.alternation.getShown(flicker));
            light.mix(other.light, frameLine, part);
            light.render(commands, 1.0F);
        }
    }

    /**
     * Draw the layers and the ground.
     * 
     * @param commands The buffer.
     * @param end The line of the view where the second playfield stops.
     * @param opacity The opacity.
     */
    void renderPlayfield(CommandBuffer commands, int end, float opacity)
    {
        layers.render(commands, end, opacity);
        if (ground != null)
        {
            ground.render(commands, end, opacity);
        }
    }

    /**
     * Draw the ambience, if any, once the colours of the lines are written.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param alpha The part of the step drawn, from 0 to 1.
     * @param palette The line palette of the tiles drawn: those of the stage, their colours mixed in a slide.
     */
    void renderAmbience(CommandBuffer commands, double alpha, int palette)
    {
        if (ambience != null)
        {
            ambience.render(commands, view, alpha, palette);
        }
    }

    /**
     * Tell if the layers and the ground of another scenery are the same but their colours: the same pictures, at the
     * same places at every step.
     * 
     * @param other The other scenery.
     * @return {@code true} if they are.
     */
    boolean hasSamePlayfield(ThemeScenery other)
    {
        return given.hasSameScenery(other.given)
               && arePlaced(parts.layers(), other.parts.layers())
               && isPlaced(parts.ground(), other.parts.ground());
    }

    /**
     * Tell if layers have the same places, as many as the others.
     * 
     * @param layers The layers, {@code null} for none.
     * @param others The others, {@code null} for none.
     * @return {@code true} if they have.
     */
    private static boolean arePlaced(ThemeLayers layers, ThemeLayers others)
    {
        if (layers == null || others == null)
        {
            return layers == null && others == null;
        }
        final List<ThemeLayer> list = layers.list();
        boolean same = layers.counter() == others.counter()
                       && Objects.equals(layers.horizon(), others.horizon())
                       && list.size() == others.list().size();
        for (int i = 0; same && i < list.size(); i++)
        {
            same = list.get(i).isPlacedAs(others.list().get(i));
        }
        return same;
    }

    /**
     * Tell if a ground has the same place as another one.
     * 
     * @param ground The ground, {@code null} for none.
     * @param other The other one, {@code null} for none.
     * @return {@code true} if it has.
     */
    private static boolean isPlaced(ThemeGround ground, ThemeGround other)
    {
        return ground == null ? other == null : other != null && ground.isPlacedAs(other);
    }

    /**
     * Tell if the light of another scenery is the same but its colours: the same picture, at the same place.
     * 
     * @param other The other scenery.
     * @return {@code true} if it is, or if none has a light.
     */
    boolean hasSameLight(ThemeScenery other)
    {
        final ThemeLight first = parts.light();
        final ThemeLight second = other.parts.light();
        if (first == null || second == null)
        {
            return first == second;
        }
        return given.hasSameLight(other.given)
               && first.x() == second.x()
               && first.line() == second.line()
               && first.sources().length == second.sources().length;
    }

    /**
     * Tell if the theme has an ambience.
     * 
     * @return {@code true} if it has.
     */
    boolean hasAmbience()
    {
        return ambience != null;
    }

    /**
     * Take the ambience out of the scenery, to go on in another one.
     * 
     * @return The ambience, {@code null} if none.
     */
    AmbienceDrawing takeAmbience()
    {
        final AmbienceDrawing taken = ambience;
        ambience = null;
        return taken;
    }

    /**
     * Make the ambience before it is shown, if there is one.
     */
    void prepareAmbience()
    {
        if (ambience != null)
        {
            ambience.prepare();
        }
    }

    /**
     * Go on with the ambience of the picture before if it is the one of the theme, in place of a new one.
     * 
     * @param before The ambience, {@code null} for none.
     * @return {@code true} if it goes on here, {@code false} if it is left as it was.
     */
    boolean keepAmbience(AmbienceDrawing before)
    {
        if (before == null || ambience == null || !before.isSame(parts.ambience()))
        {
            return false;
        }
        ambience.close();
        ambience = before;
        ambience.enter(air);
        return true;
    }

    /**
     * Go on with the ambience of the stage left if it is the one of the theme, during the slide of the colours; else it
     * stays there, to go away with them, over the tiles of this stage: those of the stage left are closed.
     * 
     * @param left The scenery of the stage left.
     */
    void keepAmbience(ThemeScenery left)
    {
        if (keepAmbience(left.ambience))
        {
            left.ambience = null;
            ambienceKept = true;
        }
        else if (left.ambience != null)
        {
            left.ambience.enter(air);
        }
    }

    /**
     * Get the lines.
     * 
     * @return The lines, as computed by the last frame.
     */
    Copper getCopper()
    {
        return copper;
    }

    /**
     * Get the counters of the layers.
     * 
     * @return The counters.
     */
    LayerCounters getCounters()
    {
        return counters;
    }

    /**
     * Get the alternation of the sky.
     * 
     * @return The alternation.
     */
    SkyAlternation getAlternation()
    {
        return alternation;
    }

    /**
     * Get the drawing of the layers.
     * 
     * @return The drawing.
     */
    LayerDrawing getLayers()
    {
        return layers;
    }

    /**
     * Take the releases of what the renderer was given, one handle each, those of the pieces the ambience still has to
     * give too: it can still be drawn until they are run.
     * 
     * @return The releases, to run on the runtime thread.
     */
    List<Runnable> takeReleases()
    {
        final List<Runnable> releases = given.takeReleases(textures);
        if (ambience != null)
        {
            releases.addAll(ambience.getReleases());
        }
        return releases;
    }
}
