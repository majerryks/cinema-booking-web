package com.drivein.web;

import com.drivein.pricing.PricingCalculator;
import com.drivein.service.BookingService;
import com.drivein.storage.JsonTicketAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WebServerTest {

    @TempDir
    Path tempDir;

    @Test
    void booksAndBuysMultipleSeatsViaHttpEndpoint() throws Exception {
        BookingService service = new BookingService(
                new JsonTicketAdapter(tempDir.resolve("tickets.json")),
                PricingCalculator.createDefault()
        );
        WebServer server = new WebServer(18089, service);
        server.start();
        try {
            HttpClient client = HttpClient.newHttpClient();

            // 1. Бронювання 2 місць одразу
            String bookPayload = """
                    {
                      "screeningId": "S1",
                      "seatCodes": ["A1", "A2"],
                      "customerName": "Олександр",
                      "phoneNumber": "+380 67 123 45 67",
                      "tariff": "STANDARD",
                      "popcorn": false,
                      "promoCode": "",
                      "payNow": false
                    }
                    """;
            HttpResponse<String> bookRes = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create("http://localhost:18089/api/book"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(bookPayload, StandardCharsets.UTF_8))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, bookRes.statusCode(), bookRes.body());
            assertTrue(bookRes.body().contains("\"count\":2"));
            assertTrue(bookRes.body().contains("\"status\":\"RESERVED\""));

            // 2. Купівля 2 місць одразу (payNow = true -> статус PAID)
            String buyPayload = """
                    {
                      "screeningId": "S1",
                      "seatCodes": ["B1", "B2"],
                      "customerName": "Марія",
                      "phoneNumber": "+380 95 777 88 99",
                      "tariff": "STUDENT",
                      "popcorn": true,
                      "promoCode": "RETRO10",
                      "payNow": true
                    }
                    """;
            HttpResponse<String> buyRes = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create("http://localhost:18089/api/book"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(buyPayload, StandardCharsets.UTF_8))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, buyRes.statusCode(), buyRes.body());
            assertTrue(buyRes.body().contains("\"count\":2"));
            assertTrue(buyRes.body().contains("\"status\":\"PAID\""));

            // 3. Перевірка, що на головній сторінці немає згадки tickets.json
            HttpResponse<String> htmlRes = client.send(
                    HttpRequest.newBuilder().uri(URI.create("http://localhost:18089/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            assertEquals(200, htmlRes.statusCode());
            assertFalse(htmlRes.body().contains("tickets.json"));
        } finally {
            server.stop();
        }
    }
}
