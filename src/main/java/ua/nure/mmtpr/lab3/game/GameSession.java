package ua.nure.mmtpr.lab3.game;

import ua.nure.mmtpr.lab3.model.GameModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

public final class GameSession {

    public static final int START_TRUST = 50;
    public static final int PERCENT_PER_POINT = 2;

    private final GameModel model;
    private final Random random;
    private final List<Round> history = new ArrayList<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private int totalA;

    public GameSession(GameModel model, Random random) {
        this.model = model;
        this.random = random;
    }

    public Round play(int strategyA) {
        if (strategyA < 0 || strategyA >= model.rows()) {
            throw new IllegalArgumentException("Немає стратегії гравця A з індексом " + strategyA);
        }
        if (isFinished()) {
            throw new IllegalStateException("Гру завершено");
        }
        int strategyB = random.nextInt(model.cols());
        int payoff = model.payoff(strategyA, strategyB);
        totalA += payoff;
        Round round = new Round(history.size() + 1, strategyA, strategyB, payoff, totalA, trust());
        history.add(round);
        fireChanged();
        return round;
    }

    public void reset() {
        history.clear();
        totalA = 0;
        fireChanged();
    }

    public List<Round> history() { return Collections.unmodifiableList(history); }

    public int roundsPlayed() { return history.size(); }

    public int totalA() { return totalA; }

    public int totalB() { return -totalA; }

    public int trust() {
        return Math.max(0, Math.min(100, START_TRUST + PERCENT_PER_POINT * totalA));
    }

    public boolean isFinished() {
        int r = trust();
        return r == 0 || r == 100;
    }

    public void addChangeListener(Runnable listener) { listeners.add(listener); }

    private void fireChanged() { listeners.forEach(Runnable::run); }
}
