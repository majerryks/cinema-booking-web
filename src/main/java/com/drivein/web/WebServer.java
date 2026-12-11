package com.drivein.web;

import com.drivein.model.TariffType;
import com.drivein.model.Ticket;
import com.drivein.service.BookingService;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WebServer {

    private static final int HTTP_OK = 200;
    private static final int HTTP_BAD_REQUEST = 400;
    private static final int HTTP_CONFLICT = 409;
    private static final int HTTP_METHOD_NOT_ALLOWED = 405;
    private static final String INDEX_RESOURCE = "/web/index.html";
    private static final Path FALLBACK_INDEX_PATH = Path.of("src", "main", "resources", "web", "index.html");

    private final int port;
    private final BookingService bookingService;
    private final ObjectMapper mapper = new ObjectMapper();
    private HttpServer server;

    public WebServer(int port, BookingService bookingService) {
        this.port = port;
        this.bookingService = bookingService;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::handleIndex);
        server.createContext("/api/state", this::handleState);
        server.createContext("/api/price", this::handlePrice);
        server.createContext("/api/book", this::handleBook);
        server.createContext("/api/pay", this::handlePay);
        server.createContext("/api/pay-all", this::handlePayAll);
        server.createContext("/api/cancel", this::handleCancel);
        server.createContext("/api/receipt", this::handleReceipt);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        byte[] html = loadIndexHtml();
        if (html == null) {
            sendText(exchange, HTTP_BAD_REQUEST, "Не знайдено index.html", "text/plain; charset=utf-8");
            return;
        }
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
        exchange.sendResponseHeaders(HTTP_OK, html.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(html);
        }
    }

    private byte[] loadIndexHtml() throws IOException {
        try (InputStream in = getClass().getResourceAsStream(INDEX_RESOURCE)) {
            if (in != null) {
                return in.readAllBytes();
            }
        }
        if (Files.exists(FALLBACK_INDEX_PATH)) {
            return Files.readAllBytes(FALLBACK_INDEX_PATH);
        }
        return null;
    }

    private void handleState(HttpExchange exchange) throws IOException {
        Map<String, Object> state = Map.of(
                "screenings", bookingService.getScreenings(),
                "tickets", bookingService.getAllTickets()
        );
        sendJson(exchange, HTTP_OK, state);
    }

    private void handlePrice(HttpExchange exchange) throws IOException {
        try {
            Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
            String screeningId = params.get("screeningId");
            TariffType tariff = TariffType.valueOf(params.getOrDefault("tariff", "STANDARD"));
            boolean popcorn = Boolean.parseBoolean(params.getOrDefault("popcorn", "false"));
            String promo = params.getOrDefault("promo", "");

            double price = bookingService.previewPrice(screeningId, tariff, popcorn, promo);
            sendJson(exchange, HTTP_OK, Map.of("price", price));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, HTTP_BAD_REQUEST, Map.of("error", e.getMessage()));
        }
    }

    private void handleBook(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, HTTP_METHOD_NOT_ALLOWED, Map.of("error", "Очікується POST"));
            return;
        }
        try {
            BookForm form = mapper.readValue(exchange.getRequestBody(), BookForm.class);
            TariffType tariff = form.tariff == null ? TariffType.STANDARD : TariffType.valueOf(form.tariff);
            List<String> requestedSeats = (form.seatCodes != null && !form.seatCodes.isEmpty())
                    ? form.seatCodes
                    : (form.seatCode != null ? List.of(form.seatCode) : List.of());

            List<Ticket> created = bookingService.bookMultiple(
                    form.screeningId,
                    requestedSeats,
                    form.customerName,
                    form.phoneNumber,
                    tariff,
                    form.popcorn,
                    form.promoCode
            );
            if (form.payNow) {
                for (int i = 0; i < created.size(); i++) {
                    created.set(i, bookingService.pay(created.get(i).getId()));
                }
            }
            sendJson(exchange, HTTP_OK, Map.of("tickets", created, "count", created.size()));
        } catch (IllegalStateException e) {
            sendJson(exchange, HTTP_CONFLICT, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, HTTP_BAD_REQUEST, Map.of("error", e.getMessage() == null ? "Помилка даних запиту" : e.getMessage()));
        }
    }

    private void handlePay(HttpExchange exchange) throws IOException {
        handleTicketAction(exchange, true);
    }

    private void handlePayAll(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, HTTP_METHOD_NOT_ALLOWED, Map.of("error", "Очікується POST"));
            return;
        }
        try {
            int paidCount = 0;
            for (Ticket ticket : bookingService.getAllTickets()) {
                if (ticket.getStatus() == com.drivein.model.TicketStatus.RESERVED) {
                    bookingService.pay(ticket.getId());
                    paidCount++;
                }
            }
            sendJson(exchange, HTTP_OK, Map.of("paidCount", paidCount));
        } catch (Exception e) {
            sendJson(exchange, HTTP_BAD_REQUEST, Map.of("error", e.getMessage()));
        }
    }

    private void handleCancel(HttpExchange exchange) throws IOException {
        handleTicketAction(exchange, false);
    }

    private void handleTicketAction(HttpExchange exchange, boolean isPay) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, HTTP_METHOD_NOT_ALLOWED, Map.of("error", "Очікується POST"));
            return;
        }
        try {
            String ticketId = parseQuery(exchange.getRequestURI().getRawQuery()).get("id");
            Ticket updated = isPay ? bookingService.pay(ticketId) : bookingService.cancel(ticketId);
            sendJson(exchange, HTTP_OK, updated);
        } catch (IllegalStateException e) {
            sendJson(exchange, HTTP_CONFLICT, Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, HTTP_BAD_REQUEST, Map.of("error", e.getMessage()));
        }
    }

    private void handleReceipt(HttpExchange exchange) throws IOException {
        try {
            String ticketId = parseQuery(exchange.getRequestURI().getRawQuery()).get("id");
            String text = bookingService.buildReceiptText(ticketId);
            exchange.getResponseHeaders().set(
                    "Content-Disposition", "attachment; filename=\"ticket-" + ticketId + ".txt\"");
            sendText(exchange, HTTP_OK, text, "text/plain; charset=utf-8");
        } catch (IllegalArgumentException e) {
            sendJson(exchange, HTTP_BAD_REQUEST, Map.of("error", e.getMessage()));
        }
    }

    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        String json = mapper.writeValueAsString(body);
        sendText(exchange, status, json, "application/json; charset=utf-8");
    }

    private void sendText(HttpExchange exchange, int status, String content, String contentType) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isBlank()) {
            return params;
        }
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            params.put(key, value);
        }
        return params;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BookForm {
        public String screeningId;
        public String seatCode;
        public List<String> seatCodes;
        public String customerName;
        public String phoneNumber;
        public String tariff;
        public boolean popcorn;
        public String promoCode;
        public boolean payNow;
    }
}
