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

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.cinematic.CinematicDrawing;
import com.b3dgs.lionheart.cinematic.CinematicFile;
import com.b3dgs.lionheart.cinematic.CinematicOptions;
import com.b3dgs.lionheart.cinematic.CinematicPlayer;
import com.b3dgs.lionheart.cinematic.Credits;
import com.b3dgs.lionheart.cinematic.CreditsLanguage;
import com.b3dgs.lionheart.cinematic.PictureTable;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A cinematic shown as a scene: its player stepped at each update, its music started on its step and stopped at the
 * end, the scene after it shown when it ends or when a press skips it (requirement S3, specs/cinematics.md 12).
 * 
 * <p>
 * The button of the original is tested as held in the intro, as it was: a button held when a scene that tests it
 * starts ends it at once. The extro, entered from the play where the button may be held, takes only a new press. The
 * jump and the attack are the button; a press of the pause, of the back or of the pointer skips too. The scenes start
 * the other songs of the module of the music ({@link CinematicPlayer#takeSong()}).
 * </p>
 * 
 * <p>
 * The dynamic effects of the remake ({@link CinematicEffects}) are asked at the entry: chosen, the shots hold them and
 * the drawing gives them to the renderer; else the cinematic is the original one.
 * </p>
 * 
 * <p>
 * At the entry the scene asks for the logical frame it was created for ({@link MenuScenes#getSceneSize(ViewSize)}): 320
 * x 240 in the view of the original, whose play is 280 x 208. Out of the original mode
 * ({@link MenuScenes#isOriginalMode()}) the black steps before the music are run at the entry
 * ({@link CinematicPlayer#skipLeadIn()}); the original mode shows them, as the original.
 * </p>
 */
public final class CinematicScene implements Scene
{
    /** The intro: started by the menu, its button tested as held (specs/cinematics.md 2.1, 12). */
    private static final Program INTRO = new Program(CinematicFile.INTRO,
                                                     "cinematics/intro/",
                                                     Tracks.introSong(),
                                                     Set.of(),
                                                     null,
                                                     true);
    /** The folder of the extro. */
    private static final String EXTRO = "cinematics/extro/";
    /** The flag of the ending with the amulet. */
    private static final String AMULET = "amulet";
    /** The flag of the ending without the amulet. */
    private static final String NO_AMULET = "no-amulet";

    /** The services, those of the menu at the time. */
    private final Supplier<PlayServices> services;
    /** The frame. */
    private final CommandBuffer frame;
    /** The logical size of the frame. */
    private final ViewSize size;
    /** The input of the first player. */
    private final InputState input;
    /** Switches to a scene. */
    private final Consumer<Scene> switcher;
    /** Creates the scene after the cinematic. */
    private final Supplier<Scene> next;
    /** The cinematic played. */
    private final Program program;
    /** The dynamic effects. */
    private final CinematicEffects effects;
    /** The player, created at the entry. */
    private CinematicPlayer player;
    /** The drawing, created at the entry. */
    private CinematicDrawing drawing;
    /** The music playing, {@code null} before it starts. */
    private Sounds sounds;
    /** {@code true} once the next scene is asked. */
    private boolean left;

    /**
     * Create the scene.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @param next Creates the scene after the cinematic.
     */
    CinematicScene(Supplier<PlayServices> services,
                          CommandBuffer frame,
                          ViewSize size,
                          InputState input,
                          Consumer<Scene> switcher,
                          Supplier<Scene> next)
    {
        this(services, frame, size, input, switcher, next, INTRO);
    }

    /**
     * Create the scene of a cinematic.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @param next Creates the scene after the cinematic.
     * @param program The cinematic played.
     */
    public CinematicScene(Supplier<PlayServices> services,
                          CommandBuffer frame,
                          ViewSize size,
                          InputState input,
                          Consumer<Scene> switcher,
                          Supplier<Scene> next,
                          Program program)
    {
        this(services, frame, size, input, switcher, next, program, CinematicEffects.NONE);
    }

    /**
     * Create the scene of a cinematic, with the dynamic effects of the remake.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @param next Creates the scene after the cinematic.
     * @param program The cinematic played.
     * @param effects The dynamic effects, shown if the player chose them when the scene is entered.
     */
    public CinematicScene(Supplier<PlayServices> services,
                          CommandBuffer frame,
                          ViewSize size,
                          InputState input,
                          Consumer<Scene> switcher,
                          Supplier<Scene> next,
                          Program program,
                          CinematicEffects effects)
    {
        super();

        this.services = services;
        this.frame = frame;
        this.size = size;
        this.input = input;
        this.switcher = switcher;
        this.next = next;
        this.program = program;
        this.effects = effects;
    }

    /**
     * Create the factory of the intro for {@link MenuScenes#setIntro(Function)}.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @return The factory, given the scene after the intro.
     */
    static Function<Supplier<Scene>, Scene> intro(Supplier<PlayServices> services,
                                                         CommandBuffer frame,
                                                         ViewSize size,
                                                         InputState input,
                                                         Consumer<Scene> switcher)
    {
        return intro(services, frame, size, input, switcher, CinematicEffects.NONE);
    }

    /**
     * Create the factory of the intro for {@link MenuScenes#setIntro(Function)}, with the dynamic effects of the
     * remake.
     * 
     * @param services The services, those of the menu at the time.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @param effects The dynamic effects.
     * @return The factory, given the scene after the intro.
     */
    public static Function<Supplier<Scene>, Scene> intro(Supplier<PlayServices> services,
                                                         CommandBuffer frame,
                                                         ViewSize size,
                                                         InputState input,
                                                         Consumer<Scene> switcher,
                                                         CinematicEffects effects)
    {
        return next -> new CinematicScene(services, frame, size, input, switcher, next, INTRO, effects);
    }

    /**
     * Get the extro of the ending with the amulet (specs/cinematics.md 2.2, 11), the credits after it.
     * 
     * @return The extro.
     */
    public static Program extroWithAmulet()
    {
        return extro(AMULET);
    }

    /**
     * Get the extro of the ending without the amulet (specs/cinematics.md 2.2, 11), the credits after it.
     * 
     * @return The extro.
     */
    public static Program extroWithoutAmulet()
    {
        return extro(NO_AMULET);
    }

    /**
     * Get the extro of an ending.
     * 
     * @param flag The flag of the ending.
     * @return The extro.
     */
    private static Program extro(String flag)
    {
        return new Program(CinematicFile.EXTRO,
                           EXTRO,
                           Tracks.extroSong(),
                           Set.of(flag),
                           Credits.EXTRO,
                           false);
    }

    /**
     * Create the factory of the extro for {@link MenuScenes#setExtro(Function)}: the ending is the one of the last
     * story ended ({@link MenuScenes#hasAmulet()}).
     * 
     * @param menus The scenes of the menu.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @return The factory, given the scene after the extro.
     */
    static Function<Supplier<Scene>, Scene> extro(MenuScenes menus,
                                                         CommandBuffer frame,
                                                         ViewSize size,
                                                         InputState input,
                                                         Consumer<Scene> switcher)
    {
        return extro(menus, frame, size, input, switcher, CinematicEffects.NONE);
    }

    /**
     * Create the factory of the extro for {@link MenuScenes#setExtro(Function)}, with the dynamic effects of the
     * remake: its scenes name none yet.
     * 
     * @param menus The scenes of the menu.
     * @param frame The frame.
     * @param size The logical size of the frame.
     * @param input The input of the first player.
     * @param switcher Switches to a scene.
     * @param effects The dynamic effects.
     * @return The factory, given the scene after the extro.
     */
    public static Function<Supplier<Scene>, Scene> extro(MenuScenes menus,
                                                         CommandBuffer frame,
                                                         ViewSize size,
                                                         InputState input,
                                                         Consumer<Scene> switcher,
                                                         CinematicEffects effects)
    {
        return next -> new CinematicScene(menus::getServices,
                                          frame,
                                          size,
                                          input,
                                          switcher,
                                          next,
                                          menus.hasAmulet() ? extroWithAmulet() : extroWithoutAmulet(),
                                          effects);
    }

    /**
     * Tell if the button of the original or a skip is pressed.
     * 
     * @return {@code true} if pressed.
     */
    private boolean isPressed()
    {
        final boolean button;
        if (program.held())
        {
            button = input.isDown(Actions.JUMP) || input.isDown(Actions.ATTACK);
        }
        else
        {
            button = input.wasPressed(Actions.JUMP) || input.wasPressed(Actions.ATTACK);
        }
        final boolean other = input.wasPressed(Actions.PAUSE) || input.wasPressed(Actions.BACK);
        return button || other || input.getPressedCode() == PointerButton.LEFT;
    }

    /**
     * Get the player.
     * 
     * @return The player, {@code null} before the entry.
     */
    CinematicPlayer getPlayer()
    {
        return player;
    }

    /**
     * Load credits in the language of the player: with the additions of the remake, except in the
     * original game.
     * 
     * @param current The services.
     * @param credits The credits of the original, {@code null} for none.
     * @return The credits, {@link Credits#NONE} for none.
     */
    static Credits loadCredits(PlayServices current, ResourceKey credits)
    {
        if (credits == null)
        {
            return Credits.NONE;
        }
        final boolean additions = current.menus() == null || !current.menus().isOriginalGame();
        return Credits.load(current.resources(), credits)
                      .with(CreditsLanguage.load(current.resources(), current.strings().getLanguage()), additions);
    }

    @Override
    public void enter()
    {
        final PlayServices current = services.get();
        if (current.menus() != null)
        {
            current.menus().resizeFrame(size);
        }
        final PictureTable pictures = PictureTable.load(current.resources(), program.folder());
        final boolean shown = effects.isShown();
        player = new CinematicPlayer(CinematicFile.load(current.resources(), program.timeline()),
                                     pictures,
                                     System.nanoTime(),
                                     program.flags(),
                                     loadCredits(current, program.credits()),
                                     CinematicOptions.of(shown, size.width()));
        if (current.menus() == null || !current.menus().isOriginalMode())
        {
            player.skipLeadIn();
        }
        drawing = new CinematicDrawing(current.resources(),
                                       current.textures(),
                                       pictures,
                                       size.height(),
                                       shown ? effects.renderer() : null);
    }

    @Override
    public void update(double stepSeconds)
    {
        input.advance();
        player.step(isPressed());
        if (player.getStep() == player.getMusicStep())
        {
            sounds = services.get().audio().createSounds();
            sounds.play(program.track());
        }
        final int song = player.takeSong();
        if (song != CinematicFile.NONE && sounds != null)
        {
            sounds.play(new Track(program.track().module(), song));
        }
        if (player.isFinished() && !left)
        {
            left = true;
            switcher.accept(next.get());
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        drawing.render(frame, player.getShot(), services.get().strings(), size.width());
    }

    @Override
    public void exit()
    {
        if (sounds != null)
        {
            sounds.close();
            sounds = null;
        }
        if (drawing != null)
        {
            drawing.close();
            drawing = null;
        }
    }

    /**
     * A cinematic and how it is played.
     * 
     * @param timeline The timeline.
     * @param folder The folder of the pictures, ending with a slash.
     * @param track The music, started on the step of the timeline; the scenes start the other songs of its module.
     * @param flags The flags of the play, which choose the scenes.
     * @param credits The credits, {@code null} for none.
     * @param held {@code true} when the button skips as held, as the original tests it (the intro); {@code false}
     *            when only a new press skips (the extro, entered from the play with the button maybe held).
     */
    public record Program(ResourceKey timeline,
                          String folder,
                          Track track,
                          Set<String> flags,
                          ResourceKey credits,
                          boolean held)
    {
        /**
         * Check the cinematic.
         * 
         * @param timeline The timeline.
         * @param folder The folder of the pictures, ending with a slash.
         * @param track The music, started on the step of the timeline.
         * @param flags The flags of the play, which choose the scenes.
         * @param credits The credits, {@code null} for none.
         * @param held {@code true} when the button skips as held, {@code false} when only a new press skips.
         */
        public Program
        {
            flags = Set.copyOf(flags);
        }
    }
}
