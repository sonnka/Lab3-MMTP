package ua.nure.mmtpr.lab3;

import ua.nure.mmtpr.lab3.game.GameSession;
import ua.nure.mmtpr.lab3.game.Round;
import ua.nure.mmtpr.lab3.model.AntifraudGame;
import ua.nure.mmtpr.lab3.model.GameModel;
import ua.nure.mmtpr.lab3.solver.MatrixGameSolver;
import ua.nure.mmtpr.lab3.solver.MatrixGameSolver.Analysis;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class SolverSelfTest {

    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        Analysis l1 = MatrixGameSolver.analyze(new int[][]{{5, 2, 6, 1}, {3, 0, 8, 0}, {6, 4, 2, 7}});
        check("лекція 8, прикл. 1", l1.lowerValue() == 2 && l1.maximinRows().equals(List.of(2))
                && l1.upperValue() == 4 && l1.minimaxCols().equals(List.of(1)) && !l1.hasSaddlePoint());
        Analysis l2 = MatrixGameSolver.analyze(new int[][]{{2, 3, 7, 1}, {0, -2, 8, 0}, {4, 3, 1, 9}});
        check("лекція 8, прикл. 2", l2.lowerValue() == 1 && l2.upperValue() == 3);
        Analysis l3 = MatrixGameSolver.analyze(new int[][]{{4, 5, 5, 9, 10}, {3, 4, 6, 7, 9}, {7, 6, 7, 5, 9}, {2, 6, 8, 6, 8}});
        check("лекція 9, Вальд", l3.lowerValue() == 5 && l3.maximinRows().equals(List.of(2)));
        Analysis s = MatrixGameSolver.analyze(new int[][]{{3, 5}, {1, 2}});
        check("сідлова точка (A1, B1)", s.hasSaddlePoint() && s.lowerValue() == 3 && s.upperValue() == 3
                && s.saddlePoints().get(0)[0] == 0 && s.saddlePoints().get(0)[1] == 0);

        GameModel model = AntifraudGame.create();
        Analysis g = MatrixGameSolver.analyze(model.payoffCopy());
        check("гра: мінімуми рядків −3, −3, −3, −2", Arrays.equals(g.rowMin(), new int[]{-3, -3, -3, -2}));
        check("гра: максимуми стовпців 3, 5, 5, 4", Arrays.equals(g.colMax(), new int[]{3, 5, 5, 4}));
        check("гра: α = −2, A4", g.lowerValue() == -2 && g.maximinRows().equals(List.of(3)));
        check("гра: β = 3, B1", g.upperValue() == 3 && g.minimaxCols().equals(List.of(0)));
        check("гра: сідлової точки немає", !g.hasSaddlePoint());

        GameSession s1 = new GameSession(model, new Random(7));
        GameSession s2 = new GameSession(model, new Random(7));
        int sum = 0;
        boolean same = true;
        boolean matches = true;
        for (int k = 0; k < 6; k++) {
            Round r1 = s1.play(k % 4);
            Round r2 = s2.play(k % 4);
            same &= r1.equals(r2);
            matches &= r1.payoffA() == model.payoff(r1.strategyA(), r1.strategyB()) && r1.payoffB() == -r1.payoffA();
            sum += r1.payoffA();
        }
        check("сесія: виграші беруться з матриці, B = −A", matches);
        check("сесія: однакове зерно → однакові ходи", same);
        check("сесія: рахунок = сума виграшів", s1.totalA() == sum && s1.totalB() == -sum);
        check("сесія: довіра = 50 + 2·рахунок", s1.trust() == Math.max(0, Math.min(100, 50 + 2 * sum)));
        s1.reset();
        check("сесія: нова гра", s1.roundsPlayed() == 0 && s1.totalA() == 0 && s1.trust() == 50);

        model.setPayoff(new int[][]{{5, 5, 5, 5}, {5, 5, 5, 5}, {5, 5, 5, 5}, {5, 5, 5, 5}});
        GameSession s3 = new GameSession(model, new Random(1));
        int rounds = 0;
        while (!s3.isFinished()) {
            s3.play(0);
            rounds++;
        }
        check("сесія: 5 раундів по +5 → довіра 100 %", rounds == 5 && s3.trust() == 100);
        boolean thrown = false;
        try {
            s3.play(0);
        } catch (IllegalStateException e) {
            thrown = true;
        }
        check("сесія: після завершення хід неможливий", thrown);
        model.resetToDefault();
        check("модель: стандартна матриця", model.isDefault());
        thrown = false;
        try {
            model.setPayoff(new int[][]{{1, 2, 3, 4}, {3, 4, 5, 6}, {6, 7, 1000, 1}, {1, 1, 1, 1}});
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check("модель: значення поза −99…99 відхиляється", thrown);

        System.out.printf("%nПройдено: %d, не пройдено: %d%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
        }
    }
}
