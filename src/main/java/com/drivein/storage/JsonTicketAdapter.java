package com.drivein.storage;

import com.drivein.model.Ticket;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class JsonTicketAdapter implements TicketRepository {

    private static final TypeReference<List<Ticket>> TICKET_LIST_TYPE = new TypeReference<>() {};

    private final Path filePath;
    private final ObjectMapper mapper;

    public JsonTicketAdapter(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException("Шлях до файлу не може бути null");
        }
        this.filePath = filePath;
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    @Override
    public synchronized Ticket save(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("Квиток не може бути null");
        }
        List<Ticket> updated = upsert(findAll(), ticket);
        writeAll(updated);
        return ticket;
    }

    @Override
    public synchronized Optional<Ticket> findById(String id) {
        if (isBlank(id)) {
            return Optional.empty();
        }
        String trimmedId = id.trim();
        return findAll().stream()
                .filter(t -> t.getId().equals(trimmedId))
                .findFirst();
    }

    @Override
    public synchronized List<Ticket> findAll() {
        if (Files.notExists(filePath)) {
            return List.of();
        }
        try {
            if (Files.size(filePath) == 0) {
                return List.of();
            }
            return mapper.readValue(filePath.toFile(), TICKET_LIST_TYPE);
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося прочитати JSON-файл: " + filePath, e);
        }
    }

    @Override
    public synchronized Optional<Ticket> findActive(String screeningId, String seatCode) {
        if (isBlank(screeningId) || isBlank(seatCode)) {
            return Optional.empty();
        }
        String normalizedScreening = screeningId.trim();
        String normalizedSeat = seatCode.trim().toUpperCase(Locale.ROOT);
        return findAll().stream()
                .filter(t -> t.getStatus() != null && t.getStatus().isActive())
                .filter(t -> normalizedScreening.equals(t.getScreeningId()))
                .filter(t -> normalizedSeat.equals(t.getSeatCode()))
                .findFirst();
    }

    private List<Ticket> upsert(List<Ticket> existing, Ticket ticket) {
        List<Ticket> result = new ArrayList<>(existing);
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i).getId().equals(ticket.getId())) {
                result.set(i, ticket);
                return result;
            }
        }
        result.add(ticket);
        return result;
    }

    private void writeAll(List<Ticket> tickets) {
        try {
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            mapper.writeValue(filePath.toFile(), tickets);
        } catch (IOException e) {
            throw new IllegalStateException("Помилка запису у файл: " + filePath, e);
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
