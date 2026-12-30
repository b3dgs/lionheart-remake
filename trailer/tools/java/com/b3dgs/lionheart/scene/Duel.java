package com.b3dgs.lionheart.scene;

import java.util.List;
import java.util.Random;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionheart.input.Actions;

/** Two scripted fighters for the recorded versus: each walks to the other, raises his sword and strikes. */
final class Duel
{
    private static final int REACH = 30;
    private static final int RAISE = 20;
    private static final int STROKE = 20;

    private final Random random;
    private final int[] state = new int[2];
    private final int[] timer = new int[2];
    private final boolean[][] held = new boolean[2][Actions.LIST.size()];

    Duel(long seed)
    {
        random = new Random(seed);
        timer[0] = 5;
        timer[1] = 25;
    }

    void step(StagePlay play, List<ActionFrame> inputs)
    {
        final double x0 = play.getPlace(0).getX() * 16;
        final double x1 = play.getPlace(1).getX() * 16;
        for (int p = 0; p < 2; p++)
        {
            final double mine = p == 0 ? x0 : x1;
            final double other = p == 0 ? x1 : x0;
            final Action toward = other > mine ? Actions.RIGHT : Actions.LEFT;
            final double gap = Math.abs(other - mine);
            final boolean[] now = new boolean[Actions.LIST.size()];
            switch (state[p])
            {
                case 0: // approach
                    if (gap > REACH)
                    {
                        now[toward.id()] = true;
                    }
                    else if (--timer[p] <= 0)
                    {
                        state[p] = 1;
                        timer[p] = RAISE;
                    }
                    break;
                case 1: // raise
                    now[Actions.ATTACK.id()] = true;
                    if (--timer[p] <= 0)
                    {
                        state[p] = 2;
                        timer[p] = STROKE;
                    }
                    break;
                case 2: // stroke
                    now[Actions.ATTACK.id()] = true;
                    now[toward.id()] = true;
                    if (--timer[p] <= 0)
                    {
                        state[p] = random.nextInt(5) == 0 ? 3 : 0;
                        timer[p] = state[p] == 3 ? 6 : 8 + random.nextInt(40);
                    }
                    break;
                default: // a jump toward the other
                    now[Actions.JUMP.id()] = true;
                    now[toward.id()] = true;
                    if (--timer[p] <= 0)
                    {
                        state[p] = 0;
                        timer[p] = 10 + random.nextInt(30);
                    }
                    break;
            }
            final ActionFrame input = inputs.get(p);
            input.clear();
            for (final Action action : Actions.LIST)
            {
                final int i = action.id();
                input.setDigital(action, now[i], now[i] && !held[p][i], !now[i] && held[p][i]);
                held[p][i] = now[i];
            }
        }
    }
}
