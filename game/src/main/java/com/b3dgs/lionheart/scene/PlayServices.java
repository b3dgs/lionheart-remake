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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.view.DenseTextures;
import com.b3dgs.lionheart.view.PictureOptions;
import com.b3dgs.lionheart.view.StageUploads;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * What the launcher gives a play scene.
 * 
 * @param resources The resources of the game.
 * @param textures The texture store of the renderer.
 * @param strings The texts of the player.
 * @param audio The audio of the launcher, silent when it has no sound line.
 * @param quit Called when the player confirms to quit.
 * @param touch The layout of the touch controls of the first player, {@code null} for none.
 * @param developer What is added for a developer: the debug view, the test level of a development build.
 * @param saves The saves of the user, the progress of a story written at each stage (requirement P2); {@code null}
 *            for none.
 * @param menus The scenes of the menu, where a game over, the end of the story and a quit go; {@code null} for none:
 *            the game over then continues at once and the quit calls {@code quit}.
 * @param pointer The mouse held in the window while the hero flies by the mouse in the cheat mode, {@code null} where
 *            there is no mouse to hold.
 * @param safeArea What the system takes for its gestures, clear of the touch controls, {@code null} for nothing.
 * @param workers The workers that read the next stage during a play and the log, {@code null} to read it in the steps
 *            ({@link #getWorkers()}).
 */
public record PlayServices(Resources resources,
                           TextureStore textures,
                           StringTable strings,
                           AudioSetup audio,
                           Runnable quit,
                           TouchLayout touch,
                           DeveloperMode developer,
                           Saves saves,
                           MenuScenes menus,
                           PlayPointer pointer,
                           TouchSafeArea safeArea,
                           PassageWorkers workers)
{
    /**
     * Create the services without workers.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @param strings The texts of the player.
     * @param audio The audio of the launcher.
     * @param quit Called when the player confirms to quit.
     * @param touch The layout of the touch controls of the first player, {@code null} for none.
     * @param development {@code true} for a development build: the debug view is drawn, the test level is played.
     * @param saves The saves of the user, {@code null} for none.
     * @param menus The scenes of the menu, {@code null} for none.
     * @param pointer The mouse to hold, {@code null} for none.
     */
    public PlayServices(Resources resources,
                        TextureStore textures,
                        StringTable strings,
                        AudioSetup audio,
                        Runnable quit,
                        TouchLayout touch,
                        boolean development,
                        Saves saves,
                        MenuScenes menus,
                        PlayPointer pointer)
    {
        this(resources,
             textures,
             strings,
             audio,
             quit,
             touch,
             development ? DeveloperMode.DEVELOPMENT : DeveloperMode.OFF,
             saves,
             menus,
             pointer,
             null,
             null);
    }

    /**
     * Create the services without a mouse to hold.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @param strings The texts of the player.
     * @param audio The audio of the launcher.
     * @param quit Called when the player confirms to quit.
     * @param touch The layout of the touch controls of the first player, {@code null} for none.
     * @param development {@code true} for a development build: the debug view is drawn, the test level is played.
     * @param saves The saves of the user, {@code null} for none.
     * @param menus The scenes of the menu, {@code null} for none.
     */
    public PlayServices(Resources resources,
                        TextureStore textures,
                        StringTable strings,
                        AudioSetup audio,
                        Runnable quit,
                        TouchLayout touch,
                        boolean development,
                        Saves saves,
                        MenuScenes menus)
    {
        this(resources, textures, strings, audio, quit, touch, development, saves, menus, null);
    }

    /**
     * Create the services without menus.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @param strings The texts of the player.
     * @param audio The audio of the launcher.
     * @param quit Called when the player confirms to quit.
     * @param touch The layout of the touch controls of the first player, {@code null} for none.
     * @param development {@code true} for a development build: the debug view is drawn, the test level is played.
     * @param saves The saves of the user, {@code null} for none.
     */
    public PlayServices(Resources resources,
                        TextureStore textures,
                        StringTable strings,
                        AudioSetup audio,
                        Runnable quit,
                        TouchLayout touch,
                        boolean development,
                        Saves saves)
    {
        this(resources, textures, strings, audio, quit, touch, development, saves, null);
    }

    /**
     * Create the services without saves.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @param strings The texts of the player.
     * @param audio The audio of the launcher.
     * @param quit Called when the player confirms to quit.
     * @param touch The layout of the touch controls of the first player, {@code null} for none.
     * @param development {@code true} for a development build: the debug view is drawn, the test level is played.
     */
    public PlayServices(Resources resources,
                        TextureStore textures,
                        StringTable strings,
                        AudioSetup audio,
                        Runnable quit,
                        TouchLayout touch,
                        boolean development)
    {
        this(resources, textures, strings, audio, quit, touch, development, null);
    }

    /**
     * Create the services of a start: what the launcher gives and what the game created for it.
     * 
     * @param setup What only the game knows of its start: its touch layout and the build.
     * @param resources The resources of the game.
     * @param textures The texture store of the renderer.
     * @param strings The texts of the player.
     * @param audio The audio of the launcher.
     * @param quit Called when the player confirms to quit.
     * @param saves The options and the saves of the user.
     * @return The services, without menus.
     */
    static PlayServices of(GameSetup setup,
                           Resources resources,
                           TextureStore textures,
                           StringTable strings,
                           AudioSetup audio,
                           Runnable quit,
                           Saves saves)
    {
        return new PlayServices(resources,
                                textures,
                                strings,
                                audio,
                                quit,
                                setup.touch(),
                                setup.developer(),
                                saves,
                                null,
                                null,
                                null,
                                null);
    }

    /**
     * Tell if the game is a development build.
     * 
     * @return {@code true} for the test level in place of the story.
     */
    public boolean development()
    {
        return developer.isDevelopment();
    }

    /**
     * Get the services with other resources, for a stage whose files are made before its play.
     * 
     * @param other The resources.
     * @return The services.
     */
    public PlayServices withResources(Resources other)
    {
        return new PlayServices(other,
                                textures,
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                pointer,
                                safeArea,
                                null);
    }

    /**
     * Get the services for a play whose frame may have several pixels for one of its picture
     * ({@link #setDensity(int)}).
     * 
     * @return The services, their texture store a {@link DenseTextures}.
     */
    PlayServices withDensity()
    {
        return new PlayServices(resources,
                                new DenseTextures(textures),
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                pointer,
                                safeArea,
                                workers);
    }

    /**
     * Tell if the frame may have several pixels for one of the picture.
     * 
     * @return {@code true} for the services of {@link #withDensity()}.
     */
    boolean hasDensity()
    {
        return textures instanceof DenseTextures;
    }

    /**
     * Set the pixels of the frame for one of the picture, for the colours of its lines. Nothing for services without
     * density, whose frame has one pixel for one.
     * 
     * @param density The pixels, on each axis.
     */
    void setDensity(int density)
    {
        if (textures instanceof final DenseTextures dense)
        {
            dense.setDensity(density);
        }
    }

    /**
     * Get the services for the load of a stage, whose textures are sent to the graphics card at its end
     * ({@link #sendTextures()}).
     * 
     * @return The services, their texture store a {@link StageUploads}.
     */
    PlayServices withUploads()
    {
        return new PlayServices(resources,
                                new StageUploads(textures),
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                pointer,
                                safeArea,
                                workers);
    }

    /**
     * Send the textures made by the load of a stage to the graphics card. Nothing for services other than those of
     * {@link #withUploads()}.
     */
    void sendTextures()
    {
        if (textures instanceof final StageUploads uploads)
        {
            uploads.prepareAll();
        }
    }

    /**
     * Get the services with other texts, after a change of the language.
     * 
     * @param other The texts.
     * @return The services.
     */
    public PlayServices withStrings(StringTable other)
    {
        return new PlayServices(resources,
                                textures,
                                other,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                pointer,
                                safeArea,
                                workers);
    }

    /**
     * Get the services with other touch controls, after a change of their size or side.
     * 
     * @param other The layout, {@code null} for none.
     * @return The services.
     */
    public PlayServices withTouch(TouchLayout other)
    {
        return new PlayServices(resources,
                                textures,
                                strings,
                                audio,
                                quit,
                                other,
                                developer,
                                saves,
                                menus,
                                pointer,
                                safeArea,
                                workers);
    }

    /**
     * Get the services with the scenes of the menu.
     * 
     * @param other The scenes, {@code null} for none.
     * @return The services.
     */
    public PlayServices withMenus(MenuScenes other)
    {
        return new PlayServices(resources,
                                textures,
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                other,
                                pointer,
                                safeArea,
                                workers);
    }

    /**
     * Get the services with the mouse held while the hero flies in the cheat mode.
     * 
     * @param other The mouse held, {@code null} for none.
     * @return The services.
     */
    public PlayServices withPointer(PlayPointer other)
    {
        return new PlayServices(resources,
                                textures,
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                other,
                                safeArea,
                                workers);
    }

    /**
     * Get the services with touch controls clear of the gestures of the system.
     * 
     * @param other What the system takes, {@code null} for nothing.
     * @return The services.
     */
    PlayServices withSafeArea(TouchSafeArea other)
    {
        return new PlayServices(resources,
                                textures,
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                pointer,
                                other,
                                workers);
    }

    /**
     * Get the same services with the workers and the log of the platform.
     * 
     * @param other The workers and the log.
     * @return The services.
     */
    PlayServices withWorkers(PassageWorkers other)
    {
        return new PlayServices(resources,
                                textures,
                                strings,
                                audio,
                                quit,
                                touch,
                                developer,
                                saves,
                                menus,
                                pointer,
                                safeArea,
                                other);
    }

    /**
     * Get the workers that read the next stage during a play, and the log.
     * 
     * @return The workers, those of the calling step without any.
     */
    PassageWorkers getWorkers()
    {
        return workers == null ? PassageWorkers.direct() : workers;
    }

    /**
     * Get the options of the pictures of the option "Original game" (requirements V4 and V5,
     * {@link MenuScenes#isOriginalGame()}): with it the 25 pictures per second of the flight, and the flicker of the
     * original on a display of 50 hertz or a multiple of it, never when the rate is not known or without menus; without
     * it the mean of the alternating elements, the rate of the screen and the ambience if the player chose the dynamic
     * effects. The default ones without saves.
     * 
     * @return The options of the pictures.
     */
    public PictureOptions pictureOptions()
    {
        if (saves == null)
        {
            return PictureOptions.DEFAULT;
        }
        final boolean original = isOriginalGame();
        final boolean flicker = original && menus != null && menus.getFeatures().flicker();
        return PictureOptions.of(flicker, original, dynamicEffects());
    }

    /**
     * Tell if the game is the original one: the option "Original game", which the original display forces.
     * 
     * @return {@code true} for the original game.
     */
    private boolean isOriginalGame()
    {
        return menus == null ? saves.getOptions().originalGame() : menus.isOriginalGame();
    }

    /**
     * Tell if the panel shows the level of the sword (requirement S1).
     * 
     * @return {@code true} if the player chose it, {@code false} without saves and in the original game.
     */
    public boolean swordLevel()
    {
        return saves != null && saves.getOptions().swordLevel() && !isOriginalGame();
    }

    /**
     * Tell if the assisted jump is on (requirement P4).
     * 
     * @return {@code true} if the player chose it, {@code false} without saves.
     */
    public boolean assistedJump()
    {
        return saves != null && saves.getOptions().assistedJump();
    }

    /**
     * Tell if the stick pushed up jumps, the option "Joystick" of the original menu (menu.md, "What the values change
     * in the game": 1 button; with 2 buttons only the jump button jumps).
     * 
     * @return {@code true} if the stick up jumps, {@code true} without saves (the original default).
     */
    public boolean jumpWithUp()
    {
        return saves == null || saves.getOptions().jumpWithUp();
    }

    /**
     * Tell if the dynamic effects of the remake are shown: chosen, never in the original game, which the original
     * display forces.
     * 
     * @return {@code true} if the player chose them out of the original game, {@code false} in it or without saves: the
     *         pictures of the original alone.
     */
    public boolean dynamicEffects()
    {
        return saves != null && saves.getOptions().showsDynamicEffects() && !isOriginalGame();
    }

    /**
     * Create the play scene of the launchers, in the original display or in the view of the frame.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @param original {@code true} for the original display: the picture of the play is 280 x 208 at the place of the
     *            Amiga in the frame ({@link com.b3dgs.lionheart.view.OriginalScreen}).
     * @return The scene.
     */
    public Scene createPlay(CommandBuffer frame, ViewSize size, List<Player> players, boolean original)
    {
        return createPlay(frame, size, players, original, development() ? PlaySetup.TEST : PlaySetup.ORIGINAL_STORY);
    }

    /**
     * Create the play scene of a setup: the story and the difficulty the player chose in the menu, or a stage alone.
     * Several players share one view, or have one each in the co-op when they chose it
     * ({@link com.b3dgs.lionheart.save.Options#splitScreen()}).
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index.
     * @param original {@code true} for the original display.
     * @param setup What is played.
     * @return The scene.
     */
    public Scene createPlay(CommandBuffer frame,
                            ViewSize size,
                            List<Player> players,
                            boolean original,
                            PlaySetup setup)
    {
        final boolean split = players.size() > 1 && saves != null && saves.getOptions().splitScreen();
        return new PlayScene(frame, size, players, this, setup, original, split ? ScreenPlan.SPLIT : ScreenPlan.SHARED);
    }
}
