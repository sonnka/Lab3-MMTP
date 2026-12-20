package ua.nure.mmtpr.lab3.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ua.nure.mmtpr.lab3.game.GameSession;
import ua.nure.mmtpr.lab3.game.Round;
import ua.nure.mmtpr.lab3.model.GameModel;
import ua.nure.mmtpr.lab3.model.Strategy;
import ua.nure.mmtpr.lab3.solver.MatrixGameSolver;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class GameApi implements HttpHandler {

    private final GameModel model;
    private final GameSession session;
    private final Object lock = new Object();

    GameApi(GameModel model, GameSession session) {
        this.model = model;
        this.session = session;
        model.addChangeListener(session::reset);
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        try {
            String response;
            synchronized (lock) {
                response = switch (method + " " + path) {
                    case "GET /api/game" -> gameJson();
                    case "GET /api/state" -> stateJson();
                    case "POST /api/play" -> play(readBody(ex));
                    case "POST /api/reset" -> {
                        session.reset();
                        yield stateJson();
                    }
                    case "PUT /api/matrix" -> {
                        model.setPayoff(parseMatrix(readBody(ex)));
                        yield gameJson();
                    }
                    case "POST /api/matrix/default" -> {
                        model.resetToDefault();
                        yield gameJson();
                    }
                    case "GET /api/maximin" -> maximinJson();
                    default -> null;
                };
            }
            if (response == null) {
                send(ex, 404, new Json.Obj().put("error", "Невідомий запит: " + method + " " + path).toString());
            } else {
                send(ex, 200, response);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            send(ex, 400, new Json.Obj().put("error", e.getMessage()).toString());
        }
    }

    private String play(String body) {
        List<Integer> numbers = Json.integers(body);
        if (numbers.size() != 1) {
            throw new IllegalArgumentException("Очікується {\"strategy\": номер стратегії}");
        }
        Round r = session.play(numbers.get(0));
        return new Json.Obj().raw("round", roundJson(r)).raw("state", stateJson()).toString();
    }

    private int[][] parseMatrix(String body) {
        List<Integer> numbers = Json.integers(body);
        int m = model.rows();
        int n = model.cols();
        if (numbers.size() != m * n) {
            throw new IllegalArgumentException("Матриця має містити " + m + " × " + n + " цілих чисел");
        }
        int[][] payoff = new int[m][n];
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                payoff[i][j] = numbers.get(i * n + j);
            }
        }
        return payoff;
    }

    private String gameJson() {
        return new Json.Obj()
                .put("title", model.title())
                .put("description", model.description())
                .put("playerA", model.playerA())
                .put("playerB", model.playerB())
                .put("unit", model.unit())
                .raw("strategiesA", strategies(model.strategiesA()))
                .raw("strategiesB", strategies(model.strategiesB()))
                .put("payoff", model.payoffCopy())
                .put("isDefault", model.isDefault())
                .put("minPayoff", GameModel.MIN_PAYOFF)
                .put("maxPayoff", GameModel.MAX_PAYOFF)
                .toString();
    }

    private static String strategies(List<Strategy> list) {
        List<String> items = new ArrayList<>();
        for (Strategy s : list) {
            items.add(new Json.Obj().put("code", s.code()).put("name", s.name())
                    .put("shortName", s.shortName()).put("description", s.description()).toString());
        }
        return Json.list(items);
    }

    private String roundJson(Round r) {
        return new Json.Obj()
                .put("number", r.number())
                .put("strategyA", r.strategyA())
                .put("strategyB", r.strategyB())
                .put("payoffA", r.payoffA())
                .put("payoffB", r.payoffB())
                .put("totalA", r.totalA())
                .put("trust", r.trust())
                .put("situation", model.situation(r.strategyA(), r.strategyB()).orElse(null))
                .toString();
    }

    private String stateJson() {
        List<String> rounds = new ArrayList<>();
        for (Round r : session.history()) {
            rounds.add(roundJson(r));
        }
        return new Json.Obj()
                .raw("rounds", Json.list(rounds))
                .put("totalA", session.totalA())
                .put("totalB", session.totalB())
                .put("trust", session.trust())
                .put("startTrust", GameSession.START_TRUST)
                .put("finished", session.isFinished())
                .toString();
    }

    private String maximinJson() {
        MatrixGameSolver.Analysis a = MatrixGameSolver.analyze(model.payoffCopy());
        List<String> saddle = new ArrayList<>();
        for (int[] p : a.saddlePoints()) {
            saddle.add(Json.array(p));
        }
        return new Json.Obj()
                .put("rowMin", a.rowMin())
                .put("colMax", a.colMax())
                .put("alpha", a.lowerValue())
                .put("beta", a.upperValue())
                .put("maximinRows", a.maximinRows().stream().mapToInt(Integer::intValue).toArray())
                .put("minimaxCols", a.minimaxCols().stream().mapToInt(Integer::intValue).toArray())
                .raw("saddlePoints", Json.list(saddle))
                .put("hasSaddlePoint", a.hasSaddlePoint())
                .toString();
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] bytes = in.readNBytes(64 * 1024);
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private static void send(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
