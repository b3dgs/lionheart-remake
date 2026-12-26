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
import com.b3dgs.lionheart.menu.LauncherValues;
import com.b3dgs.lionheart.save.BestTime;
import com.b3dgs.lionheart.save.BestTimes;
import com.b3dgs.lionheart.save.Saves;

/**
 * A run of a stage mode whose time counts: its clock is drawn over the play, and at its end its time is kept in the
 * saves if it is the best one, then a text tells it until a button is pressed. What the best time is, and what the text
 * tells, is of each mode. It holds its drawing over the stage loaded ({@link #open(StagePlay, SpeedrunClock,
 * PlayServices, ImageCache)}): call {@link #close()} when the stage is left.
 */
abstract class ModeRun implements AutoCloseable
{
    /** Steps after the end of the stage where a button does not leave yet: the jump or the stroke of its last steps. */
    static final int DELAY = 25;
    /** Key of the text of a time. */
    static final String TIME = "speedrun.time";
    /** Key of the text of the best time. */
    static final String BEST = "speedrun.best";
    /** Key of the text of a new best time. */
    static final String NEW_BEST = "speedrun.new-best";
    /** Key of the text of the best time before the new one. */
    static final String BEFORE = "speedrun.before";
    /** Key of the text without a best time before the new one. */
    static final String FIRST = "speedrun.first";
    /** Key of the text of the button. */
    private static final String PUSH = "loading.push";
    /** The actions that leave the end of the run. */
    private static final List<Action> LEAVE = List.of(Actions.JUMP, Actions.ATTACK, Actions.PAUSE, Actions.BACK);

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
    /** The play of the stage loaded, {@code null} before. */
    private StagePlay played;

    /**
     * Create a run.
     * 
     * @param saves The saves.
     * @param strings The texts.
     * @param story The name of the story set.
     * @param stage The id of the stage in the story set.
     * @param difficulty The name of the difficulty.
     */
    ModeRun(Saves saves, StringTable strings, String story, String stage, String difficulty)
    {
        super();

        this.saves = saves;
        this.strings = strings;
        this.story = story;
        this.stage = stage;
        this.difficulty = difficulty;
    }

    /**
     * Get the times once the run is ended.
     * 
     * @param times The times before.
     * @param time The time of the run.
     * @return The times, the same ones if the time of the run is not a new best.
     */
    abstract BestTimes keep(BestTimes times, BestTime time);

    /**
     * Write what the end of the run tells, one line feed after each line, without the button.
     * 
     * @param lines The lines.
     * @param result The result of the run.
     */
    abstract void write(StringBuilder lines, Result result);

    /**
     * Load the drawing of the run over a stage.
     * 
     * @param play The play of the stage.
     * @param clock The clock of the play.
     * @param services The services of the launcher.
     * @param cache The images of the stage.
     */
    final void open(StagePlay play, SpeedrunClock clock, PlayServices services, ImageCache cache)
    {
        played = play;
        drawing = new SpeedrunDrawing(play, this, clock, services, cache);
    }

    /**
     * Draw the clock and what the end of the run tells.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    final void render(CommandBuffer frame)
    {
        drawing.render(frame);
    }

    /**
     * End the run: its time is written if it is the best one.
     * 
     * @param steps The time, steps of the play.
     * @param won {@code true} at the end of the stage, {@code false} at a death that ends the run.
     */
    final void end(long steps, boolean won)
    {
        final BestTimes times = saves.getBestTimes();
        final long before = times.get(story, stage, difficulty);
        final BestTimes after = keep(times, new BestTime(story, stage, difficulty, steps));
        final boolean best = !after.equals(times);
        if (best)
        {
            saves.setBestTimes(after);
            saves.write();
        }
        final StringBuilder lines = new StringBuilder();
        write(lines, new Result(steps, won, before, best, getWinner()));
        text = lines.append(strings.get(PUSH)).toString();
    }

    /**
     * Get the player who won the duel of the play.
     * 
     * @return The index of the player, {@link PlayArena#NOBODY} for none.
     */
    private int getWinner()
    {
        return played == null || played.getArena() == null ? PlayArena.NOBODY : played.getArena().getWinner();
    }

    /**
     * Write a line with the number of a player as he reads it.
     * 
     * @param lines The lines.
     * @param key The key of the text.
     * @param player The index of the player.
     */
    final void appendPlayer(StringBuilder lines, String key, int player)
    {
        strings.append(lines, key, String.valueOf(player + 1)).append('\n');
    }

    /**
     * Write a line.
     * 
     * @param lines The lines.
     * @param key The key of the text.
     */
    final void append(StringBuilder lines, String key)
    {
        lines.append(strings.get(key)).append('\n');
    }

    /**
     * Write a line with a time.
     * 
     * @param lines The lines.
     * @param key The key of the text.
     * @param steps The time.
     */
    final void append(StringBuilder lines, String key, long steps)
    {
        strings.append(lines, key, LauncherValues.formatTime(steps)).append('\n');
    }

    /**
     * Tell if the run is ended.
     * 
     * @return {@code true} from the end of the stage.
     */
    final boolean isEnded()
    {
        return text != null;
    }

    /**
     * Get what the end of the run tells.
     * 
     * @return The lines, separated by a line feed; {@code null} until the end.
     */
    final String getText()
    {
        return text;
    }

    /**
     * Run a step of the end of the run.
     * 
     * @param inputs The actions of each player.
     * @return {@code true} once a player presses a button, {@value #DELAY} steps after the end at least.
     */
    final boolean step(List<ActionFrame> inputs)
    {
        waited++;
        return waited > DELAY && inputs.stream().anyMatch(input -> LEAVE.stream().anyMatch(input::wasPressed));
    }

    @Override
    public final void close()
    {
        if (drawing != null)
        {
            drawing.close();
            drawing = null;
        }
    }

    /**
     * The result of a run.
     * 
     * @param steps The time, steps of the play.
     * @param won {@code true} at the end of the stage, {@code false} at a death that ended the run.
     * @param before The best time before it, {@link BestTimes#NO_TIME} for none.
     * @param best {@code true} if the time of the run is a new best.
     * @param winner The index of the player who won a duel, {@link PlayArena#NOBODY} for none.
     */
    record Result(long steps, boolean won, long before, boolean best, int winner)
    {
        // Record
    }
}
