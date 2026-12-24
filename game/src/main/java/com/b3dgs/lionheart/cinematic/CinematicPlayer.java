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
package com.b3dgs.lionheart.cinematic;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.view.ScreenFade;

/**
 * The player of a cinematic: it steps a timeline at 50 steps per second, starts each scene on its step (its
 * measured frame, or its point of the music, {@link Timeline}), runs the steps of the palette of the scene, its fades
 * of the screen and its script, and skips to the end on a press where the scene tests the button: the screen fades to
 * black by the steps of the part, then the cinematic ends (specs/cinematics.md 4.8, 12). A fade of the screen is the
 * black of a {@link ScreenFade} over the frame, shown at first; the colours stay as they are under it.
 * 
 * <p>
 * The music is not played here: the scene of the game starts it at {@link #getMusicStep()} and stops it at the end.
 * </p>
 */
public final class CinematicPlayer
{
    /** The timeline. */
    private final CinematicFile file;
    /** The pictures. */
    private final PictureTable pictures;
    /** The steps of the scenes. */
    private final Timeline timeline;
    /** The scenes, in order. */
    private final List<Timeline.Entry> entries;
    /** The colours of the screen. */
    private final ScreenColors colors = new ScreenColors();
    /** The credits. */
    private final Credits credits;
    /** {@code true} to add the dynamic effects of the remake to the shots. */
    private final boolean effects;
    /** The song started by the last step, {@link CinematicFile#NONE} for none. */
    private int song = CinematicFile.NONE;
    /** The random numbers. */
    private final RandomSource random;
    /** The shot of the last step. */
    private final Shot shot = new Shot();
    /** The black over the screen. */
    private final ScreenFade screen = new ScreenFade(ScreenFade.State.SHOWN);
    /** The step, -1 before the first. */
    private int step = -1;
    /** The index of the scene shown, -1 before the first. */
    private int index = -1;
    /** The script of the scene shown. */
    private Script script;
    /** The scripts of the scenes before, drawn under, in order. */
    private final List<Script> under = new ArrayList<>();
    /** The step of the press that skips, -1 for none. */
    private int skip = -1;
    /** {@code true} at the end. */
    private boolean finished;

    /**
     * Create the player.
     * 
     * @param file The timeline.
     * @param pictures The pictures of its folder.
     * @param seed The seed of the random numbers.
     */
    public CinematicPlayer(CinematicFile file, PictureTable pictures, long seed)
    {
        this(file, pictures, seed, Set.of(), Credits.NONE);
    }

    /**
     * Create a player at the step before the first, with the flags of the play and the credits.
     * 
     * @param file The timeline.
     * @param pictures The pictures of its folder.
     * @param seed The seed of the random numbers.
     * @param flags The flags of the play, which choose the scenes ({@link Timeline}).
     * @param credits The credits, {@link Credits#NONE} for none.
     */
    public CinematicPlayer(CinematicFile file, PictureTable pictures, long seed, Set<String> flags, Credits credits)
    {
        this(file, pictures, seed, flags, credits, false);
    }

    /**
     * Create a player at the step before the first, with or without the dynamic effects of the remake. The effects
     * change no step and no colour of the cinematic: they are added to the shots ({@link Shot#getEffects()}).
     * 
     * @param file The timeline.
     * @param pictures The pictures of its folder.
     * @param seed The seed of the random numbers.
     * @param flags The flags of the play, which choose the scenes ({@link Timeline}).
     * @param credits The credits, {@link Credits#NONE} for none.
     * @param effects {@code true} to add the dynamic effects of the remake to the shots, {@code false} for the
     *            pictures of the original alone.
     */
    public CinematicPlayer(CinematicFile file,
                           PictureTable pictures,
                           long seed,
                           Set<String> flags,
                           Credits credits,
                           boolean effects)
    {
        super();

        this.file = file;
        this.pictures = pictures;
        this.credits = credits;
        this.effects = effects;
        timeline = new Timeline(file, flags);
        entries = timeline.getEntries();
        random = new RandomSource(seed);
    }

    /**
     * Get a palette: one of the timeline, else that of a picture.
     * 
     * @param name The name.
     * @return The colours, {@code null} for none.
     */
    private int[] getPalette(String name)
    {
        final int[] found = file.getPalette(name);
        if (found == null && pictures.has(name))
        {
            return pictures.get(name).palette();
        }
        return found;
    }

    /**
     * Advance by one step.
     * 
     * @param pressed {@code true} if the button is pressed.
     */
    public void step(boolean pressed)
    {
        if (finished)
        {
            return;
        }
        step++;
        if (skip >= 0)
        {
            fadeOut();
        }
        else if (step >= timeline.getEnd())
        {
            finished = true;
        }
        else
        {
            play(pressed);
            screen.step();
        }
    }

    /**
     * Play the scene of the step.
     * 
     * @param pressed {@code true} if the button is pressed.
     */
    private void play(boolean pressed)
    {
        while (index + 1 < entries.size() && entries.get(index + 1).start() <= step)
        {
            index++;
            final SceneData scene = entries.get(index).scene();
            if (scene.over())
            {
                under.add(script);
            }
            else
            {
                under.clear();
            }
            script = Scripts.create(new ScriptContext(scene,
                                                      pictures,
                                                      this::getPalette,
                                                      colors,
                                                      random,
                                                      credits,
                                                      effects));
            if (scene.song() != CinematicFile.NONE)
            {
                song = scene.song();
            }
        }
        if (index >= 0)
        {
            final Timeline.Entry entry = entries.get(index);
            final int frame = step - entry.shift();
            for (final CinematicFile.Fade fade : entry.scene().fades())
            {
                apply(fade, frame);
            }
            for (final CinematicFile.Cover cover : entry.scene().screen())
            {
                apply(cover, frame);
            }
            script.step(frame);
            if (pressed && entry.scene().isSkippable(frame))
            {
                skip = step;
            }
        }
    }

    /**
     * Apply the step of a fade at a frame, if it has one.
     * 
     * @param fade The fade.
     * @param frame The frame.
     */
    private void apply(CinematicFile.Fade fade, int frame)
    {
        final int time = frame - fade.at();
        if (time < 0 || time % fade.every() != 0 || time / fade.every() >= fade.steps())
        {
            return;
        }
        final int[] target = getPalette(fade.to());
        if (target == null)
        {
            throw new IllegalStateException("No palette " + fade.to());
        }
        final int count = fade.count() == CinematicFile.NONE ? Math.min(target.length, Palettes.COLORS - fade.first())
                                                            : fade.count();
        if (fade.from() != null)
        {
            final int[] start = getPalette(fade.from());
            for (int i = 0; i < fade.steps() - 1 - time / fade.every(); i++)
            {
                Palettes.step(start, target, 0, count);
            }
            colors.set(start, fade.first(), count);
        }
        else if (fade.steps() == 1)
        {
            colors.set(target, fade.first(), count);
        }
        else
        {
            colors.step(target, fade.first(), count);
        }
    }

    /**
     * Start a fade of the screen at its frame: a fade in starts from black, a fade out from the black found.
     * 
     * @param cover The fade of the screen.
     * @param frame The frame.
     */
    private void apply(CinematicFile.Cover cover, int frame)
    {
        if (frame == cover.at())
        {
            if (cover.in())
            {
                screen.hide();
                screen.fadeUp(cover.steps(), cover.every());
            }
            else
            {
                screen.fadeDown(cover.steps(), cover.every());
            }
        }
    }

    /**
     * Run a step of the fade to black after a press, then end: its first level comes {@code skipEvery} frames after
     * the press, from the black found then; the fades of the scene stop at the press.
     */
    private void fadeOut()
    {
        final CinematicFile.Part part = entries.get(index).part();
        final int time = step - skip;
        if (time > part.skipEvery() * part.skipSteps())
        {
            finished = true;
            return;
        }
        if (time == part.skipEvery())
        {
            screen.fadeDown(part.skipSteps(), part.skipEvery());
        }
        if (time >= part.skipEvery())
        {
            screen.step();
        }
    }

    /**
     * Get what the last step shows.
     * 
     * @return The shot, the same object at each call.
     */
    public Shot getShot()
    {
        shot.setStep(step);
        if (index < 0 || finished)
        {
            shot.clear(0, 0);
            return shot;
        }
        final CinematicFile.Part part = entries.get(index).part();
        shot.clear(part.top(), part.lines());
        shot.setColors(colors.get());
        for (final Script before : under)
        {
            before.draw(shot);
        }
        script.draw(shot);
        return shot;
    }

    /**
     * Get the step.
     * 
     * @return The step, from 0 at the first.
     */
    public int getStep()
    {
        return step;
    }

    /**
     * Get the frame of the recording of the original that the step shows.
     * 
     * @return The frame, -1 before the first scene.
     */
    public int getFrame()
    {
        return index < 0 ? -1 : step - entries.get(index).shift();
    }

    /**
     * Run at once the steps before the step of the music, which show nothing: the setup of the intro, 168 black steps
     * while the original drew its text pages (specs/cinematics.md 4.1, "Setup (0-170)"). Out of the original mode the
     * remake does not hold the screen black for them (owner 2026-12-24, docs/game.md, "Intro"): the next step is the
     * one of the music. A cinematic whose music starts at its first step, as the extro, keeps all its steps.
     * 
     * @return The steps run.
     */
    public int skipLeadIn()
    {
        int count = 0;
        while (step + 1 < getMusicStep() && !finished)
        {
            step(false);
            count++;
        }
        return count;
    }

    /**
     * Get the step where the music starts.
     * 
     * @return The step.
     */
    public int getMusicStep()
    {
        return timeline.getMusicStep();
    }

    /**
     * Get the timeline.
     * 
     * @return The steps of the scenes.
     */
    public Timeline getTimeline()
    {
        return timeline;
    }

    /**
     * Get the scene shown.
     * 
     * @return The scene, {@code null} before the first.
     */
    public SceneData getScene()
    {
        return index < 0 ? null : entries.get(index).scene();
    }

    /**
     * Get the script of the scene shown.
     * 
     * @return The script, {@code null} before the first.
     */
    Script getScript()
    {
        return script;
    }

    /**
     * Get the black over the screen.
     * 
     * @return The fade of the screen.
     */
    public ScreenFade getScreen()
    {
        return screen;
    }

    /**
     * Get the colours of the screen.
     * 
     * @return The colours.
     */
    public ScreenColors getColors()
    {
        return colors;
    }

    /**
     * Take the song of the music that a scene started by the last steps asks for.
     * 
     * @return The song, {@link CinematicFile#NONE} for none since the last call.
     */
    public int takeSong()
    {
        final int taken = song;
        song = CinematicFile.NONE;
        return taken;
    }

    /**
     * Tell if a press skipped the cinematic.
     * 
     * @return {@code true} once pressed where the scene tests the button.
     */
    public boolean isSkipped()
    {
        return skip >= 0;
    }

    /**
     * Tell if the cinematic ended.
     * 
     * @return {@code true} at the end, or once faded out after a press.
     */
    public boolean isFinished()
    {
        return finished;
    }
}
