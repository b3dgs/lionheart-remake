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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A scene of the menu: a page, then the pages it opens, each shown by a fade down, a change in the dark and a fade up
 * of {@value MenuFade#STEPS} fields (menu.md, "Display and palettes"). The scene reads the actions of the first player
 * ({@link MenuInput}) once per step, at {@link com.b3dgs.lionheart.core.Scale#RATE} steps per second, the 50 fields
 * of the original, and ignores them during a fade. It ends by a choice that fades the screen down, then runs what the
 * choice asked: the scene starts nothing itself, a {@link Runnable} of the game does ({@link #leave(Runnable)}).
 * 
 * <p>
 * The scene asks for a logical frame twice the frame of the play when it starts ({@link MenuFrame#doubled}) and draws
 * for the size applied, the bitmap at its own pixels or at half its size; it gives the frame of the play back when it
 * ends, before the first frame of the scene that follows.
 * </p>
 * 
 * <p>
 * Two screens are special: the continue ({@link #withContinue(Continue, Consumer)}), where the counter and the hero
 * run, and the game over ({@link #withExit(Runnable)}), left by the confirmation.
 * </p>
 */
public final class MenuScene implements Scene, MenuNavigator
{
    /** The context. */
    private final MenuContext context;
    /** Creates the first page. */
    private final Function<MenuNavigator, MenuPage> first;
    /** The pages left by an opening, to come back to. */
    private final Deque<Supplier<MenuPage>> stack = new ArrayDeque<>();
    /** What the player did. */
    private final MenuInput input = new MenuInput();
    /** The fade. */
    private final MenuFade fade = new MenuFade();
    /** Creates the page shown now. */
    private Supplier<MenuPage> current;
    /** The drawing, {@code null} outside the scene. */
    private MenuScreen screen;
    /** The page shown, {@code null} while the screen is black between two pages. */
    private MenuPage page;
    /** What runs when the screen is black, {@code null} for nothing. */
    private Runnable pending;
    /** The logic of the continue, {@code null} on another screen. */
    private Continue continueLogic;
    /** Told the answer of the continue. */
    private Consumer<Boolean> answered;
    /** What a confirmation does on the game over, {@code null} on another screen. */
    private Runnable exit;
    /** Run in each step, {@code null} for none. */
    private Runnable stepped;
    /** The place of the pointer at the last step, to see it move. */
    private double lastX = Double.NaN;
    /** The place of the pointer at the last step. */
    private double lastY = Double.NaN;

    /**
     * Create the scene.
     * 
     * @param context What the scene draws with and reads from.
     * @param first Creates the first page, given the navigator that opens the pages after it.
     */
    public MenuScene(MenuContext context, Function<MenuNavigator, MenuPage> first)
    {
        super();

        this.context = context;
        this.first = first;
    }

    /**
     * Create the continue after a game over: the question with the credits left, the counter, the hero.
     * 
     * @param context What the scene draws with and reads from.
     * @param model The model of the pages.
     * @param credits The credits left on entry, from 1.
     * @param answer Told {@code true} for YES, {@code false} for NO or a time out.
     * @return The scene.
     */
    public static MenuScene continueScene(MenuContext context,
                                          MenuModel model,
                                          int credits,
                                          Consumer<Boolean> answer)
    {
        final Continue logic = new Continue(credits, model.getSound()::ping);
        return new MenuScene(context, navigator -> MenuPages.continuePage(model, logic)).withContinue(logic, answer);
    }

    /**
     * Make this scene the continue: the logic runs after each step of the page, and the answer is told when the hero
     * has shown it and the screen has faded down.
     * 
     * @param logic The logic of the screen.
     * @param answer Told {@code true} for YES, {@code false} for NO or a time out.
     * @return This scene.
     */
    public MenuScene withContinue(Continue logic, Consumer<Boolean> answer)
    {
        continueLogic = logic;
        answered = answer;
        return this;
    }

    /**
     * Make this scene the game over: the confirmation, or a click, fades the screen down and runs the action.
     * 
     * @param action What follows.
     * @return This scene.
     */
    public MenuScene withExit(Runnable action)
    {
        exit = action;
        return this;
    }

    /**
     * Run something in each step of the scene.
     * 
     * @param action What is run.
     * @return This scene.
     */
    public MenuScene withStep(Runnable action)
    {
        stepped = action;
        return this;
    }

    /**
     * Get the page shown.
     * 
     * @return The page, {@code null} while the screen is black between two pages.
     */
    public MenuPage getPage()
    {
        return page;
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

    @Override
    public void open(Supplier<MenuPage> next)
    {
        final Supplier<MenuPage> from = current;
        change(() ->
        {
            stack.push(from);
            show(next);
        });
    }

    @Override
    public void back()
    {
        if (!stack.isEmpty())
        {
            change(() -> show(stack.pop()));
        }
    }

    /**
     * Fade the screen down, then run the action when it is black and fade up.
     * 
     * @param action What changes the page.
     */
    private void change(Runnable action)
    {
        if (pending == null)
        {
            pending = action;
            fade.fadeDown();
        }
    }

    /**
     * Leave the scene: fade the screen down, then run what follows. Nothing is shown after it.
     * 
     * @param action What follows.
     */
    public void leave(Runnable action)
    {
        if (pending == null)
        {
            pending = () ->
            {
                page = null;
                action.run();
            };
            fade.fadeDown();
        }
    }

    /**
     * Show a page.
     * 
     * @param supplier Creates the page.
     */
    private void show(Supplier<MenuPage> supplier)
    {
        current = supplier;
        page = supplier.get();
        fade.fadeUp();
    }

    @Override
    public void enter()
    {
        final ViewSize applied = MenuFrame.ask(context.resize(), context.size());
        screen = new MenuScreen(context.resources(), context.textures(), MenuFrame.of(applied, context.size()));
        show(() -> first.apply(this));
    }

    @Override
    public void update(double stepSeconds)
    {
        if (stepped != null)
        {
            stepped.run();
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
        else if (page != null && fade.getState() == MenuFade.State.SHOWN)
        {
            act();
        }
    }

    /**
     * Run a step of the page that is shown, the fade over.
     */
    private void act()
    {
        final MenuFrame place = screen.getFrame();
        final double x = place.toBitmapX(input.getPointerX());
        final double y = place.toBitmapY(input.getPointerY());
        if (input.isPointerInside()
            && (Double.compare(input.getPointerX(), lastX) != 0 || Double.compare(input.getPointerY(), lastY) != 0))
        {
            page.hover(x, y);
        }
        lastX = input.getPointerX();
        lastY = input.getPointerY();
        if (exit != null)
        {
            if (input.isConfirm() || input.isClicked() || input.isBack())
            {
                leave(exit);
            }
            return;
        }
        page.update(input, x, y);
        if (continueLogic != null)
        {
            continueLogic.step(input);
            if (continueLogic.isFinished())
            {
                final boolean yes = continueLogic.getAnswer().booleanValue();
                leave(() -> answered.accept(Boolean.valueOf(yes)));
            }
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (page != null)
        {
            screen.render(context.frame(), page, fade, continueLogic == null ? -1 : continueLogic.getHero());
        }
    }

    @Override
    public void exit()
    {
        context.resize().apply(context.size());
        if (screen != null)
        {
            screen.close();
            screen = null;
        }
    }
}
