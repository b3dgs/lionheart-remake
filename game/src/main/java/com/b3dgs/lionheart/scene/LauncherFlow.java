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
import java.util.Locale;
import java.util.function.Consumer;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.random.RandomStage;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.stage.DifficultyFile;

/**
 * The launcher menu in the flow of the game. It is the first scene, and the one every mode comes back to:
 * 
 * <ul>
 * <li>the story goes to the introduction, then plays the story set and the difficulty chosen and comes back here; in
 * the original game the main menu of the original is between them, and its quit comes back here;</li>
 * <li>the saved story is resumed at the stage reached, at once;</li>
 * <li>a stage mode plays the stage chosen, or its own ({@link LauncherModel#getStageFile()}), at once, without
 * introduction, menu nor loading picture, in the levels and with the strength of the difficulty chosen, and comes back
 * here when the stage ends or is quit; the speedrun shows its clock and the time at its end
 * ({@link Speedrun}), the battle the time held ({@link Battle}).</li>
 * </ul>
 * 
 * <p>
 * Before a mode starts, the frame of the play takes the size of the view chosen ({@link MenuScenes#applyView()}).
 * The changes that the game follows at once go through {@link MenuScenes}: the texts of a new language, the keys of
 * the players, the volumes; the filter, the scaling and the vertical synchronization of the display go to the
 * launcher of the platform ({@link #setDisplay(Consumer, boolean)}).
 * </p>
 */
final class LauncherFlow
{
    /** The scenes of the menu. */
    private final MenuScenes menus;
    /** Switches to a scene at the next frame. */
    private final Consumer<Scene> switcher;
    /** The frame to draw in. */
    private final CommandBuffer frame;
    /** The players. */
    private final List<Player> players;
    /** {@code true} for the original display. */
    private final boolean original;
    /** Applies the filter, the scaling and the vertical synchronization of the options to the display. */
    private Consumer<Options> display = options ->
    {
        // No display to change.
    };
    /** {@code true} if the player chooses the vertical synchronization. */
    private boolean verticalSync;
    /** The data folder of the player, read after the files of a level made from a seed, {@code null} for none. */
    private DataFolder dataFolder;
    /** The start of the network games, {@code null} without a network. */
    private NetworkStart network;
    /** The model of the panels, created with the first scene. */
    private LauncherModel model;
    /** The launcher menu shown, {@code null} before the first. */
    private LauncherScene scene;

    /**
     * Create the flow.
     * 
     * @param menus The scenes of the menu.
     * @param switcher Switches to a scene at the next frame.
     * @param frame The frame to draw in.
     * @param players The players, by index.
     * @param original {@code true} for the original display, where the view is not chosen.
     */
    LauncherFlow(MenuScenes menus,
                 Consumer<Scene> switcher,
                 CommandBuffer frame,
                 List<Player> players,
                 boolean original)
    {
        super();

        this.menus = menus;
        this.switcher = switcher;
        this.frame = frame;
        this.players = List.copyOf(players);
        this.original = original;
    }

    /**
     * Give the flow what applies the filter, the scaling and the vertical synchronization of the options to the
     * display, after a change, before the model is created.
     * 
     * @param applier Told the options.
     * @param sync {@code true} if the display lets the player choose the vertical synchronization.
     */
    void setDisplay(Consumer<Options> applier, boolean sync)
    {
        display = applier;
        verticalSync = sync;
    }

    /**
     * Give the flow the data folder of the player, for the resources of a level made from a seed.
     * 
     * @param folder The data folder, {@code null} for none.
     */
    void setDataFolder(DataFolder folder)
    {
        dataFolder = folder;
    }

    /**
     * Set the start of the network games, before the model is created.
     * 
     * @param start The start.
     */
    void setNetwork(NetworkStart start)
    {
        network = start;
    }

    /**
     * Get the model of the panels.
     * 
     * @return The model, created with the first scene.
     */
    LauncherModel getModel()
    {
        if (model == null)
        {
            model = createModel();
        }
        return model;
    }

    /**
     * Create the launcher menu.
     * 
     * @return The scene.
     */
    LauncherScene create()
    {
        if (network != null)
        {
            network.restoreView();
        }
        getModel().getContinue().refresh();
        scene = new LauncherScene(menus.createContext(), getModel(), menus::getSceneSize);
        return scene;
    }

    /**
     * Create the model of the panels.
     * 
     * @return The model.
     */
    private LauncherModel createModel()
    {
        final PlayServices services = menus.getServices();
        final LauncherModel.Features features = new LauncherModel.Features(menus.getFeatures().supported(),
                                                                           menus.getFeatures().touch(),
                                                                           !original,
                                                                           verticalSync,
                                                                           Locale.getDefault().getLanguage());
        final Runnable quit = services.quit() == null ? null : () -> scene.leave(services.quit());
        final LauncherModel.Requests requests = new LauncherModel.Requests(() -> scene.leave(this::start),
                                                                           () -> scene.leave(this::resume),
                                                                           quit,
                                                                           menus::setStrings,
                                                                           menus::setBindings,
                                                                           options -> display.accept(options),
                                                                           this::applyVolumes);
        final LauncherModel created = new LauncherModel(services.resources(),
                                 services.saves(),
                                 services.strings(),
                                 features,
                                 requests,
                                 menus.sound());
        if (network != null)
        {
            created.getNetwork().setLobby(network.getLobby());
        }
        return created;
    }

    /**
     * Make the volumes of the options heard.
     * 
     * @param options The options.
     */
    private void applyVolumes(Options options)
    {
        menus.getServices().audio().applyVolumes(options.musicVolume(), options.effectsVolume());
    }

    /**
     * Start the mode chosen, the screen black: the frame of the play takes the size of the view, then the story goes
     * to its introduction and a stage mode to its stage.
     */
    private void start()
    {
        if (model.getMode().isNetwork())
        {
            switcher.accept(network.create(model, this::create));
            return;
        }
        menus.applyView();
        switcher.accept(model.getMode().isStage() ? createStage() : menus.story());
    }

    /**
     * Resume the saved story, the screen black: the frame of the play takes the size of the view, then the stage
     * reached is loaded, without the introduction nor the main menu.
     */
    private void resume()
    {
        menus.applyView();
        switcher.accept(menus.resume());
    }

    /**
     * Create the play of the stage of a stage mode, a run against the clock or not, which comes back to the launcher
     * menu. The players of the mode share its view.
     * 
     * @return The scene.
     */
    private Scene createStage()
    {
        final StageStart start = getStageStart();
        final PlayScene play = new PlayScene(frame,
                                             menus.getSize(),
                                             players.subList(0, model.getMode().getPlayers()),
                                             prepare(),
                                             new PlaySetup(start.stage(), null, null),
                                             original,
                                             ScreenPlan.SHARED);
        if (model.getMode().isTimed())
        {
            play.against(Speedrun.of(menus.getServices(), model));
        }
        else if (model.getMode().isHeld())
        {
            play.against(Battle.of(menus.getServices(), model));
        }
        else if (model.getMode().isDuel())
        {
            play.against(Versus.of(menus.getServices(), model));
        }
        return play.alone(start, () -> endStage(play.getResult()));
    }

    /**
     * Get the services of the play of a stage mode. When the level of its stage is made from a seed, its files are made
     * here and read before those of the game: each restart of the stage reads them again, so the level stays the same
     * until it is left.
     * 
     * @return The services.
     */
    private PlayServices prepare()
    {
        final PlayServices services = menus.prepare();
        if (!model.getMode().hasSeed())
        {
            return services;
        }
        return services.withResources(Game.createPlayerResources(dataFolder,
                                                                 RandomStage.makeFiles(services.resources(),
                                                                                       model.getStageFile(),
                                                                                       model.getSeed().get())));
    }

    /**
     * Get how the stage of a stage mode starts: the stage of the mode from its start, at once, in the levels and with
     * the strength of the difficulty chosen, its boss parts those of the story of the mode.
     * 
     * @return The start.
     */
    private StageStart getStageStart()
    {
        final DifficultyFile difficulty = DifficultyFile.load(menus.getServices().resources(),
                                                              model.getDifficultyFile());
        return new StageStart(model.getStageFile(),
                              difficulty.levels(),
                              difficulty.strength(),
                              LevelProgress.NO_ORDER,
                              false,
                              model.getStoryFile());
    }

    /**
     * Come back to the launcher menu after the stage of a stage mode. A level made from a seed that was ended gives
     * its place to the one of the next seed.
     * 
     * @param steps The steps played until the end of the stage, {@link PlayScene#NOT_ENDED} after a quit.
     */
    private void endStage(long steps)
    {
        if (steps >= 0 && model.getMode().hasSeed())
        {
            model.getSeed().next();
        }
        switcher.accept(create());
    }
}
