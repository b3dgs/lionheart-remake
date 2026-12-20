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
package com.b3dgs.lionheart.menu;

import java.util.List;

/**
 * The continue screen after a game over with credits left (menu.md, "Continue"): the question, the cursor on YES, a
 * counter from 20 that goes down once a second, the hero that stands up for YES and falls for NO. All in fields of
 * 1/50 second ({@link com.b3dgs.lionheart.core.Scale#RATE}): the first second has 52, the next ones 50, the time out
 * comes at field 1052 and answers NO; after an answer the hero shows his pictures 6 fields each, then 51 fields
 * more go by before the screen fades down.
 */
public final class Continue
{
    /** The counter at the start. */
    public static final int COUNTDOWN = 20;
    /** Fields of the first second (menu.md, 26 passes of 2). */
    public static final int FIRST_SECOND = 52;
    /** Fields of each next second. */
    public static final int SECOND = 50;
    /** Fields a picture of the hero is held after the answer. */
    public static final int PICTURE_FIELDS = 6;
    /** Fields after the pictures of the hero, before the fade down. */
    public static final int HOLD_FIELDS = 51;
    /** Picture of the hero while the question is asked: kneeling. */
    public static final int KNEELING = 2;
    /** Index of the row YES. */
    public static final int YES = 0;
    /** Index of the row NO. */
    public static final int NO = 1;
    /** Pictures of the hero after a YES: standing with the sword up at the end. */
    private static final List<Integer> YES_PICTURES = List.of(KNEELING, 1, 0);
    /** Pictures of the hero after a NO: lying at the end. */
    private static final List<Integer> NO_PICTURES = List.of(KNEELING, 3, 4, 5, 6);

    /** The credits on entry, shown by the screen. */
    private final int credits;
    /** The sound of the tune effect: at each second, after a move of the cursor and on the answer (menu.md). */
    private final Runnable tick;
    /** The page of the question. */
    private MenuPage page;
    /** The counter. */
    private int counter = COUNTDOWN;
    /** Fields since the start, not counting those waited for the release of a direction. */
    private int fields;
    /** Field of the next change of the counter. */
    private int next = FIRST_SECOND;
    /** {@code true} while a direction moved the cursor and is not yet released. */
    private boolean waiting;
    /** The answer, {@code null} while the question is asked. */
    private Boolean answer;
    /** Fields since the answer. */
    private int animation;

    /**
     * Create the screen logic.
     * 
     * @param credits The credits left on entry, from 1.
     * @param tick What to do at each second, after a move of the cursor and on the answer: the tune effect.
     */
    public Continue(int credits, Runnable tick)
    {
        super();

        this.credits = credits;
        this.tick = tick;
    }

    /**
     * Attach the page of the question: its rows are YES and NO, in this order. A move of the cursor plays the tune
     * effect, then the counter waits for the release of the direction (menu.md, "Input", "Continue").
     * 
     * @param page The page.
     */
    public void attach(MenuPage page)
    {
        this.page = page;
        page.setMoved(this::moved);
    }

    /**
     * Tell that the cursor moved: the tune effect, then the wait for the release.
     */
    private void moved()
    {
        waiting = true;
        tick.run();
    }

    /**
     * Get the credits.
     * 
     * @return The credits left on entry.
     */
    public int getCredits()
    {
        return credits;
    }

    /**
     * Answer: the counter is erased, the cursor goes to the answer and is drawn again with the tune effect, the hero
     * starts his pictures (menu.md, "Continue", x_x_opt:00538-005CC).
     * 
     * @param yes {@code true} for YES, {@code false} for NO or a time out.
     */
    public void answer(boolean yes)
    {
        if (answer == null)
        {
            answer = Boolean.valueOf(yes);
            animation = 0;
            tick.run();
            if (page != null)
            {
                page.setCursor(yes ? YES : NO);
            }
        }
    }

    /**
     * Run a field after the page took the input: the counter, or the pictures of the hero after the answer.
     * 
     * @param input What the player did in this field.
     */
    public void step(MenuInput input)
    {
        if (answer != null)
        {
            animation++;
        }
        else if (!waiting || !input.isHeld())
        {
            waiting = false;
            count();
        }
    }

    /**
     * Count a field of the question: at the end of a second the counter goes down.
     */
    private void count()
    {
        fields++;
        if (fields == next)
        {
            tick.run();
            counter--;
            if (counter < 0)
            {
                answer(false);
            }
            else
            {
                next += SECOND;
            }
        }
    }

    /**
     * Get the counter shown.
     * 
     * @return The counter, from 20 to 0, {@code -1} when it is erased by the answer.
     */
    public int getCounter()
    {
        return answer == null ? counter : -1;
    }

    /**
     * Get the picture of the hero.
     * 
     * @return The picture, from 0 to 6.
     */
    public int getHero()
    {
        if (answer == null)
        {
            return KNEELING;
        }
        final List<Integer> pictures = answer.booleanValue() ? YES_PICTURES : NO_PICTURES;
        return pictures.get(Math.min(animation / PICTURE_FIELDS, pictures.size() - 1)).intValue();
    }

    /**
     * Get the answer.
     * 
     * @return {@code true} for YES, {@code false} for NO, {@code null} while the question is asked.
     */
    public Boolean getAnswer()
    {
        return answer;
    }

    /**
     * Tell if the pictures of the hero are over and the screen can fade down.
     * 
     * @return {@code true} 69 fields after a YES, 81 after a NO.
     */
    public boolean isFinished()
    {
        if (answer == null)
        {
            return false;
        }
        final int pictures = answer.booleanValue() ? YES_PICTURES.size() : NO_PICTURES.size();
        return animation >= pictures * PICTURE_FIELDS + HOLD_FIELDS;
    }
}
