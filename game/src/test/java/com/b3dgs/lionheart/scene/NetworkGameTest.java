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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.NetworkStories;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;

/**
 * Test a network game played by two machines from their scenes: the host, the guest, what each one shows, and every way
 * the game ends (docs/remake/network.md).
 */
final class NetworkGameTest
{
    /** The normal difficulty. */
    private static final ResourceKey NORMAL = new ResourceKey("difficulties/normal.json");
    /** The co-op of the original story. */
    private static final NetworkGame COOP = new NetworkGame(GameKind.COOP, PlaySetup.ORIGINAL_STORY.story(), NORMAL);
    /** The duel. */
    private static final NetworkGame DUEL = new NetworkGame(GameKind.VERSUS, NetworkStories.VERSUS, NORMAL);
    /** The most steps awaited. */
    private static final int MOST = 3000;

    /** The network. */
    private final TestNetwork network = new TestNetwork();
    /** The machine of the host. */
    private NetworkMachine host = new NetworkMachine(network.access(), false);
    /** The machine of the guest, {@code null} once lost. */
    private NetworkMachine guest = new NetworkMachine(network.access(), false);

    /**
     * Create the test.
     */
    NetworkGameTest()
    {
        super();
    }

    /**
     * Close the machines: no transport is left open.
     */
    @AfterEach
    void close()
    {
        host.close();
        if (guest != null)
        {
            guest.close();
        }
        assertEquals(0, network.getOpened());
    }

    /**
     * Run steps of both machines.
     * 
     * @param steps The steps.
     */
    private void step(int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            network.step();
            host.update();
            if (guest != null)
            {
                guest.update();
            }
        }
    }

    /**
     * Run steps until something is met.
     * 
     * @param met What is awaited.
     * @return The steps run.
     */
    private int await(BooleanSupplier met)
    {
        int steps = 0;
        while (!met.getAsBoolean())
        {
            step(1);
            steps++;
            assertTrue(steps < MOST, "never met");
        }
        return steps;
    }

    /**
     * Tell if the guest joined the game opened in the menu of the host.
     * 
     * @return {@code true} if so.
     */
    private boolean isGuestHere()
    {
        return host.getLobby().getHost() != null && host.getLobby().getHost().isGuestHere();
    }

    /**
     * Press a button of a machine for some steps.
     * 
     * @param machine The machine.
     * @param action The button.
     */
    private void tap(NetworkMachine machine, Action action)
    {
        machine.hold(action, true);
        step(3);
        machine.hold(action, false);
        step(3);
    }

    /**
     * Start a new game.
     * 
     * @param game What is played.
     */
    private void start(NetworkGame game)
    {
        start(game, true);
    }

    /**
     * Start a game: the guest joins, then the host starts and lets the stage begin.
     * 
     * @param game What is played.
     * @param fresh {@code true} for a new game, {@code false} for the saved one.
     */
    private void start(NetworkGame game, boolean fresh)
    {
        host.getLobby().host(game.kind());
        guest.getLobby().join("100::");
        await(this::isGuestHere);
        // The first news of the guest arrive with him.
        step(5);
        host.show(host.getNetwork().host(host.getLobby().takeHost(), game, fresh));
        await(() -> guest.getLobby().getGuest().hasOrder());
        guest.show(guest.getNetwork().join(guest.getLobby().takeGuest()));
        play();
    }

    /**
     * Let the stage begin: the host presses a button on its loading picture.
     */
    private void play()
    {
        step(2);
        if (host.getScene() instanceof final PlayScene scene && scene.isLoading())
        {
            await(() -> isLoadingShown(guest));
            step(100);
            assertTrue(scene.isLoading(), "the host decides");
            assertTrue(isLoadingShown(guest), "the guest awaits the host");
            tap(host, Actions.JUMP);
        }
        await(() -> host.getPlay() != null && guest.getPlay() != null && guest.getPlay().isStepped());
        step(20);
    }

    /**
     * Tell if a machine shows a loading picture.
     * 
     * @param machine The machine.
     * @return {@code true} if so.
     */
    private static boolean isLoadingShown(NetworkMachine machine)
    {
        return machine.getScene() instanceof final GuestScene scene && scene.isLoading();
    }

    /**
     * Let the first player of the host press the keys of the cheat mode, or the guest.
     * 
     * @param machine The machine of the keys.
     */
    private void pressCheats(NetworkMachine machine)
    {
        machine.hold(Actions.DOWN, true);
        step(60);
        tap(host, Actions.PAUSE);
        assertEquals(Prompt.PAUSE, host.getPlay().getPrompt());
        machine.hold(Actions.CONTROL, true);
        step(3);
        tap(machine, Actions.HELP);
        machine.hold(Actions.CONTROL, false);
        machine.hold(Actions.DOWN, false);
        step(3);
    }

    /**
     * Test the cheat mode over the network: only when both games have the debug view, and only for the host, whose
     * guest is shown the same stage and the same place. It is decided at the start and stays when the guest left.
     * 
     * @param own {@code true} for a host with the debug view.
     * @param other {@code true} for a guest with it.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "false, false", "true, false", "false, true", "true, true"
    })
    void testCheats(boolean own, boolean other)
    {
        host.close();
        guest.close();
        host = new NetworkMachine(network.access(), false, own ? DeveloperMode.DEBUG : DeveloperMode.OFF);
        guest = new NetworkMachine(network.access(), false, other ? DeveloperMode.DEBUG : DeveloperMode.OFF);
        start(COOP);
        final boolean both = own && other;
        assertEquals(both, host.getPlay().getCheats().isAllowed());
        assertEquals(both, guest.getPlay().getCheats().isAllowed());
        pressCheats(guest);
        assertFalse(host.getPlay().getCheats().isOn(), "the keys of the guest");
        tap(host, Actions.PAUSE);
        pressCheats(host);
        assertEquals(both, host.getPlay().getCheats().isOn());
        assertEquals(both ? Prompt.NONE : Prompt.PAUSE, host.getPlay().getPrompt());
        if (!both)
        {
            tap(host, Actions.PAUSE);
        }
        tap(host, Actions.CONTROL);
        assertEquals(both, host.getPlay().getCheats().getFlight().isFlying(0));
        assertFalse(host.getPlay().getCheats().getFlight().isFlying(1));

        final StagePlay before = host.getPlay();
        host.hold(Actions.STAGES.get(2), true);
        step(20);
        host.hold(Actions.STAGES.get(2), false);
        step(20);
        if (both)
        {
            play();
            assertTrue(host.getPlay().getCheats().isOn(), "kept in the next stage");
        }
        assertEquals(both, before != host.getPlay());
        assertEquals(both ? "1-2" : "1-1", getStage(host));
        assertEquals(getStage(host), getStage(guest));
        guest.close();
        guest = null;
        await(() -> host.getPlay().getTeam().isOut(1));
        assertEquals(both, host.getPlay().getCheats().isAllowed(), "decided at the start");
    }

    /**
     * Test the end of a duel where the host cheated: no time nor winner is told, and both go back to their launcher
     * menu, the guest without the word of a departure.
     */
    @Test
    void testVersusCheats()
    {
        host.close();
        guest.close();
        host = new NetworkMachine(network.access(), false, DeveloperMode.DEBUG);
        guest = new NetworkMachine(network.access(), false, DeveloperMode.DEBUG);
        start(DUEL);
        pressCheats(host);
        assertTrue(host.getPlay().getCheats().isOn());
        host.getPlay().getFights().kill(1);
        await(() -> host.isHome() && guest.isHome());
        assertNull(guest.getLobby().getEnd());
    }

    /**
     * Get the name of the folder of the stage played.
     * 
     * @param machine The machine.
     * @return The name.
     */
    private static String getStage(NetworkMachine machine)
    {
        final String[] path = machine.getPlay().getStage().getFile().level().path().split("/");
        return path[path.length - 2];
    }

    /**
     * Test the co-op in 1-1: both players move their own hero, the host alone pauses, the guest quits alone and the
     * host plays on.
     */
    @Test
    void testCoop()
    {
        start(COOP);
        final StagePlay played = host.getPlay();
        final double first = played.getPlace(0).getX();
        final double second = played.getPlace(1).getX();
        guest.hold(Actions.RIGHT, true);
        step(100);
        guest.hold(Actions.RIGHT, false);
        assertEquals(first, played.getPlace(0).getX(), 0.5);
        assertTrue(played.getPlace(1).getX() > second + 4.0);
        step(30);
        assertEquals(played.getPlace(1).getX(), guest.getPlay().getPlace(1).getX(), 0.1);
        assertNull(host.getSaves().loadProgress("lionheart", "normal").orElse(null));
        assertNotNull(host.getSaves().loadProgress("lionheart-coop", "normal").orElse(null));

        tap(guest, Actions.PAUSE);
        assertEquals(Prompt.NONE, played.getPrompt(), "the pause is the one of the host");
        tap(host, Actions.PAUSE);
        assertEquals(Prompt.PAUSE, guest.getPlay().getPanel(1).getPrompt());
        final long steps = played.getSteps();
        step(20);
        assertEquals(steps, played.getSteps());
        tap(host, Actions.PAUSE);
        step(5);
        assertEquals(Prompt.NONE, guest.getPlay().getPanel(1).getPrompt());

        tap(host, Actions.BACK);
        tap(guest, Actions.JUMP);
        assertEquals(Prompt.QUIT, played.getPrompt(), "the quit of the host is his own question");
        tap(guest, Actions.ATTACK);
        assertFalse(host.isHome());
        assertFalse(guest.isHome());
        tap(host, Actions.JUMP);
        step(5);
        assertEquals(Prompt.NONE, played.getPrompt());

        tap(guest, Actions.BACK);
        assertEquals(Prompt.QUIT, guest.getPlay().getPanel(1).getPrompt());
        tap(guest, Actions.JUMP);
        assertEquals(Prompt.NONE, guest.getPlay().getPanel(1).getPrompt());
        tap(guest, Actions.BACK);
        tap(guest, Actions.ATTACK);
        assertTrue(guest.isHome());
        assertNull(guest.getLobby().getEnd(), "he quit himself");
        step(10);
        final HostLink link = ((PlayScene) host.getScene()).getLink();
        assertNull(link.getSession(), "nothing is open any more");
        assertEquals("Player 2 left the game", link.getText());
        assertFalse(played.isIn(1));
        host.hold(Actions.RIGHT, true);
        step(HostLink.TEXT_STEPS);
        assertNull(link.getText());
        assertTrue(played.getPlace(0).getX() > first + 4.0);
        assertEquals(1, network.getOpened() + 1);
    }

    /**
     * Test a guest who does not answer any more: told after a second, the play waits, then goes on alone.
     */
    @Test
    void testSilence()
    {
        start(COOP);
        final StagePlay played = host.getPlay();
        final HostLink link = ((PlayScene) host.getScene()).getLink();
        assertFalse(FastForward.isAllowed(host.getScene()), "the machines follow the same time");
        assertFalse(FastForward.isAllowed(guest.getScene()));
        final NetworkMachine lost = guest;
        guest = null;
        step(55);
        final long steps = played.getSteps();
        assertEquals("Player 2 does not answer: 9 s", link.getText());
        step(300);
        assertEquals(steps, played.getSteps(), "the play waits");
        assertTrue(played.isIn(1));
        step(200);
        assertFalse(played.isIn(1));
        assertTrue(played.getSteps() > steps, "the host plays on");
        guest = lost;
        await(guest::isHome);
        assertNotNull(guest.getLobby().getEnd());
    }

    /**
     * Test the host who quits, then the one who does not answer any more.
     */
    @Test
    void testHostGone()
    {
        start(COOP);
        tap(host, Actions.BACK);
        tap(host, Actions.ATTACK);
        assertTrue(host.isHome());
        step(5);
        assertTrue(guest.isHome());
        assertEquals(SessionEnd.LEFT, guest.getLobby().getEnd());

        start(COOP);
        for (int i = 0; i < 600; i++)
        {
            network.step();
            guest.update();
        }
        assertTrue(guest.isHome());
        assertEquals(SessionEnd.LOST, guest.getLobby().getEnd());
    }

    /**
     * Test the host who sends what the stage does not have: the guest goes back to his menu, told why.
     */
    @Test
    void testFalseHost()
    {
        start(COOP);
        host.getPlay().getCamera(1).setLeftLimit(60_000);
        await(guest::isHome);
        assertEquals(SessionEnd.BROKEN, guest.getLobby().getEnd());
        step(5);
        assertFalse(host.isHome(), "the host plays on");
    }

    /**
     * Run steps of the guest alone, the machine of the host being busy.
     * 
     * @param steps The steps.
     */
    private void stepGuest(int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            network.step();
            guest.update();
        }
    }

    /**
     * Test the stages that follow in the co-op, each announced to the guest, then a continue and the game over.
     */
    @Test
    void testStages()
    {
        start(COOP);
        final PlayScene scene = (PlayScene) host.getScene();
        for (final String stage : new String[]
        {
            "2-1", "1-2"
        })
        {
            final StagePlay before = host.getPlay();
            final StagePlay shown = guest.getPlay();
            before.getStock(1).setCrystals(12);
            leaveStage(before);
            await(() -> guest.getPlay() != shown);
            stepGuest(600);
            assertFalse(guest.isHome(), "the host loads for longer than a silence may last");
            await(() -> scene.getPlay() != before);
            play();
            assertEquals(stage, scene.getRun().getStage().id());
            assertNotSame(shown, guest.getPlay());
            assertEquals(12, guest.getPlay().getStock(1).getCrystals());
            assertEquals(host.getPlay().getStage().getFile().theme(), guest.getPlay().getStage().getFile().theme());
        }
        lose();
        await(() -> host.getScene() instanceof MenuScene);
        step(100);
        assertInstanceOf(GuestScene.class, guest.getScene(), "the guest awaits the answer");
        tap(host, Actions.JUMP);
        await(() -> host.getScene() == scene || host.isHome());
        assertSame(scene, host.getScene());
        step(100);
        assertEquals(5, scene.getRun().getContinues());
        assertTrue(guest.getPlay().isIn(0));
        assertTrue(guest.getPlay().isIn(1));
        assertFalse(guest.getFiles().has(new ResourceKey("saves/lionheart-coop-normal.json")));
    }

    /**
     * End the present stage by its exit, which both heroes must reach.
     * 
     * @param play The play of the host.
     */
    private static void leaveStage(StagePlay play)
    {
        final var exit = play.getStage().getLevel().getExits().get(0);
        for (int player = 0; player < NetworkGame.PLAYERS; player++)
        {
            play.place(player, exit.area().x() + exit.area().width() / 2.0, exit.area().y() + 0.1);
        }
    }

    /**
     * Test the duel: the winner is told on both machines, then both go back to their launcher menu.
     */
    @Test
    void testVersus()
    {
        start(DUEL);
        assertEquals(1, guest.getPlay().getViews().getViewCount());
        host.getPlay().getFights().kill(0);
        await(() -> guest.getPlay().getArena().getWinner() == 1);
        awaitEnd();
        assertInstanceOf(GuestScene.class, guest.getScene());
        tap(host, Actions.JUMP);
        assertTrue(host.isHome());
        step(30);
        assertInstanceOf(GuestScene.class, guest.getScene(), "the text stays until his own button");
        tap(guest, Actions.JUMP);
        assertTrue(guest.isHome());
        assertNull(guest.getLobby().getEnd());
    }

    /**
     * Test the duel whose guest is long to load the arena: the host sees it placed, and neither he nor the clock runs.
     */
    @Test
    void testVersusSlow()
    {
        host.getLobby().host(GameKind.VERSUS);
        guest.getLobby().join("100::");
        await(this::isGuestHere);
        host.show(host.getNetwork().host(host.getLobby().takeHost(), DUEL, true));
        for (int i = 0; i < 300; i++)
        {
            network.step();
            host.update();
            guest.getLobby().update();
        }
        final PlayScene scene = (PlayScene) host.getScene();
        assertEquals("Waiting for player 2", scene.getLink().getText());
        assertEquals(1, host.getPlay().getSteps());
        assertTrue(scene.getResult() <= 1);
        guest.show(guest.getNetwork().join(guest.getLobby().takeGuest()));
        play();
        assertTrue(host.getPlay().getSteps() > 10);
    }

    /**
     * Test the duel of a guest who leaves: the host wins.
     */
    @Test
    void testVersusAlone()
    {
        start(DUEL);
        final StagePlay played = host.getPlay();
        tap(guest, Actions.BACK);
        tap(guest, Actions.ATTACK);
        await(() -> played.getArena().getWinner() == 0);
        awaitEnd();
        tap(host, Actions.JUMP);
        assertTrue(host.isHome());
    }

    /**
     * Wait for the text of the end of a duel, then until a button leaves it.
     */
    private void awaitEnd()
    {
        await(() -> ((PlayScene) host.getScene()).getModeRun().isEnded());
        step(ModeRun.DELAY + 5);
    }

    /**
     * Test a story resumed from the save of the host at the boss of 1-e, then a game over told to both.
     */
    @Test
    void testGameOver()
    {
        save("1-e");
        start(COOP, false);
        final PlayScene scene = (PlayScene) host.getScene();
        await(() -> guest.getPlay().getBossSwitch().isSwitched());
        while (scene.getRun().getContinues() > 0)
        {
            scene.getRun().useContinue();
        }
        lose();
        await(() -> host.getScene() instanceof MenuScene);
        step(2);
        assertInstanceOf(MenuScene.class, guest.getScene());
        for (final NetworkMachine machine : List.of(host, guest))
        {
            step(100);
            tap(machine, Actions.JUMP);
            await(machine::isHome);
        }
        assertNull(guest.getLobby().getEnd(), "told by its picture");
    }

    /**
     * Test the end of the story: both see the ending, then their launcher menu.
     */
    @Test
    void testEnding()
    {
        save("7-2");
        start(COOP, false);
        host.getPlay().getBossSwitch().win(20);
        await(() -> !(host.getScene() instanceof PlayScene));
        step(2);
        assertTrue(host.isHome(), "no ending is set in this test: the title, which leads to the launcher menu");
        assertTrue(guest.isHome());
        assertNull(guest.getLobby().getEnd());
    }

    /**
     * Write a save of the co-op of the host.
     * 
     * @param stage The stage it resumes.
     */
    private void save(String stage)
    {
        final StoryRun run = new StoryRun(StoryFile.load(Game.createResources(), COOP.story()),
                                          DifficultyFile.load(Game.createResources(), COOP.difficulty()),
                                          2);
        run.jump(stage);
        StorySaves.keep(host.getSaves(), new PlaySetup(null, COOP.story(), COOP.difficulty()), run, true);
    }

    /**
     * Lose the last try of both heroes.
     */
    private void lose()
    {
        for (int player = 0; player < 2; player++)
        {
            host.getPlay().getStock(player).setLives(0);
            host.getPlay().getFights().kill(player);
        }
    }
}
