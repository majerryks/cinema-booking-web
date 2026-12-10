package com.drivein.storage;

import com.drivein.model.Ticket;

import java.util.List;
import java.util.Optional;

public interface TicketRepository {
    Ticket save(Ticket ticket);
    Optional<Ticket> findById(String id);
    List<Ticket> findAll();
    Optional<Ticket> findActive(String screeningId, String bayCode);
}
