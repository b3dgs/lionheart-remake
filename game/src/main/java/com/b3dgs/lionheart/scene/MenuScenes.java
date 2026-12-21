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

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.menu.FrameResize;
import com.b3dgs.lionheart.menu.MenuContext;
import com.b3dgs.lionheart.menu.MenuModel;
import com.b3dgs.lionheart.menu.MenuNavigator;
import com.b3dgs.lionheart.menu.MenuPage;
import com.b3dgs.lionheart.menu.MenuPages;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.menu.MenuSound;
import com.b3dgs.lionheart.menu.TouchSizes;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The scenes of the menu and the way the game goes through them: the start (the introduction, then the main menu),
 * the main menu, the play of the story chosen, the continue and the game over after the death of the last try, the
 * end of the story (the extro, then the main menu).
 * 
 * <p>
 * The introduction and the extro are scenes of another batch: they are given to {@link #setIntro(Function)} and
 * {@link #setExtro(Function)} as a factory that takes the scene to show next, so that the menu knows neither what they
 * are nor how they end. Without them the game starts on the main menu, which has no row "Introduction", and the end of
 * the story goes to the main menu.
 * </p>
 * 
 * <p>
 * The scenes of the menu ask for a logical frame twice the frame of the play when they start and give it back when
 * they end ({@link FrameResize}): the play, the loading pictures and the cinematics keep the size they were created
 * for.
 * </p>
 */
public final class MenuScenes
{
    /** The refresh rate whose multiples show the flicker of the original as it was (requirement V4). */
    private static final int FLICKER_RATE = 50;

    /** Switches to a scene at the next frame. */
    private final Consumer<Scene> switcher;
    /** The frame to draw in. */
    private final CommandBuffer frame;
    /** The logical size of the frame of the play. */
    private final ViewSize size;
    /** Switches the logical frame size, for the menu in high resolution. */
    private final FrameResize resize;
    /** The players. */
    private final List<Player> players;
    /** {@code true} for the original display. */
    private final boolean original;
    /** The launcher's layout of the touch controls, {@code null} for none. */
    private final TouchLayout touch;
    /** What the platform offers. */
    private final MenuModel.Features features;
    /** The services given to the play, with these scenes. */
    private PlayServices services;
    /** The introduction, given the scene that follows; {@code null} for none. */
    private Function<Supplier<Scene>, Scene> intro;
    /** The extro, given the scene that follows; {@code null} for none. */
    private Function<Supplier<Scene>, Scene> extro;
    /** The model of the pages, created at the first main menu. */
    private MenuModel model;
    /** The main menu shown, {@code null} before the first. */
    private MenuScene title;
    /** The sound test, {@code null} until a tune is chosen. */
    private Sounds tunes;
    /** The sounds of the ping of the menu, {@code null} until the first ping. */
    private Sounds pings;
    /** {@code true} when the last story ended with the amulet. */
    private boolean amulet;

    /**
     * Create the scenes of the menu.
     * 
     * @param base The services of the launcher; they need the saves.
     * @param switcher Switches to a scene at the next frame.
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @param original {@code true} for the original display.
     * @param supported Tells if the renderer supports an output filter.
     * @param maxFrameRate The refresh rate of the display.
     * @throws IllegalArgumentException If the services have no saves.
     */
    public MenuScenes(PlayServices base,
                      Consumer<Scene> switcher,
                      CommandBuffer frame,
                      ViewSize size,
                      List<Player> players,
                      boolean original,
                      Predicate<OutputFilter> supported,
                      int maxFrameRate)
    {
        this(base,
             switcher,
             new MenuScenes.Frame(frame, size, FrameResize.fixed(size)),
             players,
             original,
             supported,
             maxFrameRate);
    }

    /**
     * Create the scenes of the menu, in a frame whose logical size switches for the menu in high resolution.
     * 
     * @param base The services of the launcher; they need the saves.
     * @param switcher Switches to a scene at the next frame.
     * @param view The frame to draw in, the logical size of the play and the switch of the size.
     * @param players The players, by index.
     * @param original {@code true} for the original display.
     * @param supported Tells if the renderer supports an output filter.
     * @param maxFrameRate The refresh rate of the display.
     * @throws IllegalArgumentException If the services have no saves.
     */
    public MenuScenes(PlayServices base,
                      Consumer<Scene> switcher,
                      Frame view,
                      List<Player> players,
                      boolean original,
                      Predicate<OutputFilter> supported,
                      int maxFrameRate)
    {
        super();

        if (base.saves() == null)
        {
            throw new IllegalArgumentException("The menu needs the saves");
        }
        this.switcher = switcher;
        frame = view.frame();
        size = view.size();
        resize = view.resize();
        this.players = List.copyOf(players);
        this.original = original;
        touch = base.touch();
        features = new MenuModel.Features(supported,
                                          maxFrameRate % FLICKER_RATE == 0,
                                          touch != null,
                                          players.size());
        services = base.withMenus(this);
    }

    /**
     * Give the scenes the introduction: shown at the start, before the main menu, and by the row "Introduction".
     * 
     * @param factory Creates the scene, given the scene that follows it, which it switches to when it ends or is
     *            skipped. Set before the first main menu is shown.
     */
    public void setIntro(Function<Supplier<Scene>, Scene> factory)
    {
        intro = factory;
    }

    /**
     * Give the scenes the extro: shown at the end of the story, before the main menu.
     * 
     * @param factory Creates the scene, given the scene that follows it.
     */
    public void setExtro(Function<Supplier<Scene>, Scene> factory)
    {
        extro = factory;
    }

    /**
     * Get the services given to the play, with these scenes and the options of the player.
     * 
     * @return The services.
     */
    public PlayServices getServices()
    {
        return services;
    }

    /**
     * Get the model of the pages.
     * 
     * @return The model, created at the first main menu.
     */
    public MenuModel getModel()
    {
        return model;
    }

    /**
     * Create the first scene of the game: the introduction when there is one, else the main menu.
     * 
     * @return The scene.
     */
    public Scene start()
    {
        return intro != null ? intro.apply(this::title) : title();
    }

    /**
     * Create the main menu.
     * 
     * @return The scene.
     */
    public Scene title()
    {
        if (model == null)
        {
            model = createModel();
        }
        title = create(navigator -> MenuPages.title(model, navigator));
        return title;
    }

    /**
     * Create the end of the story: the extro when there is one, else the main menu.
     * 
     * @return The scene.
     */
    public Scene ending()
    {
        return extro != null ? extro.apply(this::title) : title();
    }

    /**
     * Go to the end of the story, the ending without the amulet.
     */
    public void end()
    {
        end(false);
    }

    /**
     * Go to the end of the story: the extro chooses its ending by the amulet (specs/cinematics.md 2.2, item 5).
     * 
     * @param withAmulet {@code true} when the hero has the amulet at the end of the story.
     */
    public void end(boolean withAmulet)
    {
        amulet = withAmulet;
        switcher.accept(ending());
    }

    /**
     * Tell if the last story ended with the amulet, for the ending of the extro.
     * 
     * @return {@code true} with the amulet.
     */
    public boolean hasAmulet()
    {
        return amulet;
    }

    /**
     * Go to the main menu.
     */
    public void toTitle()
    {
        switcher.accept(title());
    }

    /**
     * Go to the game over then the main menu.
     */
    public void gameOver()
    {
        ensureModel();
        final MenuScene scene = create(navigator -> MenuPages.gameOver(model));
        switcher.accept(scene.withExit(this::toTitle));
    }

    /**
     * Ask the player to continue after a game over, with the credits left.
     * 
     * @param credits The continues left, from 1.
     * @param answer Told {@code true} for YES, {@code false} for NO or the time out.
     */
    public void askContinue(int credits, Consumer<Boolean> answer)
    {
        ensureModel();
        switcher.accept(MenuScene.continueScene(createContext(), model, credits, answer));
    }

    /**
     * Go to the play of the story and the difficulty of the options, after a continue: on its stage at once, without
     * the loading picture (game-loop.md, "Game over and continue").
     */
    public void toPlay()
    {
        final Scene next = play();
        if (next instanceof final PlayScene scene)
        {
            scene.continued();
        }
        switcher.accept(next);
    }

    /**
     * Start a new game of the story and the difficulty of the options: Start game of the main menu, as in the original,
     * which has no save (menu.md, "Main menu"): the saved progress is forgotten, the game starts on the first stage
     * with its loading picture. Only a continue goes on from the save ({@link #toPlay()}).
     * 
     * @return The play scene.
     */
    public Scene startGame()
    {
        ensureModel();
        model.setStartOver(true);
        return play();
    }

    /**
     * Play the story and the difficulty of the options of the player, or the test level in a development build.
     * 
     * @return The play scene.
     */
    public Scene play()
    {
        ensureModel();
        stopSounds();
        final Options options = model.getOptions();
        services = services.withTouch(TouchSizes.layout(options, touch));
        if (services.development())
        {
            return services.createPlay(frame, size, players, original);
        }
        final PlaySetup setup = StorySaves.setupOf(options);
        if (model.isStartOver())
        {
            model.setStartOver(false);
            StorySaves.reset(services, setup);
        }
        return services.createPlay(frame, size, players, original, setup);
    }

    /**
     * Create the model of the pages the first time it is needed.
     */
    private void ensureModel()
    {
        if (model == null)
        {
            model = createModel();
        }
    }

    /**
     * Create the model of the pages.
     * 
     * @return The model.
     */
    private MenuModel createModel()
    {
        final Runnable introduction = intro == null ? null : this::replayIntro;
        final Runnable quit = services.quit() == null ? null : () -> title.leave(services.quit());
        final Runnable start = () -> title.leave(() -> switcher.accept(startGame()));
        final MenuModel.Actions actions = new MenuModel.Actions(start,
                                                                introduction,
                                                                quit,
                                                                this::setStrings,
                                                                this::setBindings);
        return new MenuModel(services.resources(), services.saves(), services.strings(), features, actions, sound());
    }

    /**
     * Fade the main menu down and play the introduction.
     */
    private void replayIntro()
    {
        title.leave(() -> switcher.accept(intro.apply(this::title)));
    }

    /**
     * Take the texts of a new language.
     * 
     * @param strings The texts.
     */
    private void setStrings(StringTable strings)
    {
        services = services.withStrings(strings);
    }

    /**
     * Give the players their bindings.
     * 
     * @param bindings The bindings of each player, by index.
     */
    private void setBindings(List<Bindings> bindings)
    {
        for (int i = 0; i < Math.min(bindings.size(), players.size()); i++)
        {
            players.get(i).getState().setBindings(bindings.get(i));
        }
    }

    /**
     * Create a scene of the menu.
     * 
     * @param first Creates the first page, given the navigator.
     * @return The scene.
     */
    private MenuScene create(Function<MenuNavigator, MenuPage> first)
    {
        return new MenuScene(createContext(), first);
    }

    /**
     * Create what a scene of the menu draws with and reads from.
     * 
     * @return The context.
     */
    private MenuContext createContext()
    {
        return new MenuContext(frame,
                               size,
                               players.get(0).getState(),
                               services.resources(),
                               services.textures(),
                               resize);
    }

    /**
     * Create the sounds of the menu: the tune effect and the tunes of the sound test.
     * 
     * @return The sounds, silent when the launcher has no audio (then the sounds cannot be created).
     */
    private MenuSound sound()
    {
        if (services.audio() == null || services.audio().getAudio() == null)
        {
            return MenuSound.SILENT;
        }
        return new MenuSound()
        {
            @Override
            public void ping()
            {
                playPing();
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
        };
    }

    /**
     * Play the tune effect of the menu: effect -1 of the module {@code options_ping}, silent while a tune of the sound
     * test is loaded (menu.md, "Input").
     */
    private void playPing()
    {
        if (tunes == null)
        {
            if (pings == null)
            {
                pings = services.audio().createSounds();
                pings.setEffects(Tracks.MENU);
            }
            pings.getEffects().play(Tracks.MENU_PING, 0.0, 0.0);
            pings.step();
        }
    }

    /**
     * Stop the sounds of the menu before the play: the ping and the tune of the sound test.
     */
    private void stopSounds()
    {
        stopTunes();
        if (pings != null)
        {
            pings.close();
            pings = null;
        }
    }

    /**
     * Stop the tune of the sound test.
     */
    private void stopTunes()
    {
        if (tunes != null)
        {
            tunes.close();
            tunes = null;
        }
    }

    /**
     * The frame of the scenes and its logical sizes.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame of the play.
     * @param resize Switches the logical frame size, for the menu in high resolution.
     */
    public record Frame(CommandBuffer frame, ViewSize size, FrameResize resize)
    {
        // Record
    }
}
