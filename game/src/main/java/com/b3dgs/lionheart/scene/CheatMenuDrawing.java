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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.panel.GridLayout;
import com.b3dgs.lionheart.panel.GridView;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The drawing of the cheat menu ({@link CheatMenu}) over the view of the first player, with the button that opens it.
 * It decides nothing. Call {@link #close()} at the end of the scene.
 */
final class CheatMenuDrawing implements AutoCloseable
{
    /** The key of the text of the button that opens the menu. */
    private static final String TITLE = "cheat.title";
    /** The key of the text of what is on. */
    private static final String ON = "launcher.on";
    /** The key of the text of what is off. */
    private static final String OFF = "launcher.off";

    /** The menu. */
    private final CheatMenu menu;
    /** The services of the launcher. */
    private final PlayServices services;
    /** The drawing of the buttons. */
    private final GridView buttons;
    /** The texts of the page, kept until they change. */
    private final List<String> texts = new ArrayList<>();
    /** The changes of the menu the texts are kept for. */
    private int changes = -1;

    /**
     * Create the drawing.
     * 
     * @param menu The menu.
     * @param services The services of the launcher.
     */
    CheatMenuDrawing(CheatMenu menu, PlayServices services)
    {
        super();

        this.menu = menu;
        this.services = services;
        buttons = new GridView(new ImageCache(services.resources(), services.textures()),
                               services.resources(),
                               services.textures());
    }

    /**
     * Draw the menu, or the button that opens it in a pause.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param play The play.
     */
    void render(CommandBuffer frame, StagePlay play)
    {
        final boolean open = menu.isOpen();
        if (!open && !menu.isOffered(play))
        {
            return;
        }
        final PlayerView view = play.getView(0);
        final GridLayout layout = menu.getLayout(play);
        view.openFront(frame);
        if (open)
        {
            buttons.renderVeil(frame, view.getFront());
            renderPage(frame, play, layout);
        }
        else
        {
            buttons.render(frame, layout, 0, services.strings().get(TITLE), true, false);
        }
        frame.resetViewport();
    }

    /**
     * Draw the buttons of the page.
     * 
     * @param frame The frame.
     * @param play The play.
     * @param layout The places of the buttons.
     */
    private void renderPage(CommandBuffer frame, StagePlay play, GridLayout layout)
    {
        if (changes != menu.getChanges())
        {
            changes = menu.getChanges();
            write(play);
        }
        final boolean on = play.getCheats().isOn();
        final boolean cheats = menu.getPage() == CheatMenu.Page.CHEATS;
        for (int cell = 0; cell < texts.size(); cell++)
        {
            final boolean enabled = !cheats || CheatItem.values()[cell].isEnabled(on);
            buttons.render(frame, layout, cell, texts.get(cell), enabled, cell == menu.getChoice());
        }
    }

    /**
     * Write the texts of the page.
     * 
     * @param play The play.
     */
    private void write(StagePlay play)
    {
        texts.clear();
        if (menu.getPage() == CheatMenu.Page.STAGES)
        {
            for (final String stage : play.getCheats().getStages())
            {
                texts.add(stage.toUpperCase(Locale.ROOT));
            }
            texts.add(services.strings().get(CheatItem.BACK.getKey()));
        }
        else
        {
            for (final CheatItem item : CheatItem.values())
            {
                texts.add(services.strings()
                                  .append(new StringBuilder(), item.getKey(), getValue(play, item))
                                  .toString());
            }
        }
    }

    /**
     * Get the value shown by a button.
     * 
     * @param play The play.
     * @param item The button.
     * @return The value, empty for a button without.
     */
    private String getValue(StagePlay play, CheatItem item)
    {
        final PlayCheats cheats = play.getCheats();
        final Hero hero = PlayCheats.getHero(play, 0);
        return switch (item)
        {
            case MODE -> getSwitch(cheats.isOn());
            case FLIGHT -> getSwitch(cheats.getFlight().isFlying(0));
            case JUMP -> getSwitch(hero != null && hero.getStick().isJumpWithUp());
            case MUSIC -> getSwitch(!cheats.isMusicOff());
            case SOUND -> Integer.toString(cheats.getSound());
            case SKY -> getSwitch(cheats.isSkySwitched());
            case STEP -> getSwitch(cheats.isStepping());
            default -> "";
        };
    }

    /**
     * Get the text of a switch.
     * 
     * @param on {@code true} if on.
     * @return The text.
     */
    private String getSwitch(boolean on)
    {
        return services.strings().get(on ? ON : OFF);
    }

    @Override
    public void close()
    {
        buttons.close();
    }
}
