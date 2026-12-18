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
import java.util.Map;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.fight.Fights;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.panel.Panel;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The play of one stage, without drawing: the world of the {@link Simulation}, the collision of the tiles of its
 * level, a hero per player at the start of the level, the actors of its placement, the fight and its restart after a
 * death, a camera of the original per player ({@link StageCamera}) placing the view of the player, a panel per player,
 * the sounds, the pause and the prompt to quit. The play scene draws it, the playtests and the tests step it.
 * 
 * <p>
 * A step: the prompts read the actions of every player; unless a prompt is shown, the simulation steps (the cameras of
 * the views at {@link #CAMERA_SLOT}, after the stage rules), the sounds step, then each player whose death is over
 * restarts at the start of the level. Each player has his own hero, stock, camera and panel: nothing is shared but the
 * world.
 * </p>
 */
public final class StagePlay implements AutoCloseable
{
    /** Slot of the cameras of the views, after the stage rules. */
    public static final int CAMERA_SLOT = Slots.STAGE + 500;
    /** Separator of the counts of an error. */
    private static final String FOR = " for ";
    /** Pixels of a 16.16 position. */
    private static final int FRACTION = 16;

    /** The world of the play. */
    private final Simulation simulation;
    /** The files of the stage. */
    private final StageLevel stage;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** The fight. */
    private final Fights fights;
    /** The hero of each player. */
    private final long[] ids;
    /** The view of each player. */
    private final List<PlayerView> views;
    /** The camera of the original of each player. */
    private final List<StageCamera> cameras = new ArrayList<>();
    /** The panel of each player. */
    private final List<Panel> panels = new ArrayList<>();
    /** The prompts. */
    private final PlayPrompts prompts = new PlayPrompts();
    /** The restarts of each player. */
    private final int[] restarts;
    /** The music of the stage, {@code null} for none. */
    private final Track music;
    /** The sounds, {@code null} for none. */
    private Sounds sounds;

    /**
     * Create the play of a stage, the heroes at its start.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene, for the tilesets of the level.
     * @param setup The stage and its objects.
     * @param players The players, by index, one view each.
     * @param views The view of each player.
     * @param strings The texts of the panel.
     * @throws IllegalArgumentException If there is not one view per player.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public StagePlay(Resources resources,
                     SheetGroup group,
                     PlaySetup setup,
                     List<Player> players,
                     List<PlayerView> views,
                     StringTable strings)
    {
        super();

        if (views.size() != players.size())
        {
            throw new IllegalArgumentException("One view per player: " + views.size() + FOR + players.size());
        }
        this.views = List.copyOf(views);
        stage = new StageLevel(resources, group, setup.stage());
        simulation = new Simulation(Simulation.DEFAULT_SEED, players);
        stage.setCollision(simulation.getCollision());
        heroes = Heroes.load(simulation, resources);
        heroes.setWaterLine(stage.getWaterLine());
        final ActorCatalog catalog = new ActorCatalog();
        actors = new Actors(simulation, ActorSet.load(resources, setup.enemies(), Map.of(), catalog::getFactory), null);
        actors.getSpawn().setPlacement(PlacementFile.load(resources, setup.placement()));
        fights = Fights.load(simulation, resources, heroes, actors);
        ids = new long[players.size()];
        restarts = new int[players.size()];
        for (int player = 0; player < players.size(); player++)
        {
            ids[player] = heroes.create(player, stage.getStartX(), stage.getStartFeet(), false);
            simulation.addCamera(views.get(player).getCamera());
            cameras.add(new StageCamera(stage.getWidthPixels(), stage.getHeightPixels()));
            final Panel panel = new Panel(simulation.getStock(player), strings);
            panels.add(panel);
            simulation.getEvents().addListener(panel);
        }
        simulation.getWorld().flush();
        for (int player = 0; player < players.size(); player++)
        {
            startCamera(player);
        }
        simulation.getWorld().addSystem(createCameraSystem(), CAMERA_SLOT);
        music = PlaySetup.getMusic(stage.getFile());
    }

    /**
     * Create the system of the cameras: after the stage rules, each camera of the original follows the hero of its
     * player, then places his view.
     * 
     * @return The system.
     */
    private GameSystem createCameraSystem()
    {
        return stepSeconds ->
        {
            for (int player = 0; player < ids.length; player++)
            {
                final Transformable place = simulation.getTransformables().get(ids[player]);
                final Hero hero = heroes.get(ids[player]);
                cameras.get(player).step(getHeroX(place), getHeroY(place), Math.abs(hero.getSpeedX()) <= 0.0, 0, false);
                cameras.get(player).place(views.get(player), stage.getMargin());
            }
        };
    }

    /**
     * Get {@code heroX} of the original.
     * 
     * @param place The place of the hero.
     * @return The place, 16.16 pixels.
     */
    private static int getHeroX(Transformable place)
    {
        return (int) Math.round((Scale.toPixels(place.getX()) - StageLevel.HERO_MIDDLE) * (1 << FRACTION));
    }

    /**
     * Get {@code heroY} of the original.
     * 
     * @param place The place of the hero.
     * @return His feet, pixels from the top of the map.
     */
    private int getHeroY(Transformable place)
    {
        return stage.getHeightPixels() - (int) Math.round(Scale.toPixels(place.getY() - place.getHeight() / 2.0));
    }

    /**
     * Start the camera of a player on his hero.
     * 
     * @param player The index of the player.
     */
    private void startCamera(int player)
    {
        final Transformable place = simulation.getTransformables().get(ids[player]);
        final StageCamera camera = cameras.get(player);
        camera.startAtHero(getHeroX(place) >> FRACTION, getHeroY(place));
        camera.snap(views.get(player), stage.getMargin());
    }

    /**
     * Give the sounds of the play: the effects listen to its events, the music of the stage starts.
     * 
     * @param sounds The sounds, {@code null} for none.
     */
    public void setSounds(Sounds sounds)
    {
        this.sounds = sounds;
        if (sounds != null)
        {
            simulation.getEvents().addListener(sounds.getEffects());
            sounds.play(music);
        }
    }

    /**
     * Run one step with the actions of each player.
     * 
     * @param inputs The actions of the step of each player, by index.
     * @return {@code true} if the world stepped, {@code false} while a prompt is shown.
     * @throws IllegalArgumentException If there is not one input per player.
     */
    public boolean step(List<ActionFrame> inputs)
    {
        if (inputs.size() != ids.length)
        {
            throw new IllegalArgumentException("One input per player: " + inputs.size() + FOR + ids.length);
        }
        if (prompts.update(inputs))
        {
            for (final Panel panel : panels)
            {
                panel.setPrompt(prompts.getPrompt());
            }
        }
        for (final Panel panel : panels)
        {
            panel.step();
        }
        if (prompts.getPrompt() != Prompt.NONE)
        {
            return false;
        }
        simulation.step(Scale.STEP_SECONDS, inputs);
        if (sounds != null)
        {
            sounds.step();
        }
        for (int player = 0; player < ids.length; player++)
        {
            if (fights.isRestartWanted(player))
            {
                restart(player);
            }
        }
        return true;
    }

    /**
     * Restart a player whose death is over: his hero at the start of the level, alive with full hearts, the objects of
     * the stage created again, his camera on him, his panel refreshed.
     * 
     * @param player The index of the player.
     */
    private void restart(int player)
    {
        final long id = ids[player];
        final Transformable place = simulation.getTransformables().get(id);
        final double y = stage.getStartFeet() + place.getHeight() / 2.0;
        place.setPosition(stage.getStartX(), y);
        place.setPreviousPosition(stage.getStartX(), y);
        simulation.getMovables().get(id).setVelocity(0.0, 0.0);
        fights.restart(player);
        heroes.get(id).setSpeed(0.0, 0.0);
        actors.getSpawn().restart(false);
        startCamera(player);
        panels.get(player).refresh();
        restarts[player]++;
        if (sounds != null)
        {
            sounds.play(music);
        }
    }

    /**
     * Get the world of the play.
     * 
     * @return The simulation.
     */
    public Simulation getSimulation()
    {
        return simulation;
    }

    /**
     * Get the files of the stage.
     * 
     * @return The stage.
     */
    public StageLevel getStage()
    {
        return stage;
    }

    /**
     * Get the heroes.
     * 
     * @return The heroes.
     */
    public Heroes getHeroes()
    {
        return heroes;
    }

    /**
     * Get the actors.
     * 
     * @return The actors.
     */
    public Actors getActors()
    {
        return actors;
    }

    /**
     * Get the fight.
     * 
     * @return The fight.
     */
    public Fights getFights()
    {
        return fights;
    }

    /**
     * Get the number of players.
     * 
     * @return The number of players.
     */
    public int getPlayerCount()
    {
        return ids.length;
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The object of the hero.
     */
    public long getHero(int player)
    {
        return ids[player];
    }

    /**
     * Get the place of the hero of a player.
     * 
     * @param player The index of the player.
     * @return The place, the middle of his body.
     */
    public Transformable getPlace(int player)
    {
        return simulation.getTransformables().get(ids[player]);
    }

    /**
     * Get the view of a player.
     * 
     * @param player The index of the player.
     * @return The view.
     */
    public PlayerView getView(int player)
    {
        return views.get(player);
    }

    /**
     * Get the camera of the original of a player.
     * 
     * @param player The index of the player.
     * @return The camera.
     */
    public StageCamera getCamera(int player)
    {
        return cameras.get(player);
    }

    /**
     * Get the panel of a player.
     * 
     * @param player The index of the player.
     * @return The panel.
     */
    public Panel getPanel(int player)
    {
        return panels.get(player);
    }

    /**
     * Get the restarts of a player after a death.
     * 
     * @param player The index of the player.
     * @return The number of restarts.
     */
    public int getRestarts(int player)
    {
        return restarts[player];
    }

    /**
     * Get the prompt shown.
     * 
     * @return The prompt.
     */
    public Prompt getPrompt()
    {
        return prompts.getPrompt();
    }

    /**
     * Tell whether a player confirmed to quit.
     * 
     * @return {@code true} once confirmed.
     */
    public boolean isQuitWanted()
    {
        return prompts.isQuitWanted();
    }

    @Override
    public void close()
    {
        stage.close();
    }
}
