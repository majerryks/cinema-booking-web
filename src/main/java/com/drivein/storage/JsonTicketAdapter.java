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
        List<Ticket> tickets = new ArrayList<>(findAll());
        boolean replaced = false;
        for (int i = 0; i < tickets.size(); i++) {
            if (tickets.get(i).getId().equals(ticket.getId())) {
                tickets.set(i, ticket);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            tickets.add(ticket);
        }
        try {
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            mapper.writeValue(filePath.toFile(), tickets);
            return ticket;
        } catch (IOException e) {
            throw new IllegalStateException("Помилка запису у файл: " + filePath, e);
        }
    }

    @Override
    public synchronized Optional<Ticket> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return findAll().stream()
                .filter(t -> t.getId().equals(id.trim()))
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
    public synchronized Optional<Ticket> findActive(String screeningId, String bayCode) {
        if (screeningId == null || screeningId.isBlank() || bayCode == null || bayCode.isBlank()) {
            return Optional.empty();
        }
        String code = bayCode.trim().toUpperCase(Locale.ROOT);
        return findAll().stream()
                .filter(t -> t.getStatus().isActive())
                .filter(t -> t.getScreeningId().equals(screeningId.trim()))
                .filter(t -> t.getBayCode().equals(code))
                .findFirst();
    }
}
