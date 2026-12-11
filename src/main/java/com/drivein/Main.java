package com.drivein;

import com.drivein.pricing.PricingCalculator;
import com.drivein.service.BookingService;
import com.drivein.storage.JsonTicketAdapter;
import com.drivein.web.WebServer;

import java.awt.Desktop;
import java.io.IOException;
import java.net.BindException;
import java.net.URI;
import java.nio.file.Path;

public class Main {

    private static final int DEFAULT_PORT = 8080;
    private static final int MAX_PORT_ATTEMPTS = 10;
    private static final Path STORAGE_FILE = Path.of("data", "tickets.json");

    public static void main(String[] args) throws IOException {
        BookingService bookingService = new BookingService(
                new JsonTicketAdapter(STORAGE_FILE),
                PricingCalculator.createDefault()
        );

        int activePort = startOnAvailablePort(bookingService);
        String appUrl = "http://localhost:" + activePort;

        System.out.println("Кінотеатр «Сінема Хол» запущено!");
        System.out.println("Відкрийте у Google Chrome: " + appUrl);
        openBrowserIfSupported(appUrl);
    }

    private static int startOnAvailablePort(BookingService bookingService) throws IOException {
        for (int offset = 0; offset < MAX_PORT_ATTEMPTS; offset++) {
            int candidatePort = DEFAULT_PORT + offset;
            WebServer server = new WebServer(candidatePort, bookingService);
            try {
                server.start();
                return candidatePort;
            } catch (BindException busy) {
                System.out.println("Порт " + candidatePort + " зайнятий, пробую " + (candidatePort + 1) + "...");
            }
        }
        throw new BindException("Не знайдено вільний порт у діапазоні " + DEFAULT_PORT + ".." + (DEFAULT_PORT + MAX_PORT_ATTEMPTS - 1));
    }

    private static void openBrowserIfSupported(String appUrl) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(appUrl));
            }
        } catch (Exception e) {
            System.out.println("Не вдалося автоматично відкрити браузер, перейдіть за посиланням вручну: " + appUrl);
        }
    }
}
