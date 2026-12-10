package com.drivein;

import com.drivein.pricing.PricingCalculator;
import com.drivein.service.BookingService;
import com.drivein.storage.JsonTicketAdapter;
import com.drivein.web.WebServer;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;

public class Main {

    private static final int PORT = 8080;
    private static final String APP_URL = "http://localhost:" + PORT;
    private static final Path STORAGE_FILE = Path.of("data", "tickets.json");

    public static void main(String[] args) throws IOException {
        BookingService bookingService = new BookingService(
                new JsonTicketAdapter(STORAGE_FILE),
                PricingCalculator.createDefault()
        );

        WebServer server = new WebServer(PORT, bookingService);
        server.start();

        System.out.println("Автокінотеатр «Ретро Екран» запущено!");
        System.out.println("Відкрийте у Google Chrome: " + APP_URL);
        openBrowserIfSupported();
    }

    private static void openBrowserIfSupported() {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(APP_URL));
            }
        } catch (Exception e) {
            System.out.println("Не вдалося автоматично відкрити браузер, перейдіть за посиланням вручну: " + APP_URL);
        }
    }
}
