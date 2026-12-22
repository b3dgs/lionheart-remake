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

import java.util.function.Supplier;

import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The launcher menu, the first scene of the game: the player chooses what is played and sets the options, in panels
 * ({@link LauncherPanels}), then starts. As the other scenes of the menu, it asks for a logical frame twice the frame
 * of the play when it starts ({@link MenuFrame#doubled}), and again at each step while the platform refuses it, draws
 * for the size applied ({@link LauncherLayout}), reads
 * the actions of the first player once per step ({@link MenuInput}) and ignores them during a fade; the screen fades
 * up at the start and down before the scene is left ({@link #leave(Runnable)}), in {@value MenuFade#STEPS} steps. A
 * panel opens another one at once, without a fade.
 * 
 * <p>
 * When it ends, the scene gives back the frame of the play as it is then: the view chosen in the options may have
 * changed it.
 * </p>
 */
public final class LauncherScene implements Scene
{
    /** The context. */
    private final MenuContext context;
    /** The model of the panels. */
    private final LauncherModel model;
    /** Gives the frame of the play when the scene ends. */
    private final Supplier<ViewSize> play;
    /** What the player did. */
    private final MenuInput input = new MenuInput();
    /** The fade. */
    private final MenuFade fade = new MenuFade();
    /** The panel shown and its cursor, {@code null} outside the scene. */
    private LauncherPage page;
    /** The drawing, {@code null} outside the scene. */
    private LauncherScreen screen;
    /** What runs when the screen is black, {@code null} for nothing. */
    private Runnable pending;
    /** {@code true} once the scene is left: nothing is drawn any more. */
    private boolean left;
    /** {@code true} if the pointer was on the frame at the last step of the panel: only then can it be seen to move. */
    private boolean tracked;
    /** The place of the pointer at the last step, to see it move. */
    private double lastX;
    /** The place of the pointer at the last step. */
    private double lastY;

    /**
     * Create the scene.
     * 
     * @param context What the scene draws with and reads from; its size is the frame of the play when the scene starts.
     * @param model The model of the panels.
     * @param play Gives the frame of the play when the scene ends.
     */
    public LauncherScene(MenuContext context, LauncherModel model, Supplier<ViewSize> play)
    {
        super();

        this.context = context;
        this.model = model;
        this.play = play;
    }

    /**
     * Create the scene in a frame of the play that never changes.
     * 
     * @param context What the scene draws with and reads from.
     * @param model The model of the panels.
     */
    public LauncherScene(MenuContext context, LauncherModel model)
    {
        this(context, model, context::size);
    }

    /**
     * Get the model of the panels.
     * 
     * @return The model.
     */
    public LauncherModel getModel()
    {
        return model;
    }

    /**
     * Get the panel shown and its cursor.
     * 
     * @return The page, {@code null} outside the scene.
     */
    public LauncherPage getPage()
    {
        return page;
    }

    /**
     * Get the drawing.
     * 
     * @return The screen, {@code null} outside the scene.
     */
    public LauncherScreen getScreen()
    {
        return screen;
    }

    /**
     * Get the fade.
     * 
     * @return The fade of the screen.
     */
    public MenuFade getFade()
    {
        return fade;
    }

    /**
     * Tell if the scene was left.
     * 
     * @return {@code true} once the screen has faded down and what follows has run.
     */
    public boolean isLeft()
    {
        return left;
    }

    /**
     * Leave the scene: fade the screen down, then run what follows. Nothing is shown after it.
     * 
     * @param action What follows.
     */
    public void leave(Runnable action)
    {
        if (pending == null && !left)
        {
            pending = () ->
            {
                left = true;
                action.run();
            };
            fade.fadeDown();
        }
    }

    @Override
    public void enter()
    {
        final ViewSize applied = context.resize().apply(MenuFrame.doubled(context.size()));
        final LauncherLayout layout = LauncherLayout.of(applied, context.size());
        screen = new LauncherScreen(context.resources(), context.textures(), layout);
        page = new LauncherPage(LauncherPanels.first(model));
        page.setMoved(model.getSound()::ping);
        page.setClosed(model::write);
        left = false;
        fade.fadeUp();
    }

    /**
     * Ask again for the frame of the menu in high resolution while the platform refuses it: the launcher menu is the
     * first scene, entered before the platform knows the size of its screen or window, which may also grow later.
     * Once the size is applied, the screen is drawn for it.
     */
    private void askFrame()
    {
        final ViewSize applied = context.resize().apply(MenuFrame.doubled(context.size()));
        final LauncherLayout layout = LauncherLayout.of(applied, context.size());
        if (layout.isFull())
        {
            screen.close();
            screen = new LauncherScreen(context.resources(), context.textures(), layout);
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        if (!left && !screen.getLayout().isFull())
        {
            askFrame();
        }
        context.input().advance();
        input.read(context.input());
        fade.step();
        if (pending != null)
        {
            if (fade.getState() == MenuFade.State.BLACK)
            {
                final Runnable action = pending;
                pending = null;
                action.run();
            }
        }
        else if (!left && fade.getState() == MenuFade.State.SHOWN)
        {
            act();
        }
    }

    /**
     * Run a step of the panel that is shown, the fade over: the cursor follows the pointer when it moves, then the
     * panel acts. A pointer that rests on a row when the panel appears, or that comes on the frame, leaves the cursor
     * where it is: a click still acts on the row under it.
     */
    private void act()
    {
        final LauncherPlan plan = screen.plan(page.getPanel());
        final boolean inside = input.isPointerInside();
        if (inside && tracked && isMoved())
        {
            page.settle(plan);
            page.hover(plan, input.getPointerX(), input.getPointerY());
        }
        tracked = inside;
        lastX = input.getPointerX();
        lastY = input.getPointerY();
        page.update(input, plan);
        page.settle(screen.plan(page.getPanel()));
    }

    /**
     * Tell if the pointer moved since the last step of the panel.
     * 
     * @return {@code true} if its place changed.
     */
    private boolean isMoved()
    {
        return Double.compare(input.getPointerX(), lastX) != 0 || Double.compare(input.getPointerY(), lastY) != 0;
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (screen != null && !left)
        {
            screen.render(context.frame(), page, fade);
        }
    }

    @Override
    public void exit()
    {
        context.resize().apply(play.get());
    }

    @Override
    public void dispose()
    {
        if (screen != null)
        {
            screen.close();
            screen = null;
        }
    }
}
