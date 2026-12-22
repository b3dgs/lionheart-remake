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
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherValues;
import com.b3dgs.lionheart.save.BestTime;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Saves;

/**
 * A run of the speedrun: one stage of a story set in a difficulty (docs/remake/speedrun.md). At its end its time is
 * kept in the saves if it is the best one, then a text tells the time, the best time before it and whether it is a new
 * best, until a button is pressed. It holds its drawing over the stage loaded ({@link #open(StagePlay, SpeedrunClock,
 * PlayServices, ImageCache)}): call {@link #close()} when the stage is left.
 */
final class Speedrun implements AutoCloseable
{
    /** Steps after the end of the stage where a button does not leave yet: the jump or the stroke of the exit. */
    static final int DELAY = 25;
    /** The actions that leave the end of the run. */
    private static final List<Action> LEAVE = List.of(Actions.JUMP, Actions.ATTACK, Actions.PAUSE, Actions.BACK);
    /** Prefix of the keys of the texts. */
    private static final String PREFIX = "speedrun.";
    /** Key of the text of a new best time. */
    private static final String NEW_BEST = PREFIX + "new-best";

    /** The saves. */
    private final Saves saves;
    /** The texts. */
    private final StringTable strings;
    /** The name of the story set. */
    private final String story;
    /** The id of the stage. */
    private final String stage;
    /** The name of the difficulty. */
    private final String difficulty;
    /** What the end of the run tells, {@code null} until the end. */
    private String text;
    /** The steps since the end of the run. */
    private int waited;
    /** The drawing over the stage loaded, {@code null} for none. */
    private SpeedrunDrawing drawing;

    /**
     * Create a run.
     * 
     * @param saves The saves.
     * @param strings The texts.
     * @param story The name of the story set.
     * @param stage The id of the stage in the story set.
     * @param difficulty The name of the difficulty.
     */
    Speedrun(Saves saves, StringTable strings, String story, String stage, String difficulty)
    {
        super();

        this.saves = saves;
        this.strings = strings;
        this.story = story;
        this.stage = stage;
        this.difficulty = difficulty;
    }

    /**
     * Create the run of what is chosen in the launcher menu.
     * 
     * @param services The services of the launcher, with their saves.
     * @param model The model of the menu.
     * @return The run.
     */
    static Speedrun of(PlayServices services, LauncherModel model)
    {
        return new Speedrun(services.saves(),
                            services.strings(),
                            model.getStory(),
                            model.getStage(),
                            model.getOptions().difficulty());
    }

    /**
     * Load the drawing of the run over a stage.
     * 
     * @param play The play of the stage.
     * @param clock The clock of the play.
     * @param services The services of the launcher.
     * @param cache The images of the stage.
     */
    void open(StagePlay play, SpeedrunClock clock, PlayServices services, ImageCache cache)
    {
        drawing = new SpeedrunDrawing(play, this, clock, services, cache);
    }

    /**
     * Draw the clock and what the end of the run tells.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    void render(CommandBuffer frame)
    {
        drawing.render(frame);
    }

    /**
     * End the run: its time is written if it is the best one.
     * 
     * @param steps The time, steps of the play.
     */
    void end(long steps)
    {
        final BestTimes times = saves.getBestTimes();
        final long before = times.get(story, stage, difficulty);
        final BestTimes after = times.with(new BestTime(story, stage, difficulty, steps));
        final boolean best = !after.equals(times);
        if (best)
        {
            saves.setBestTimes(after);
            saves.write();
        }
        text = createText(steps, before, best);
    }

    /**
     * Create what the end of the run tells.
     * 
     * @param steps The time of the run.
     * @param before The best time before it, {@link BestTimes#NO_TIME} for none.
     * @param best {@code true} if the time of the run is a new best.
     * @return The lines.
     */
    private String createText(long steps, long before, boolean best)
    {
        final StringBuilder lines = new StringBuilder();
        append(lines, "time", steps);
        if (!best)
        {
            append(lines, "best", before);
        }
        else if (before == BestTimes.NO_TIME)
        {
            lines.append(strings.get(NEW_BEST)).append('\n');
            lines.append(strings.get(PREFIX + "first")).append('\n');
        }
        else
        {
            lines.append(strings.get(NEW_BEST)).append('\n');
            append(lines, "before", before);
        }
        return lines.append(strings.get("loading.push")).toString();
    }

    /**
     * Append a line with a time.
     * 
     * @param lines The lines.
     * @param key The end of the key of the text.
     * @param steps The time.
     */
    private void append(StringBuilder lines, String key, long steps)
    {
        strings.append(lines, PREFIX + key, LauncherValues.formatTime(steps)).append('\n');
    }

    /**
     * Tell if the run is ended.
     * 
     * @return {@code true} from the end of the stage.
     */
    boolean isEnded()
    {
        return text != null;
    }

    /**
     * Get what the end of the run tells.
     * 
     * @return The lines, separated by a line feed; {@code null} until the end.
     */
    String getText()
    {
        return text;
    }

    /**
     * Run a step of the end of the run.
     * 
     * @param input The actions of the player.
     * @return {@code true} once a button is pressed, {@value #DELAY} steps after the end at least.
     */
    boolean step(ActionFrame input)
    {
        waited++;
        return waited > DELAY && LEAVE.stream().anyMatch(input::wasPressed);
    }

    @Override
    public void close()
    {
        if (drawing != null)
        {
            drawing.close();
            drawing = null;
        }
    }
}
