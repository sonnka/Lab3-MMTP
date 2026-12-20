package ua.nure.mmtpr.lab3;

import ua.nure.mmtpr.lab3.model.AntifraudGame;
import ua.nure.mmtpr.lab3.web.WebServer;

import java.awt.Desktop;
import java.net.URI;
import java.util.Random;

public final class App {

    private App() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        WebServer server = new WebServer(port, AntifraudGame.create(), new Random());
        server.start();
        String url = "http://localhost:" + server.port();
        System.out.println("Гру запущено: " + url + " (для зупинки натисніть Ctrl+C)");
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception e) {
            System.out.println("Відкрийте адресу в браузері вручну: " + url);
        }
    }
}
