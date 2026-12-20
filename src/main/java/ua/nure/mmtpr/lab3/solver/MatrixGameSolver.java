package ua.nure.mmtpr.lab3.solver;

import java.util.ArrayList;
import java.util.List;

public final class MatrixGameSolver {

    private MatrixGameSolver() {
    }

    public record Analysis(int[] rowMin, int[] colMax, int lowerValue, int upperValue,
                           List<Integer> maximinRows, List<Integer> minimaxCols, List<int[]> saddlePoints) {

        public boolean hasSaddlePoint() {
            return !saddlePoints.isEmpty();
        }
    }

    public static Analysis analyze(int[][] a) {
        if (a == null || a.length == 0 || a[0].length == 0) {
            throw new IllegalArgumentException("Матриця гри порожня");
        }
        int m = a.length;
        int n = a[0].length;

        int[] rowMin = new int[m];
        for (int i = 0; i < m; i++) {
            int min = a[i][0];
            for (int j = 1; j < n; j++) {
                min = Math.min(min, a[i][j]);
            }
            rowMin[i] = min;
        }
        int[] colMax = new int[n];
        for (int j = 0; j < n; j++) {
            int max = a[0][j];
            for (int i = 1; i < m; i++) {
                max = Math.max(max, a[i][j]);
            }
            colMax[j] = max;
        }

        int alpha = Integer.MIN_VALUE;
        for (int v : rowMin) {
            alpha = Math.max(alpha, v);
        }
        int beta = Integer.MAX_VALUE;
        for (int v : colMax) {
            beta = Math.min(beta, v);
        }

        List<Integer> maximinRows = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            if (rowMin[i] == alpha) {
                maximinRows.add(i);
            }
        }
        List<Integer> minimaxCols = new ArrayList<>();
        for (int j = 0; j < n; j++) {
            if (colMax[j] == beta) {
                minimaxCols.add(j);
            }
        }
        List<int[]> saddle = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                if (a[i][j] == rowMin[i] && a[i][j] == colMax[j]) {
                    saddle.add(new int[]{i, j});
                }
            }
        }
        return new Analysis(rowMin, colMax, alpha, beta, List.copyOf(maximinRows), List.copyOf(minimaxCols),
                List.copyOf(saddle));
    }
}
