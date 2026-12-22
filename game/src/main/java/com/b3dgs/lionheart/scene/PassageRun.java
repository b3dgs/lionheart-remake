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

import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.stage.SeamLinks;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryRun;

/**
 * The passage of a stage of a story to the one it meets, without interruption (requirement T5, docs/remake/passage.md):
 * the next stage loads from the last checkpoint of the stage on, one piece a step, and replaces it in the same play
 * when a hero takes the exit to it. A stage without such a link, a play of several players and the stages a passage
 * does not start (a ride, a flight, a boss, hints) have none: they end as any other.
 */
final class PassageRun implements AutoCloseable
{
    /** Told when the hero is faster than the load. */
    static final String WAIT = "Passage: the play waits for the load of ";

    /** The services of the launcher. */
    private final PlayServices services;
    /** The game of the story. */
    private final StoryRun run;
    /** The link to the next stage. */
    private final StoryLink link;
    /** The stage played. */
    private final PlayStage stage;
    /** The sounds of the play, {@code null} for none. */
    private final Sounds sounds;
    /** The height of the logical frame. */
    private final int frameHeight;
    /** The order of the last checkpoint of the stage, {@link LevelProgress#NO_ORDER} for none. */
    private final int last;
    /** The load of the next stage, {@code null} until started. */
    private PassageLoad load;
    /** The steps the play waited for the load. */
    private int waited;

    /**
     * Create the passage of the stage played.
     * 
     * @param services The services of the launcher.
     * @param run The game of the story, {@code null} for a stage alone.
     * @param stage The stage played.
     * @param sounds The sounds of the play, {@code null} for none.
     * @param frameHeight The height of the logical frame.
     * @return The passage, {@code null} if the stage has none.
     */
    static PassageRun create(PlayServices services, StoryRun run, PlayStage stage, Sounds sounds, int frameHeight)
    {
        final StoryLink link = run == null ? null : SeamLinks.getSeam(run.getStory(), run.getStage());
        if (link == null || stage.getPlay().getPlayerCount() > 1 || !stage.getPlay().getRules().isPlain())
        {
            return null;
        }
        return new PassageRun(services, run, link, stage, sounds, frameHeight);
    }

    /**
     * Create the passage of the stage played.
     * 
     * @param services The services of the launcher.
     * @param run The game of the story.
     * @param link The link to the next stage.
     * @param stage The stage played.
     * @param sounds The sounds of the play, {@code null} for none.
     * @param frameHeight The height of the logical frame.
     */
    private PassageRun(PlayServices services,
                       StoryRun run,
                       StoryLink link,
                       PlayStage stage,
                       Sounds sounds,
                       int frameHeight)
    {
        super();

        this.services = services;
        this.run = run;
        this.link = link;
        this.stage = stage;
        this.sounds = sounds;
        this.frameHeight = frameHeight;
        last = findLast(stage.getPlay().getStage());
    }

    /**
     * Find the last checkpoint of a stage.
     * 
     * @param stage The stage.
     * @return Its order, {@link LevelProgress#NO_ORDER} if the stage has none.
     */
    private static int findLast(StageLevel stage)
    {
        int last = LevelProgress.NO_ORDER;
        for (final LevelLayer layer : stage.getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                for (final LevelCheckpoint checkpoint : objects.checkpoints())
                {
                    last = Math.max(last, checkpoint.order());
                }
            }
        }
        return last;
    }

    /**
     * Run a step: the load starts once the last checkpoint is passed, then goes on.
     */
    void step()
    {
        if (load != null)
        {
            load.step();
        }
        else if (stage.getPlay().getProgress().getOrder() >= last)
        {
            start();
        }
    }

    /**
     * Start the load of the next stage.
     */
    private void start()
    {
        load = new PassageLoad(services, run.getStory(), getNext(), sounds, stage, frameHeight);
    }

    /**
     * Get the next stage.
     * 
     * @return The key of its stage file.
     */
    private ResourceKey getNext()
    {
        return run.getStory().getStage(link.to()).stage();
    }

    /**
     * Tell if the play must wait for the load, an exit taken: the picture stays the last one, and the log tells it
     * once.
     * 
     * @param exit The exit taken.
     * @return {@code true} while the next stage is not there.
     */
    boolean isAwaited(LevelExit exit)
    {
        if (load == null)
        {
            start();
        }
        final boolean awaited = !load.isReady() && (!load.isRead() || !load.isRefused() && isLeading(exit));
        if (awaited)
        {
            if (waited == 0)
            {
                services.getWorkers().log().log(LogLevel.WARNING, WAIT + getNext().path());
            }
            waited++;
        }
        return awaited;
    }

    /**
     * Tell if an exit leads to the next stage, its files read: it names the level of that stage.
     * 
     * @param exit The exit.
     * @return {@code true} if it does.
     */
    private boolean isLeading(LevelExit exit)
    {
        return load.getStage().getSeam(exit) != null;
    }

    /**
     * Get the steps the play waited for the load.
     * 
     * @return The steps, 0 when the load was faster than the hero.
     */
    int getWaited()
    {
        return waited;
    }

    /**
     * Get the load of the next stage.
     * 
     * @return The load, {@code null} until started.
     */
    PassageLoad getLoad()
    {
        return load;
    }

    /**
     * Get the link of the passage.
     * 
     * @return The link.
     */
    StoryLink getLink()
    {
        return link;
    }

    /**
     * Tell if an exit passes to the next stage now.
     * 
     * @param exit The exit taken.
     * @return {@code true} to cross, {@code false} to end the stage as any other: the exit leads elsewhere, or the
     *         next stage is refused.
     */
    boolean isCrossed(LevelExit exit)
    {
        return load != null && load.isReady() && isLeading(exit);
    }

    /**
     * Change the stage of the play for the next one, the link already followed by the game.
     * 
     * @return The passage of the next stage, {@code null} if it has none.
     */
    PassageRun cross()
    {
        stage.change(load.take());
        return create(services, run, stage, sounds, frameHeight);
    }

    @Override
    public void close()
    {
        if (load != null)
        {
            load.close();
            load = null;
        }
    }
}
