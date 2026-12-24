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

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.LoadingFade;
import com.b3dgs.lionheart.panel.LoadingPicture;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.stage.StageRules;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The loading picture of a stage, with its story, until the fire button (game-loop.md, "Load of a stage", step 3.2):
 * the picture and its text fade in before the files of the stage are loaded, then the picture waits for the button,
 * so the stage is loaded once the picture is shown ({@link #isLoadTime()}, owner 2026-12-21). Its fades step with the
 * play scene, the jump or the attack of the first player is the button. It has its own pictures, so it is shown
 * before the stage exists. Call {@link #close()} at the end.
 */
final class PlayLoading implements AutoCloseable
{
    /** The picture. */
    private final LoadingPicture picture;
    /** Its fades. */
    private final LoadingFade fade = new LoadingFade();

    /**
     * Load the picture of a stage.
     * 
     * @param services The services of the launcher.
     * @param rules The rules of the stage, with its picture.
     * @param size The size of the frame.
     */
    PlayLoading(PlayServices services, StageRules rules, ViewSize size)
    {
        super();

        picture = new LoadingPicture(rules.loading(),
                                     rules.world(),
                                     size.height(),
                                     new ImageCache(services.resources(), services.textures()),
                                     services.textures(),
                                     services.resources(),
                                     services.strings());
    }

    /**
     * Create the loading picture of a stage, before the stage is loaded.
     * 
     * @param services The services of the launcher.
     * @param start How the stage starts.
     * @param size The size of the frame.
     * @return The picture, {@code null} if the stage shows none ({@link #getPictureRules(Resources, StageStart)}).
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    static PlayLoading create(PlayServices services, StageStart start, ViewSize size)
    {
        final StageRules rules = getPictureRules(services.resources(), start);
        return rules == null ? null : new PlayLoading(services, rules, size);
    }

    /**
     * Get the rules of a stage that shows a loading picture, read before the stage is loaded: a stage file with a
     * picture, not started at the entry {@value StageProgress#AMULET} (the return with the amulet shows none).
     * 
     * @param resources The resources of the game.
     * @param start How the stage starts.
     * @return The rules, {@code null} if the stage shows no picture.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    static StageRules getPictureRules(Resources resources, StageStart start)
    {
        final StageFile file = StageFile.load(resources, start.stage());
        if (file.rules().loading() == null
            || start.amulet() && hasAmulet(file.loadLevel(resources, file.getDifficultyOrFirst(start.levels()))))
        {
            return null;
        }
        return file.rules();
    }

    /**
     * Tell if a level has the entry {@value StageProgress#AMULET}, where the heroes start with the amulet.
     * 
     * @param level The level.
     * @return {@code true} if it has it.
     */
    private static boolean hasAmulet(Level level)
    {
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects && hasAmulet(objects))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell if a layer of objects has the entry {@value StageProgress#AMULET}.
     * 
     * @param objects The layer of objects.
     * @return {@code true} if it has it.
     */
    private static boolean hasAmulet(ObjectLayer objects)
    {
        for (final LevelEntry entry : objects.entries())
        {
            if (StageProgress.AMULET.equals(entry.name()))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Run a step: the fades, the button while it waits (the original mode).
     * 
     * @param input The actions of the first player.
     * @return {@code true} once the picture has faded out.
     */
    boolean step(ActionFrame input)
    {
        if (input.wasPressed(Actions.ATTACK) || input.wasPressed(Actions.JUMP))
        {
            fade.stepPressed();
        }
        else
        {
            fade.step();
        }
        return fade.isDone();
    }

    /**
     * Go on as soon as the stage is loaded, out of the original mode: the text fades out from the next step, without
     * the wait for the button of the original (owner 2026-12-24, docs/game.md, "Loading window").
     */
    void leave()
    {
        fade.leave();
    }

    /**
     * Tell if the picture and its text are in: the time to load the files of the stage (game-loop.md, "Load of a
     * stage", step 3.2).
     * 
     * @return {@code true} from the end of the fade in of the text.
     */
    boolean isLoadTime()
    {
        return fade.getPhase().compareTo(LoadingFade.Phase.WAIT) >= 0;
    }

    /**
     * Draw the picture, centred in the frame at its logical size.
     * 
     * @param frame The frame.
     */
    void render(CommandBuffer frame)
    {
        picture.render(frame, fade, frame.getLogicalWidth(), frame.getLogicalHeight());
    }

    @Override
    public void close()
    {
        picture.close();
    }
}
