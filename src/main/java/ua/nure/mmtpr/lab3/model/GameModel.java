package ua.nure.mmtpr.lab3.model;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public final class GameModel {

    public static final int MIN_PAYOFF = -99;
    public static final int MAX_PAYOFF = 99;

    private final String title;
    private final String description;
    private final String playerA;
    private final String playerB;
    private final String unit;
    private final List<Strategy> strategiesA;
    private final List<Strategy> strategiesB;
    private final int[][] defaultPayoff;
    private final String[][] situations;
    private int[][] payoff;

    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public GameModel(String title, String description, String playerA, String playerB, String unit,
                     List<Strategy> strategiesA, List<Strategy> strategiesB,
                     int[][] payoff, String[][] situations) {
        this.title = title;
        this.description = description;
        this.playerA = playerA;
        this.playerB = playerB;
        this.unit = unit;
        this.strategiesA = List.copyOf(strategiesA);
        this.strategiesB = List.copyOf(strategiesB);
        validate(payoff);
        this.defaultPayoff = deepCopy(payoff);
        this.payoff = deepCopy(payoff);
        if (situations != null && (situations.length != rows() || situations[0].length != cols())) {
            throw new IllegalArgumentException("Розмірність опису ситуацій не збігається з матрицею");
        }
        this.situations = situations;
    }

    public String title() { return title; }
    public String description() { return description; }
    public String playerA() { return playerA; }
    public String playerB() { return playerB; }
    public String unit() { return unit; }
    public List<Strategy> strategiesA() { return strategiesA; }
    public List<Strategy> strategiesB() { return strategiesB; }
    public Strategy strategyA(int i) { return strategiesA.get(i); }
    public Strategy strategyB(int j) { return strategiesB.get(j); }
    public int rows() { return strategiesA.size(); }
    public int cols() { return strategiesB.size(); }

    public int payoff(int i, int j) { return payoff[i][j]; }

    public int payoffB(int i, int j) { return -payoff[i][j]; }

    public int[][] payoffCopy() { return deepCopy(payoff); }

    public int[][] defaultPayoffCopy() { return deepCopy(defaultPayoff); }

    public void setPayoff(int[][] newPayoff) {
        validate(newPayoff);
        if (Arrays.deepEquals(payoff, newPayoff)) {
            return;
        }
        payoff = deepCopy(newPayoff);
        fireChanged();
    }

    public void resetToDefault() { setPayoff(defaultPayoff); }

    public boolean isDefault() { return Arrays.deepEquals(payoff, defaultPayoff); }

    public Optional<String> situation(int i, int j) {
        if (situations == null || payoff[i][j] != defaultPayoff[i][j]) {
            return Optional.empty();
        }
        return Optional.ofNullable(situations[i][j]);
    }

    public void addChangeListener(Runnable listener) { listeners.add(listener); }

    private void fireChanged() { listeners.forEach(Runnable::run); }

    private void validate(int[][] m) {
        if (m == null || m.length != rows()) {
            throw new IllegalArgumentException("Кількість рядків матриці має дорівнювати кількості стратегій гравця A");
        }
        for (int[] row : m) {
            if (row == null || row.length != cols()) {
                throw new IllegalArgumentException("Кількість стовпців матриці має дорівнювати кількості стратегій гравця B");
            }
            for (int v : row) {
                if (v < MIN_PAYOFF || v > MAX_PAYOFF) {
                    throw new IllegalArgumentException(
                            "Значення виграшу має бути в межах від " + MIN_PAYOFF + " до " + MAX_PAYOFF);
                }
            }
        }
    }

    private static int[][] deepCopy(int[][] m) {
        int[][] c = new int[m.length][];
        for (int i = 0; i < m.length; i++) {
            c[i] = m[i].clone();
        }
        return c;
    }
}
