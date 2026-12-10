package com.drivein.storage;

import com.drivein.model.TariffType;
import com.drivein.model.Ticket;
import com.drivein.model.TicketStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonTicketAdapterTest {

    @TempDir
    Path tempDir;

    @Test
    void savesTicketsToDiskAndReloadsIdenticalData() {
        Path file = tempDir.resolve("data/tickets.json");
        JsonTicketAdapter writer = new JsonTicketAdapter(file);

        Ticket t1 = Ticket.builder("S1", "Месники: Сходження Доктора Дума (2026)", "A1", "Марія")
                .id("TKT-111111")
                .phoneNumber("+380 95 555 44 33")
                .tariffType(TariffType.VIP)
                .popcorn(true)
                .promoCode("RETRO10")
                .totalPrice(394.2)
                .build();
        writer.save(t1);

        assertTrue(Files.exists(file));

        JsonTicketAdapter reader = new JsonTicketAdapter(file);
        List<Ticket> loaded = reader.findAll();

        assertEquals(1, loaded.size());
        assertEquals(t1, loaded.get(0));
        assertTrue(reader.findActive("S1", "a1").isPresent());
    }

    @Test
    void updatesExistingTicketAndIgnoresCancelledInActiveSearch() {
        Path file = tempDir.resolve("tickets.json");
        JsonTicketAdapter repo = new JsonTicketAdapter(file);

        Ticket ticket = Ticket.builder("S1", "Фільм", "B3", "Олег").id("TKT-222222").totalPrice(260).build();
        repo.save(ticket);

        ticket.markPaid();
        repo.save(ticket);
        assertEquals(1, repo.findAll().size());
        assertEquals(TicketStatus.PAID, repo.findById("TKT-222222").orElseThrow().getStatus());

        ticket.cancel();
        repo.save(ticket);
        assertTrue(repo.findActive("S1", "B3").isEmpty());
    }

    @Test
    void handlesMissingFileCorruptedJsonAndNullInput() throws IOException {
        JsonTicketAdapter missingRepo = new JsonTicketAdapter(tempDir.resolve("missing.json"));
        assertTrue(missingRepo.findAll().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> missingRepo.save(null));

        Path brokenFile = tempDir.resolve("broken.json");
        Files.writeString(brokenFile, "{ broken json", StandardCharsets.UTF_8);
        JsonTicketAdapter brokenRepo = new JsonTicketAdapter(brokenFile);
        assertThrows(IllegalStateException.class, brokenRepo::findAll);
    }
}
