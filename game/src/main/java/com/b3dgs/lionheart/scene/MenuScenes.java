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
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.menu.FrameResize;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.MenuContext;
import com.b3dgs.lionheart.menu.MenuModel;
import com.b3dgs.lionheart.menu.MenuNavigator;
import com.b3dgs.lionheart.menu.MenuPage;
import com.b3dgs.lionheart.menu.MenuPages;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.menu.MenuSound;
import com.b3dgs.lionheart.menu.TouchSizes;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The scenes of the menu and the way the game goes through them: the launcher menu at the start, where the mode, the
 * story set and the options are chosen ({@link #setLauncher(Supplier)}, {@link LauncherFlow}); for the story, the
 * introduction, the play of the story chosen, the continue and the game over after the death of the last try, the end
 * of the story (the extro), then the launcher menu; for a stage mode, the stage chosen at once, then the launcher menu.
 * The main menu of the original is shown in the original game only: after the introduction, and between two stories in
 * place of the launcher menu, to which its quit goes back.
 * 
 * <p>
 * The introduction and the extro are scenes of the package cinematic: they are given to {@link #setIntro(Function)}
 * and {@link #setExtro(Function)} as a factory that takes the scene to show next, so that the menu knows neither what
 * they are nor how they end. Without them the story starts on what follows the introduction, the main menu has no row
 * "Introduction", and the end of the story goes to the menu.
 * </p>
 * 
 * <p>
 * The scenes of the menu ask for a logical frame twice the frame of the scenes when they start and give it back when
 * they end ({@link FrameResize}); the cinematics ask for the frame of the scenes, the play for its own frame or the
 * one of the scenes while its loading picture is shown. The frame of the scenes is the frame of the play, or 320 x 240
 * in the view of the original ({@link #getSceneSize(ViewSize)}). The frame of the play is the one of the view of the
 * options: when the player changes the view in the launcher menu, the frame takes its new size before the mode starts
 * ({@link #applyView()}).
 * </p>
 */
public final class MenuScenes
{
    /** The refresh rate whose multiples show the flicker of the original game as it was (requirement V4). */
    private static final int FLICKER_RATE = 50;

    /** Switches to a scene at the next frame. */
    private final Consumer<Scene> switcher;
    /** The frame to draw in. */
    private final CommandBuffer frame;
    /** Switches the logical frame size, for the menu in high resolution. */
    private final FrameResize resize;
    /** The players. */
    private final List<Player> players;
    /** {@code true} for the original display. */
    private final boolean original;
    /** {@code true} if what follows leads back to the launcher menu instead of the title: after a network game. */
    private boolean returning;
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
    /** The logical size of the frame of the play. */
    private ViewSize size;
    /** Gives the frame of the play of the view of the options, {@code null} when the frame never changes. */
    private Function<Options, ViewSize> sizer;
    /** Told the new frame of the play after a change of the view, {@code null} for nothing. */
    private Consumer<ViewSize> resized;
    /** Creates the launcher menu, {@code null} for none. */
    private Supplier<Scene> launcher;
    /** Shows a scene over the current one, kept alive, at the next frame; {@code null} until set. */
    private Consumer<Scene> pusher;
    /** Closes the scene shown over another one at the next frame, {@code null} until set. */
    private Runnable popper;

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
     * @param refreshRate The refresh rate of the display, hertz, 0 when it is not known.
     * @throws IllegalArgumentException If the services have no saves.
     */
    MenuScenes(PlayServices base,
                      Consumer<Scene> switcher,
                      CommandBuffer frame,
                      ViewSize size,
                      List<Player> players,
                      boolean original,
                      Predicate<OutputFilter> supported,
                      int refreshRate)
    {
        this(base,
             switcher,
             new MenuScenes.Frame(frame, size, FrameResize.fixed(size)),
             players,
             original,
             supported,
             refreshRate);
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
     * @param refreshRate The refresh rate of the display, hertz, 0 when it is not known.
     * @throws IllegalArgumentException If the services have no saves.
     */
    public MenuScenes(PlayServices base,
                      Consumer<Scene> switcher,
                      Frame view,
                      List<Player> players,
                      boolean original,
                      Predicate<OutputFilter> supported,
                      int refreshRate)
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
                                          isFlickerOffered(refreshRate),
                                          touch != null);
        services = base.withMenus(this);
    }

    /**
     * Tell if a display can show the flicker of the original as it was (requirement V4).
     * 
     * @param refreshRate The refresh rate of the display, hertz, 0 when it is not known.
     * @return {@code true} at {@value #FLICKER_RATE} hertz or a multiple of it, {@code false} at another rate or when
     *         it is not known.
     */
    static boolean isFlickerOffered(int refreshRate)
    {
        return refreshRate > 0 && refreshRate % FLICKER_RATE == 0;
    }

    /**
     * Give the scenes the launcher menu ({@link LauncherFlow}): the first scene of the game, the one the quit of the
     * main menu comes back to. Without it the game starts on the story and the quit of the main menu leaves the game.
     * 
     * @param factory Creates the scene. Set before the first scene is shown.
     */
    public void setLauncher(Supplier<Scene> factory)
    {
        launcher = factory;
    }

    /**
     * Give the scenes the way to show the question of the continue over the play, which stays alive under it and goes
     * on after a YES. A switch while it is shown leaves both.
     * 
     * @param push Shows a scene over the current one at the next frame.
     * @param pop Closes the scene shown over the other one at the next frame.
     */
    public void setOverlay(Consumer<Scene> push, Runnable pop)
    {
        pusher = push;
        popper = pop;
    }

    /**
     * Give the scenes the frame of the play of each view, so that the view chosen in the launcher menu is shown
     * without a new start of the game.
     * 
     * @param frames Gives the logical size of the frame of the play for the view of the options.
     * @param listener Told the new frame of the play after a change, before the next scene is created: the scenes
     *            created for a size, as the introduction and the extro, are given again.
     */
    public void setView(Function<Options, ViewSize> frames, Consumer<ViewSize> listener)
    {
        sizer = frames;
        resized = listener;
    }

    /**
     * Give the frame of the play the size of the view of the options, when it is another one: the size is asked at
     * once, the screen black, and kept if the platform applies it; a size the platform refuses changes nothing.
     */
    void applyView()
    {
        applyView(sizer == null ? size : sizer.apply(services.saves().getOptions()));
    }

    /**
     * Give the frame a size of the play, the one of a network game (docs/remake/network.md, "View").
     * 
     * @param wanted The size.
     */
    void applyView(ViewSize wanted)
    {
        if (!wanted.equals(size) && wanted.equals(resize.apply(wanted)))
        {
            size = wanted;
            if (resized != null)
            {
                resized.accept(size);
            }
        }
    }

    /**
     * Get the logical size of the frame of the play.
     * 
     * @return The size, the one of the view applied.
     */
    public ViewSize getSize()
    {
        return size;
    }

    /**
     * Get the logical size of the frame of the scenes other than the play for a frame of the play: the menus, the
     * game over, the continue, the cinematics and the loading pictures get the frame of 320 x 240 of the original
     * display ({@link OriginalScreen#FRAME}) when the play is smaller, the view of the original of 280 x 208, as the
     * Amiga showed them on its whole screen while only the play was 280 x 208 (owner 2026-12-24, docs/remake/views.md,
     * "Decisions"); the frame of the play otherwise.
     * 
     * @param play The logical size of the frame of the play.
     * @return The size of the frame of the other scenes.
     */
    public static ViewSize getSceneSize(ViewSize play)
    {
        final ViewSize screen = OriginalScreen.FRAME;
        return play.width() < screen.width() || play.height() < screen.height() ? screen : play;
    }

    /**
     * Tell if a frame of the play is the one of the view of the original, 280 x 208: the original mode, which keeps
     * every timing and wait of the original (owner 2026-12-24, docs/remake/views.md, "Decisions").
     * 
     * @param play The logical size of the frame of the play.
     * @return {@code true} for the view of the original.
     */
    public static boolean isOriginalView(ViewSize play)
    {
        return play.width() == OriginalScreen.PICTURE_WIDTH && play.height() == OriginalScreen.PICTURE_HEIGHT;
    }

    /**
     * Tell if the game runs in the original mode, with every timing and wait of the original: the view of the original
     * or the original display (owner 2026-12-24); else the remake removes the forced waits of the loading pictures and
     * of the start of the intro.
     * 
     * @return {@code true} in the original mode.
     */
    public boolean isOriginalMode()
    {
        return original || isOriginalView(size);
    }

    /**
     * Tell if the game is the original game: the option "Original game" of the options, or the original display, which
     * forces it (docs/remake/views.md, "Decisions"). The flicker of the original (requirement V4) and the 25 pictures
     * of the flight (V5) follow it; the rules of the original follow the view it gives ({@link #isOriginalMode()}).
     * 
     * @return {@code true} for the original game.
     */
    public boolean isOriginalGame()
    {
        return original || services.saves().getOptions().originalGame();
    }

    /**
     * Get the logical size of the frame of the scenes other than the play, for the frame of the play applied.
     * 
     * @return The size ({@link #getSceneSize(ViewSize)}).
     */
    public ViewSize getSceneSize()
    {
        return getSceneSize(size);
    }

    /**
     * Ask for a logical size of the frame, between two frames: each scene asks for its own when it starts, the play for
     * the frame of the play or of its loading picture before it draws.
     * 
     * @param wanted The size asked for.
     * @return The size applied: the size asked for, or the current one when the platform refuses it.
     */
    ViewSize resizeFrame(ViewSize wanted)
    {
        return resize.apply(wanted);
    }

    /**
     * Give the scenes the introduction: shown at the start of a new story, and by the row "Introduction" of the main
     * menu.
     * 
     * @param factory Creates the scene, given the scene that follows it, which it switches to when it ends or is
     *            skipped. Set before the first main menu is shown.
     */
    public void setIntro(Function<Supplier<Scene>, Scene> factory)
    {
        intro = factory;
    }

    /**
     * Give the scenes the extro: shown at the end of the story, before the menu.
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
    MenuModel getModel()
    {
        return model;
    }

    /**
     * Create the first scene of the game: the launcher menu when there is one, else the first scene of the story.
     * 
     * @return The scene.
     */
    public Scene start()
    {
        return launcher != null ? launcher.get() : story();
    }

    /**
     * Make the menu that follows, a game over or an ending, lead back to the launcher menu instead of the title, which
     * plays the story of this machine.
     */
    void returnToLauncher()
    {
        returning = true;
    }

    /**
     * Go to the launcher menu, or to the main menu when the game has none.
     */
    public void toLauncher()
    {
        stopTunes();
        returning = false;
        switcher.accept(launcher != null ? launcher.get() : title());
    }

    /**
     * Create the first scene of a new story: the introduction when there is one, then the main menu in the original
     * game, else the first stage at once, with its loading picture.
     * 
     * @return The scene.
     */
    public Scene story()
    {
        final Supplier<Scene> next = isTitleShown() ? this::title : this::startGame;
        return intro != null ? intro.apply(next) : next.get();
    }

    /**
     * Tell if the main menu of the original is shown: in the original game only, the launcher menu taking its place in
     * the remake (owner, 2026-12-26), and in a game without launcher menu.
     * 
     * @return {@code true} if so.
     */
    private boolean isTitleShown()
    {
        return launcher == null || isOriginalGame();
    }

    /**
     * Create the menu between two stories: the main menu in the original game, else the launcher menu.
     * 
     * @return The scene.
     */
    public Scene title()
    {
        if (launcher != null && (returning || !isTitleShown()))
        {
            returning = false;
            return launcher.get();
        }
        if (model == null)
        {
            model = createModel();
        }
        title = create(navigator -> MenuPages.title(model, navigator));
        return title;
    }

    /**
     * Create the end of the story: the extro when there is one, else the menu ({@link #title()}).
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
    void end()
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
     * Go to the menu between two stories ({@link #title()}).
     */
    public void toTitle()
    {
        switcher.accept(title());
    }

    /**
     * Go to the game over then the menu ({@link #title()}).
     */
    public void gameOver()
    {
        ensureModel();
        final MenuScene scene = create(navigator -> MenuPages.gameOver(model));
        switcher.accept(scene.withExit(this::toTitle));
    }

    /**
     * Ask the player to continue after a game over, with the credits left, over the play, which is neither left nor
     * released: {@link #toPlay()} goes back to it, {@link #gameOver()} leaves it.
     * 
     * @param credits The continues left, from 1.
     * @param answer Told {@code true} for YES, {@code false} for NO or the time out.
     * @throws IllegalStateException If no overlay is set ({@link #setOverlay(Consumer, Runnable)}).
     */
    public void askContinue(int credits, Consumer<Boolean> answer)
    {
        askContinue(credits, answer, () ->
        {
            // Nothing else runs.
        });
    }

    /**
     * Show the question of the continue over the play, which stays as it is, while something else is kept.
     * 
     * @param credits The continues left.
     * @param answer Told the answer.
     * @param kept Run in each step of the question: the session of a network game.
     * @throws IllegalStateException If the overlays are not set.
     */
    void askContinue(int credits, Consumer<Boolean> answer, Runnable kept)
    {
        if (pusher == null)
        {
            throw new IllegalStateException("The continue needs the overlays");
        }
        ensureModel();
        pusher.accept(MenuScene.continueScene(createContext(), model, credits, answer).withStep(kept));
    }

    /**
     * Go back to the play that asked the continue, after a YES: the question is closed, which gives the frame of the
     * play back, and the same scene goes on, without a load (game-loop.md, "Game over and continue").
     */
    public void toPlay()
    {
        stopSounds();
        popper.run();
    }

    /**
     * Start a new game of the story and the difficulty of the options: Start game of the menu, as in the original,
     * which has no save (menu.md, "Main menu"): the saved progress is forgotten, the game starts on the first stage
     * with its loading picture. A continue goes on in the play that asked it ({@link #toPlay()}).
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
            return services.createPlay(frame, size, players.subList(0, Game.PLAYERS), original);
        }
        final int count = launcher == null ? Game.PLAYERS : GameMode.of(options.mode()).getPlayers();
        final PlaySetup setup = StorySaves.setupOf(options);
        if (model.isStartOver())
        {
            model.setStartOver(false);
            StorySaves.reset(services, setup, count);
        }
        return services.createPlay(frame, size, players.subList(0, count), original, setup);
    }

    /**
     * Resume the saved story of the options, at the stage and the checkpoint reached: the row Continue of the launcher
     * menu. It shows neither the introduction nor the main menu. It ends as any story.
     * 
     * @return The play scene.
     */
    Scene resume()
    {
        final PlayServices ready = prepare();
        final Options options = ready.saves().getOptions();
        final int count = GameMode.of(options.mode()).getPlayers();
        return ready.createPlay(frame, size, players.subList(0, count), original, StorySaves.setupOf(options));
    }

    /**
     * Get the services of a play that starts now, outside the story of the main menu: the sounds of the menu stopped,
     * the touch controls those of the options.
     * 
     * @return The services.
     */
    PlayServices prepare()
    {
        stopSounds();
        services = services.withTouch(TouchSizes.layout(services.saves().getOptions(), touch));
        return services;
    }

    /**
     * Get what the platform offers.
     * 
     * @return The features.
     */
    MenuModel.Features getFeatures()
    {
        return features;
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
        final Runnable quit = getQuit();
        final Runnable start = () -> title.leave(() -> switcher.accept(startGame()));
        final MenuModel.Actions actions = new MenuModel.Actions(start, introduction, quit);
        return new MenuModel(services.resources(), services.saves(), services.strings(), actions, sound());
    }

    /**
     * Get what the quit of the main menu does: back to the launcher menu, else out of the game when the platform can.
     * 
     * @return The action, {@code null} for no quit.
     */
    private Runnable getQuit()
    {
        final Runnable quit;
        if (launcher != null)
        {
            quit = () -> title.leave(this::toLauncher);
        }
        else if (services.quit() != null)
        {
            quit = () -> title.leave(services.quit());
        }
        else
        {
            quit = null;
        }
        return quit;
    }

    /**
     * Fade the main menu down and play the introduction.
     */
    private void replayIntro()
    {
        title.leave(() -> switcher.accept(intro.apply(this::title)));
    }

    /**
     * Take the texts of a new language: the play and the pages of the menu, whose model is created again, read them.
     * 
     * @param strings The texts.
     */
    void setStrings(StringTable strings)
    {
        services = services.withStrings(strings);
        model = null;
    }

    /**
     * Give the players their bindings.
     * 
     * @param bindings The bindings of each player, by index.
     */
    void setBindings(List<Bindings> bindings)
    {
        PlayerBindings.bind(players, bindings);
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
    MenuContext createContext()
    {
        return new MenuContext(frame,
                               getSceneSize(),
                               players.get(0).getState(),
                               services.resources(),
                               services.textures(),
                               resize);
    }

    /**
     * Create the sounds of the menu: the tune effect and the tunes of the sound test.
     * 
     * @return The sounds.
     */
    MenuSound sound()
    {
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
            pings.getEffects().play(Tracks.MENU_PING, SoundPan.CENTER);
            pings.step();
        }
    }

    /**
     * Stop the sounds of the menu before the play or at the end of the game: the ping and the tune of the sound test.
     */
    void stopSounds()
    {
        stopTunes();
        if (pings != null)
        {
            pings.close();
            pings = null;
        }
    }

    /**
     * Tell if a tune of the sound test is loaded.
     * 
     * @return {@code true} from the choice of a tune until it is stopped.
     */
    boolean hasTune()
    {
        return tunes != null;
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
