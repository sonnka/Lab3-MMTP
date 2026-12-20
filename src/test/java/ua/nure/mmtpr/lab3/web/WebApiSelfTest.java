package ua.nure.mmtpr.lab3.web;

import ua.nure.mmtpr.lab3.model.AntifraudGame;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WebApiSelfTest {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static String base;
    private static int failed;

    public static void main(String[] args) throws Exception {
        WebServer server = new WebServer(0, AntifraudGame.create(), new Random());
        server.start();
        base = "http://localhost:" + server.port();
        try {
            String page = call("GET", "/", null);
            check("головна сторінка віддається", page.contains("Банківський антифрод"));

            String game = call("GET", "/api/game", null);
            check("матриця гри 4 × 4", game.contains("\"payoff\":[[3,1,1,-3],[-3,5,-2,-2],[-2,-2,5,-3],[-1,-2,1,4]]"));

            String maximin = call("GET", "/api/maximin", null);
            check("максимін: α = −2, стратегія A4", maximin.contains("\"alpha\":-2") && maximin.contains("\"maximinRows\":[3]"));
            check("мінімакс: β = 3, стратегія B1", maximin.contains("\"beta\":3") && maximin.contains("\"minimaxCols\":[0]"));
            check("сідлової точки немає", maximin.contains("\"hasSaddlePoint\":false"));

            int[] row = {-1, -2, 1, 4};
            int[] seen = new int[4];
            boolean payoffsOk = true;
            for (int k = 0; k < 400; k++) {
                call("POST", "/api/reset", "");
                String r = call("POST", "/api/play", "{\"strategy\":3}");
                int b = number(r, "strategyB");
                seen[b]++;
                payoffsOk &= number(r, "payoffA") == row[b] && number(r, "payoffB") == -row[b];
            }
            check("виграш A = a(ij), виграш B = −a(ij)", payoffsOk);
            check("супротивник обирає всі схеми B1–B4", seen[0] > 0 && seen[1] > 0 && seen[2] > 0 && seen[3] > 0);

            call("POST", "/api/reset", "");
            call("POST", "/api/play", "{\"strategy\":0}");
            String state = call("GET", "/api/state", null);
            check("історія зберігає раунд", state.contains("\"number\":1"));

            String changed = call("PUT", "/api/matrix", "{\"payoff\":[[1,1,1,1],[0,0,0,0],[2,2,2,2],[-1,-1,-1,-1]]}");
            check("нову матрицю застосовано", changed.contains("\"isDefault\":false"));
            check("нова матриця починає нову гру", call("GET", "/api/state", null).contains("\"rounds\":[]"));
            String mm2 = call("GET", "/api/maximin", null);
            check("максимін перераховано: сідлова точка (A3, B1…B4), v = 2",
                    mm2.contains("\"alpha\":2") && mm2.contains("\"beta\":2") && mm2.contains("\"maximinRows\":[2]"));

            check("невірна матриця відхиляється", call("PUT", "/api/matrix", "{\"payoff\":[[1,2],[3,4]]}").contains("error"));
            check("невірна стратегія відхиляється", call("POST", "/api/play", "{\"strategy\":9}").contains("error"));
            check("стандартну матрицю повернуто", call("POST", "/api/matrix/default", "").contains("\"isDefault\":true"));
        } finally {
            server.stop();
        }
        System.out.println(failed == 0 ? "Усі перевірки пройдено" : "Помилок: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    private static String call(String method, String path, String body) throws Exception {
        HttpRequest.BodyPublisher pub = body == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path)).method(method, pub).build();
        return CLIENT.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private static int number(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":(-?\\d+)").matcher(json);
        if (!m.find()) {
            throw new IllegalStateException("Немає поля " + key + " у " + json);
        }
        return Integer.parseInt(m.group(1));
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "[OK]   " : "[FAIL] ") + name);
        if (!ok) {
            failed++;
        }
    }
}
