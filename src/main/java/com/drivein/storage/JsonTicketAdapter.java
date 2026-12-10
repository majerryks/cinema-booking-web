package com.drivein.storage;

import com.drivein.model.Ticket;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class JsonTicketAdapter implements TicketRepository {

    public JsonTicketAdapter(Path filePath) {
    }

    @Override
    public Ticket save(Ticket ticket) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Optional<Ticket> findById(String id) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public List<Ticket> findAll() {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public Optional<Ticket> findActive(String screeningId, String bayCode) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
