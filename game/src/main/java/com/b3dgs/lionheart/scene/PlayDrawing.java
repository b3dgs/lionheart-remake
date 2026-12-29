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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.composition.view.ViewFrame;
import com.b3dgs.lionengine.composition.view.ViewRenderer;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.view.ActorSprites;
import com.b3dgs.lionheart.view.HeroSprites;
import com.b3dgs.lionheart.view.LayerCounters;
import com.b3dgs.lionheart.view.PictureChange;
import com.b3dgs.lionheart.view.PictureHook;
import com.b3dgs.lionheart.view.PictureSetup;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.SpriteWater;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.WaterWobble;
import com.b3dgs.lionheart.view.ambience.AmbienceDrawing;

/**
 * The drawing of a {@link StagePlay}: the picture of the stage in the view of each player, the actors and the heroes
 * through its hook, the sword trail, the blinking of a pushed hero and the sinking of a drowned one, then the panel of
 * each player at the top of his view. The actors take the colours of the tiles of their lines, the heroes the colours
 * of the water under its surface, and both the wobble of the water (copper.md, "Water"). The first line of the hero is
 * the one of the boss part once switched, and the pictures follow the map of a boss part played in place. It changes
 * nothing of the play; call {@link #close()} at the end.
 */
final class PlayDrawing implements AutoCloseable
{
    /**
     * Steps of the blinking of a pushed hero: hidden when his steps of invulnerability are a multiple of it (hero.md,
     * "Blinking").
     */
    static final int BLINK = 4;
    /**
     * Columns of the guard band of the frame and of the picture drawn beyond the outer edges of the views: the largest
     * shift of the wobble of the water ({@link WaterWobble#MAX_SHIFT}), so the shifted lines bring in real pixels of
     * the picture at the borders, as the Amiga fetched its playfields beyond the window (lionengine ADR-0452).
     */
    static final int GUARD = WaterWobble.MAX_SHIFT;
    /** Least width of the black line between two views side by side, over the columns no view draws. */
    static final int SEPARATION = 2;
    /** Layer of the masks of the guard columns inside the frame: after the line scroll and the particles. */
    static final int LAYER_MASK = StagePicture.LAYER_AMBIENCE + 1;
    /** Colour of the masks: black, the colour outside the window of the play. */
    private static final int MASK_COLOR = 0xFF00_0000;

    /** The play. */
    private final StagePlay play;
    /** The picture of each view. */
    private final List<StagePicture> pictures = new ArrayList<>();
    /** The renderer of each view. */
    private final List<ViewRenderer> renderers = new ArrayList<>();
    /** The colours of the heroes in the water of each view, empty without water. */
    private final List<SpriteWater> waters = new ArrayList<>();
    /** The resources of the game. */
    private final Resources resources;
    /** The images of the scene. */
    private final ImageCache cache;
    /** The sheets of the stage: its tilesets and its actors. */
    private final SheetGroup group;
    /** The texture store of the renderer. */
    private final TextureStore textures;
    /** The height of the logical frame. */
    private final int frameHeight;
    /** The heroes. */
    private final HeroSprites heroes;
    /** The actors, drawn with the colours of the tiles of the map played. */
    private ActorSprites actors;
    /** The map drawn: the version of the stage ({@link StageLevel#getVersion()}). */
    private int version;
    /** The alternation of the sky of the pictures is switched ({@link PlayCheats#isSkySwitched()}). */
    private boolean skySwitched;
    /** The body of the boss of the boss part. */
    private final BossDrawing boss;
    /** The panels. */
    private final PlayPanels panels;
    /** Whether the hero of each player hangs, at the end of the last step. */
    private final boolean[] hanging;
    /** Whether the hero of each player caught or left a rope or a ledge in the last step. */
    private final boolean[] caught;
    /** Whether the hero of each player stands on an object at the end of the last step. */
    private final boolean[] standing;
    /** Whether he stood on one at the end of the step before. */
    private final boolean[] stood;
    /** The offset of the drawing of each hero over the mount of the ride at the end of the last step, pixels. */
    private final int[] offsets;
    /** The one at the end of the step before. */
    private final int[] previousOffsets;
    /** The starts of each view after a death, at the end of the last step. */
    private final int[] starts;
    /** The texture of one black pixel of the masks. */
    private final int mask;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param group The sheets of the scene.
     * @param textures The texture store of the renderer.
     * @param frameHeight The height of the logical frame.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a picture cannot be read.
     */
    PlayDrawing(StagePlay play,
                Resources resources,
                ImageCache cache,
                SheetGroup group,
                TextureStore textures,
                int frameHeight)
    {
        this(play, resources, cache, group, group, textures, frameHeight);
    }

    /**
     * Create the drawing with the sheets of the heroes apart: those of the stage leave with it
     * ({@link #change(PassagePicture, int, int)}).
     * 
     * @param play The play.
     * @param resources The resources of the game.
     * @param cache The images of the scene.
     * @param kept The sheets kept for the whole play: those of the heroes.
     * @param group The sheets of the stage.
     * @param textures The texture store of the renderer.
     * @param frameHeight The height of the logical frame.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a picture cannot be read.
     */
    PlayDrawing(StagePlay play,
                Resources resources,
                ImageCache cache,
                SheetGroup kept,
                SheetGroup group,
                TextureStore textures,
                int frameHeight)
    {
        super();

        this.play = play;
        this.resources = resources;
        this.cache = cache;
        this.group = group;
        this.textures = textures;
        this.frameHeight = frameHeight;
        heroes = new HeroSprites(resources, cache, kept, play.getPlayerCount());
        boss = new BossDrawing(play, resources, cache, group, textures);
        panels = new PlayPanels(play, cache, resources);
        hanging = new boolean[play.getPlayerCount()];
        caught = new boolean[play.getPlayerCount()];
        standing = new boolean[play.getPlayerCount()];
        stood = new boolean[play.getPlayerCount()];
        offsets = new int[play.getPlayerCount()];
        previousOffsets = new int[play.getPlayerCount()];
        starts = new int[play.getViews().getViewCount()];
        for (int player = 0; player < hanging.length; player++)
        {
            hanging[player] = play.getLook(player).hanging;
            offsets[player] = play.getLook(player).mountOffset;
            previousOffsets[player] = offsets[player];
        }
        for (int drawn = 0; drawn < play.getViews().getDrawnCount(); drawn++)
        {
            setGuard(play.getViews().getDrawnView(drawn), drawn, play.getViews().getDrawnCount());
        }
        mask = textures.create(1, 1, new int[]
        {
            MASK_COLOR
        });
        createPictures();
    }

    /**
     * Set the guard columns of a view: {@link #GUARD} at its outer edges, those at the left and the right of the views
     * side by side, none at an edge between two views, which keeps its edge pixel (lionengine ADR-0452).
     * 
     * @param view The view.
     * @param player The player of the view.
     * @param players The number of players.
     */
    static void setGuard(PlayerView view, int player, int players)
    {
        view.setGuard(player == 0 ? GUARD : 0, player == players - 1 ? GUARD : 0);
    }

    /**
     * Get the drawing of the boss.
     * 
     * @return The drawing.
     */
    BossDrawing getBoss()
    {
        return boss;
    }

    /**
     * Create the pictures of the map played, the actors drawn with the colours of its tiles, and the renderer of each
     * view: at the start, and again after the switch to the map of a boss part, which has no other theme.
     */
    private void createPictures()
    {
        final StageLevel stage = play.getStage();
        version = stage.getVersion();
        final ResourceKey tileset = PassageStage.getTileset(stage.getLevel());
        final PictureChange change = version > 0 ? null
                                                 : PictureChange.load(resources, stage.getFile().change());
        final PictureSetup setup = new PictureSetup(PictureSetup.withColours(resources,
                                                                             stage.getParts(),
                                                                             getPartColours(stage)),
                                                    PassageStage.getFolder(stage.getFile().theme()),
                                                    stage.getMap(),
                                                    PictureSetup.getTileRegisters(resources, tileset),
                                                    getHeroLine()).withChange(change);
        actors = new ActorSprites(resources,
                                  cache,
                                  group,
                                  play.getActors(),
                                  StageFile.ROLES,
                                  textures,
                                  setup,
                                  tileset);
        for (int drawn = 0; drawn < play.getViews().getDrawnCount(); drawn++)
        {
            final int player = play.getViews().getDrawnIndex(drawn);
            final PlayerView view = play.getViews().getDrawnView(drawn);
            final StagePicture picture = new StagePicture(setup,
                                                          view,
                                                          play.getCamera(player),
                                                          frameHeight,
                                                          cache,
                                                          textures,
                                                          view.getPictureOptions(),
                                                          WaterLine.get(play.getActors()));
            final SpriteWater water = stage.getParts().water() == null
                                      ? null
                                      : createWater(stage.getParts().water().fade());
            add(view, picture, water);
            picture.followHero(play.getViews().getShownX(player));
            picture.settle();
        }
    }

    /**
     * Create the colours of the heroes in the water of a theme.
     * 
     * @param fade The change of the colours under the surface.
     * @return The colours, one line palette given to the renderer.
     */
    SpriteWater createWater(int fade)
    {
        return heroes.createWater(textures, fade, frameHeight);
    }

    /**
     * Add the picture of a view and its renderer.
     * 
     * @param view The view.
     * @param picture The picture.
     * @param water The colours of the heroes in the water, {@code null} without water.
     */
    private void add(PlayerView view, StagePicture picture, SpriteWater water)
    {
        if (skySwitched)
        {
            picture.toggleAlternation();
        }
        pictures.add(picture);
        if (water != null)
        {
            waters.add(water);
        }
        final PictureHook hook = createHook(view, picture, water);
        renderers.add((buffer, frame) ->
        {
            view.beginFrame();
            picture.getCounters().setPart(frame.getAlpha());
            picture.render(buffer, frame, hook);
            view.endFrame();
        });
    }

    /**
     * Draw the next stage from the next frame on, once the play goes on in it (docs/remake/passage.md, "Change"): the
     * clouds go on where they are, and the colours slide from those of the stage left.
     * 
     * @param next The drawing of the next stage, for the only view.
     * @param columns The columns of the map of the stage left right of the map of the next one.
     * @param lines The lines of the map of the stage left below the top of the map of the next one.
     * @return The releases of the drawing of the stage left, one handle each; those of the pictures the slide draws
     *         come after it ({@link #takeLeft()}).
     */
    List<Runnable> change(PassagePicture next, int columns, int lines)
    {
        final StagePicture left = pictures.get(0);
        final List<Runnable> releases = new ArrayList<>();
        for (final SpriteWater water : waters)
        {
            releases.add(water::close);
        }
        releases.addAll(actors.takeReleases());
        clearPictures();
        version = play.getStage().getVersion();
        actors = next.actors();
        final StagePicture picture = next.picture();
        picture.getCounters().keepFrom(left.getCounters());
        if (picture.getWater() != null)
        {
            picture.getWater().step();
        }
        add(play.getView(0), picture, next.water());
        releases.addAll(0, picture.slideFrom(left, columns, lines));
        return releases;
    }

    /**
     * Take the releases of the pictures of the stage left that the slide of the colours drew, once it is ended.
     * 
     * @return The releases, one handle each, empty if there is none.
     */
    List<Runnable> takeLeft()
    {
        return pictures.get(0).takeLeft();
    }

    /**
     * Get the sheets of the actors loaded.
     * 
     * @return The keys of the sheets.
     */
    Set<ResourceKey> getActorSheets()
    {
        return actors.getLoaded();
    }

    /**
     * Close the pictures, the colours of the water and the actors drawn.
     */
    private void closePictures()
    {
        for (final StagePicture picture : pictures)
        {
            picture.close();
        }
        for (final SpriteWater water : waters)
        {
            water.close();
        }
        actors.close();
        clearPictures();
    }

    /**
     * Forget the pictures of the views.
     */
    private void clearPictures()
    {
        pictures.clear();
        waters.clear();
        renderers.clear();
    }

    /**
     * Get the first line of the hero in the picture: the line of the stage, or of its boss part once switched.
     * 
     * @return The line of the original.
     */
    private int getHeroLine()
    {
        return play.getBossSwitch().getHeroLine(play.getStage().getFile().rules().heroLine());
    }

    /**
     * Get the theme of the colours of the map played after the switch to the map of a boss part: the theme of the boss
     * part (the airship of 5-e after the ride of 5-1: its tiles and its objects in the colours of 5_e,
     * docs/reference/formats/obj.md, "Colours of the pictures").
     * 
     * @param stage The stage.
     * @return The key of the theme file, {@code null} before the switch or without boss part: the colours of the
     *         theme of the stage.
     */
    private ResourceKey getPartColours(StageLevel stage)
    {
        final ResourceKey part = play.getBossSwitch().getBossPart();
        return stage.getVersion() == 0 || part == null ? null : StageFile.load(resources, part).theme();
    }

    /**
     * Create the hook of a view: the actors on their layer with the colours of the tiles, then the heroes of every
     * player on theirs with the colours of the water.
     * 
     * @param view The view.
     * @param picture The picture of the view.
     * @param water The colours of the heroes in the water of the view, {@code null} without water.
     * @return The hook.
     */
    private PictureHook createHook(PlayerView view, StagePicture picture, SpriteWater water)
    {
        return (commands, frame, layer) ->
        {
            if (layer == StagePicture.LAYER_OBJECTS)
            {
                final int bossPalette = actors.updateBoss(view, picture.getObjectsTable());
                boss.render(commands, view, frame.getAlpha(), bossPalette);
                actors.render(commands, frame, view, layer, picture.getObjectsPalette(), bossPalette);
            }
            else if (layer == StagePicture.LAYER_HERO)
            {
                if (water != null)
                {
                    water.update(view.getFrameLine() + picture.getCopper().getWaterLine());
                }
                for (int player = 0; player < play.getPlayerCount(); player++)
                {
                    if (play.isIn(player))
                    {
                        renderMount(commands, frame, view, picture, player);
                        renderHero(commands, frame, view, water, player);
                        renderHead(commands, frame, view, player);
                    }
                }
            }
        };
    }

    /**
     * Draw what is over the head of a hero.
     * 
     * @param commands The buffer of the frame.
     * @param frame The frame of the view.
     * @param view The view.
     * @param player The index of the player.
     */
    private void renderHead(CommandBuffer commands, ViewFrame frame, PlayerView view, int player)
    {
        panels.renderHead(commands,
                          player,
                          getHeroX(view, player, frame.getAlpha()) + view.getGuardLeft(),
                          getHeroFeet(view, player, frame.getAlpha()));
    }

    /**
     * Draw the mount of the ride under the hero of a player, in a stage with a mount (hero.md, "Ride, world 5": the
     * mount follows him; its picture and offset come from the counter of the ride).
     * 
     * @param commands The buffer of the frame.
     * @param frame The frame of the view.
     * @param view The view.
     * @param picture The picture of the stage in the view.
     * @param player The player.
     */
    private void renderMount(CommandBuffer commands, ViewFrame frame, PlayerView view, StagePicture picture, int player)
    {
        if (picture.hasMount())
        {
            final HeroLook look = play.getLook(player);
            final int column = (int) Math.round(getHeroX(view, player, frame.getAlpha()));
            picture.renderMount(commands, column, look.mount, look.getMountHeight());
        }
    }

    /**
     * Draw the hero of a player in a view. Under the surface each of his lines moves with the wobble of its own line,
     * as the tiles, by the line scroll of the picture after his layer ({@link StagePicture}); his lines above the
     * surface do not move (owner play of 1-1, against camera-display.md, "Edge cases": "shifted as a whole").
     * 
     * @param commands The buffer of the view.
     * @param frame The frame of the view.
     * @param view The view.
     * @param water The colours of the heroes in the water of the view, {@code null} without water.
     * @param player The player of the hero.
     */
    private void renderHero(CommandBuffer commands,
                            ViewFrame frame,
                            PlayerView view,
                            SpriteWater water,
                            int player)
    {
        final HeroLook look = play.getLook(player);
        if (look.hidden)
        {
            return;
        }
        final double alpha = frame.getAlpha();
        final double feet = getHeroFeet(view, player, alpha)
                            + Scale.toPixels(look.sink)
                            - boss.getHeroLines(player)
                            + getMountOffset(player, alpha);
        final double x = getHeroX(view, player, alpha) + view.getGuardLeft() + Scale.toPixels(Heroes.PIVOT_X);
        heroes.render(commands,
                      player,
                      x,
                      feet,
                      look.picture,
                      look.right,
                      look.sword,
                      look.trail,
                      getHeroLayer(look),
                      water);
    }

    /**
     * Get the layer of the hero of a player: {@link StagePicture#LAYER_HERO}, in front of the tiles and the objects;
     * swallowed by a plant, the one of the second playfield, drawn after it: behind the tiles and the objects, the
     * plant included, in front of the second playfield or of the sky (camera-display.md, "Layers, from front to
     * back": "hero swallowed by the Mampfer").
     * 
     * @param look The look of the hero.
     * @return The layer of his commands.
     */
    private static int getHeroLayer(HeroLook look)
    {
        return look.swallowed ? StagePicture.LAYER_BACKGROUND : StagePicture.LAYER_HERO;
    }

    /**
     * Get the horizontal place of the middle of the hero of a player in a view: his whole column at the start and at
     * the end of the last step, each against the camera of the same step ({@link PlayerView#getColumnX(int, int,
     * double)}), so the hero the camera follows stays still in the view between two steps; the column of the end of
     * the step alone in the step where he caught or left a rope or a ledge (hero.md, "Display between steps": the
     * jump of about 52 pixels of {@code heroY} is not drawn in between).
     * 
     * @param view The view.
     * @param player The player of the hero.
     * @param alpha The part of a step elapsed since the last step.
     * @return The place in pixels from the left of the view.
     */
    double getHeroX(PlayerView view, int player, double alpha)
    {
        final Transformable place = play.getPlace(player);
        final int column = HeroPlace.getColumn(place.getX());
        final int previous = caught[player] ? column : HeroPlace.getColumn(place.getPreviousX());
        return view.getColumnX(previous, column, alpha);
    }

    /**
     * Get the vertical place of the bottom of the box of the hero of a player in a view, as
     * {@link #getHeroX(PlayerView, int, double)}.
     * 
     * @param view The view.
     * @param player The player of the hero.
     * @param alpha The part of a step elapsed since the last step.
     * @return The place in pixels from the top of the view.
     */
    double getHeroFeet(PlayerView view, int player, double alpha)
    {
        final Transformable place = play.getPlace(player);
        return view.getLineY(getPreviousLine(player), getLine(player, place.getY(), standing[player]), alpha);
    }

    /**
     * Get the line of the bottom of the box of the hero of a player at the start of the last step: the one of its end
     * in the step where he caught or left a rope or a ledge.
     * 
     * @param player The player of the hero.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    private int getPreviousLine(int player)
    {
        final Transformable place = play.getPlace(player);
        return caught[player] ? getLine(player, place.getY(), standing[player])
                              : getLine(player, place.getPreviousY(), stood[player]);
    }

    /**
     * Get the line where the bottom of the box of the hero of a player is drawn.
     * 
     * @param player The player of the hero.
     * @param y The vertical place of the middle of his box, m, y upwards.
     * @param object {@code true} if he stands on an object there.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    private int getLine(int player, double y, boolean object)
    {
        return HeroPlace.getDrawnLine(y, play.getPlace(player).getHeight(), object);
    }

    /**
     * Get the offset of the drawing of the hero of a player over the mount of the ride. On the mount, whose picture and
     * offset change at once with the step, he changes with it; where he rises or falls it goes with his place, from the
     * one of the step before, so that he lands on the mount without a jolt.
     * 
     * @param player The player of the hero.
     * @param alpha The part of a step elapsed since the last step.
     * @return The offset, pixels, y downwards.
     */
    double getMountOffset(int player, double alpha)
    {
        final Transformable place = play.getPlace(player);
        final boolean level = getPreviousLine(player) == getLine(player, place.getY(), standing[player]);
        return level ? offsets[player] : Values.lerp(previousOffsets[player], offsets[player], alpha);
    }

    /**
     * Tell whether a pushed hero is hidden in this step (requirement V6: he blinks by steps). In a stage whose rules
     * say so (6_1 and 6_e: {@code StageRules.blink}) he does not blink on the deck of the airship, and stays invincible
     * for the same steps: the original runs two steps of the hero per picture there, so {@code pushed} falls by 2
     * between two pictures and the multiples of 4 may never be shown (hero-fight.md, "Not established"); the recording
     * of 6_1 of the owner shows its hits without a blink (frames 4778 to 4840 and 8868 to 8994). A hero hit on his
     * dragon ({@code HeroSteed.isHurtFlying}) blinks whatever the rule, by pictures of the flight of two steps: hidden
     * when {@code pushed / 2} is a multiple of {@value #BLINK}, so the option of 25 pictures shows it too (owner,
     * 2026-12-24, a departure from the recording; docs/game.md, "World 6 and the boss maps").
     *
     * @param hero The hero.
     * @param blink The rule of the stage played, {@code false} if he never blinks.
     * @return {@code true} if hidden.
     */
    static boolean isHidden(Hero hero, boolean blink)
    {
        final int pushed = hero.getPushed();
        final boolean hidden;
        if (pushed == 0)
        {
            hidden = false;
        }
        else if (hero.getSteed().isHurtFlying())
        {
            hidden = (pushed >> 1) % BLINK == 0;
        }
        else
        {
            hidden = blink && pushed % BLINK == 0;
        }
        return hidden;
    }

    /**
     * Move the effects of the pictures by one step, after a step of the play, and keep whether each hero caught or left
     * a rope or a ledge in it. When the map changes in place (a boss part without load) the pictures are made again
     * with the counters of their layers kept ({@link LayerCounters#keepFrom(LayerCounters)}), the switch of the sky and
     * the ambience, if the theme has the same.
     * The colours of a view slide to the theme of the place of its hero, at once after his restart. The key I of this
     * step switches the alternation of the sky first.
     */
    void step()
    {
        if (version != play.getStage().getVersion())
        {
            final List<LayerCounters> counters = new ArrayList<>();
            final List<AmbienceDrawing> ambiences = new ArrayList<>();
            for (final StagePicture picture : pictures)
            {
                counters.add(picture.getCounters());
                ambiences.add(picture.takeAmbience());
            }
            closePictures();
            createPictures();
            for (int i = 0; i < counters.size() && i < pictures.size(); i++)
            {
                pictures.get(i).getCounters().keepFrom(counters.get(i));
                pictures.get(i).keepAmbience(ambiences.get(i));
            }
        }
        final int line = getHeroLine();
        final boolean toggled = play.getCheats().isSkySwitched() != skySwitched;
        for (int drawn = 0; drawn < pictures.size(); drawn++)
        {
            final int player = play.getViews().getDrawnIndex(drawn);
            final StagePicture picture = pictures.get(drawn);
            picture.setHeroLine(line);
            picture.followHero(play.getViews().getShownX(player));
            if (toggled)
            {
                picture.toggleAlternation();
            }
            if (play.getTeam().getStarts(player) != starts[player])
            {
                starts[player] = play.getTeam().getStarts(player);
                picture.settle();
            }
            picture.step();
        }
        skySwitched = play.getCheats().isSkySwitched();
        keepLooks();
        boss.stepHover(actors, pictures);
    }

    /**
     * Keep what each hero does at the end of the step, beside what he did at its start.
     */
    private void keepLooks()
    {
        for (int player = 0; player < hanging.length; player++)
        {
            final boolean now = play.getLook(player).hanging;
            caught[player] = now != hanging[player];
            hanging[player] = now;
            stood[player] = standing[player];
            standing[player] = play.getLook(player).standing;
            previousOffsets[player] = offsets[player];
            offsets[player] = play.getLook(player).mountOffset;
        }
    }

    /**
     * Draw the views and the panels; nothing while the play is black ({@link StagePlay#isBlack()}). The frame keeps a
     * guard band of {@link #GUARD} columns at each side, where the views at the edges of the frame draw their guard
     * columns; the guard columns of a view inside the frame (the original display) are masked in black. The scenery
     * takes the colours of the flash of the lantern of the metal dragon ({@link BossDrawing#getFlashColours()})
     * and the pulse of its theme at the last step played.
     * 
     * @param frame The frame.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame, double alpha)
    {
        if (play.isBlack())
        {
            return;
        }
        frame.setGuard(GUARD * play.getViews().getDrawnView(0).getDensity());
        final int[] written = boss.getFlashColours();
        for (int player = 0; player < pictures.size(); player++)
        {
            pictures.get(player).setWritten(written);
            pictures.get(player).setSteps(play.getSteps());
            final PlayerView view = play.getViews().getDrawnView(player);
            view.getView().render(frame, getShown(view, alpha), renderers.get(player));
        }
        for (int player = 0; player < pictures.size(); player++)
        {
            renderMasks(frame, play.getViews().getDrawnView(player));
            renderSeparation(frame, player);
        }
        panels.render(frame);
    }

    /**
     * Mask the guard columns of a view in black, in the viewport of the whole frame: the part inside the frame is the
     * black around the window of the play of the original display; the part in the guard band is cut.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param view The view.
     */
    private void renderMasks(CommandBuffer frame, PlayerView view)
    {
        final Viewport viewport = view.getView().getViewport();
        if (view.getGuardLeft() > 0)
        {
            final int width = view.getGuardLeft() * view.getDensity();
            renderMask(frame, viewport.x() - width, viewport.y(), width, viewport.height());
        }
        if (view.getGuardRight() > 0)
        {
            final int width = view.getGuardRight() * view.getDensity();
            renderMask(frame, viewport.x() + viewport.width(), viewport.y(), width, viewport.height());
        }
    }

    /**
     * Draw the black line between a view and the one at its left ({@link #SEPARATION}).
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param player The player of the view, the first one has no line.
     */
    private void renderSeparation(CommandBuffer frame, int player)
    {
        if (player > 0)
        {
            final Viewport before = play.getViews().getDrawnView(player - 1).getView().getViewport();
            final Viewport view = play.getViews().getDrawnView(player).getView().getViewport();
            final int end = before.x() + before.width();
            final int width = Math.max(SEPARATION, view.x() - end);
            renderMask(frame, (end + view.x() - width) / 2, view.y(), width, view.height());
        }
    }

    /**
     * Draw a black rectangle on the frame.
     * 
     * @param frame The frame.
     * @param x The left, pixels of the frame.
     * @param y The top, pixels of the frame.
     * @param width The width.
     * @param height The height.
     */
    private void renderMask(CommandBuffer frame, int x, int y, int width, int height)
    {
        frame.add(mask, 0, 0, 1, 1)
             .position((float) x, (float) y)
             .scale((float) width, (float) height)
             .layer(LAYER_MASK);
    }

    /**
     * Get the part of the step a view is drawn at: {@link #getMoving(double)}, or the one of the last picture of the
     * flight at 25 pictures a second (requirement V5).
     * 
     * @param view The view.
     * @param alpha The part of the step of the loop, in [0, 1].
     * @return The part of the step to draw, in [0, 1].
     */
    double getShown(PlayerView view, double alpha)
    {
        return view.getPictureOptions()
                   .getAlpha(play.isFlight(), play.getSteps(), getMoving(alpha));
    }

    /**
     * Get the part of the step drawn: the one of the loop while the play steps, the end of the last step while it is
     * frozen ({@link StagePlay#isStepped()}: the pause, a prompt, a wait), so nothing moves between two places.
     * 
     * @param alpha The part of the step of the loop, in [0, 1].
     * @return The part of the step to draw, in [0, 1].
     */
    double getMoving(double alpha)
    {
        return play.isStepped() ? alpha : 1.0;
    }

    /**
     * Get the pictures of the views drawn.
     * 
     * @return The pictures, to be read only.
     */
    List<StagePicture> getPictures()
    {
        return pictures;
    }

    /**
     * Get the picture of a view.
     * 
     * @param player The player of the view.
     * @return The picture.
     */
    StagePicture getPicture(int player)
    {
        return pictures.get(player);
    }

    @Override
    public void close()
    {
        closePictures();
        textures.release(mask);
        panels.close();
        boss.close();
        heroes.close();
    }
}
