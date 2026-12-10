package com.drivein.service;

import com.drivein.model.TariffType;
import com.drivein.model.Ticket;
import com.drivein.model.TicketStatus;
import com.drivein.pricing.PricingCalculator;
import com.drivein.storage.JsonTicketAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookingServiceTest {

    @TempDir
    Path tempDir;

    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(
                new JsonTicketAdapter(tempDir.resolve("tickets.json")),
                PricingCalculator.createDefault()
        );
    }

    @Test
    void booksFirstAndLastBoundarySeatsInSixtySeatHall() {
        Ticket first = service.book("S1", "A1", "Дмитро", "+380 67 111 22 33", TariffType.STANDARD, false, "");
        // S1 basePrice = 260; STUDENT = 208; +100 popcorn = 308; RETRO10 (-10%) = 277.2
        Ticket last = service.book("S1", "f10", "Олена", "", TariffType.STUDENT, true, "RETRO10");

        assertEquals(8, service.getScreenings().size());
        assertEquals("A1", first.getSeatCode());
        assertEquals(260.0, first.getTotalPrice());
        assertEquals(TicketStatus.RESERVED, first.getStatus());

        assertEquals("F10", last.getSeatCode());
        assertEquals(277.2, last.getTotalPrice());
    }

    @Test
    void booksMultipleSeatsAtOnceAndRejectsAllIfOneIsAlreadyBooked() {
        List<Ticket> group = service.bookMultiple(
                "S1", List.of("C4", "c5", "C6"), "Катерина", "+380 99 123 45 67",
                TariffType.STANDARD, false, ""
        );

        assertEquals(3, group.size());
        assertEquals(List.of("C4", "C5", "C6"), group.stream().map(Ticket::getSeatCode).toList());
        assertEquals(3, service.getAllTickets().size());

        // Якщо одне місце зі списку (C5) зайняте — не має забронюватись жодне з (C3, C5)
        assertThrows(IllegalStateException.class, () -> service.bookMultiple(
                "S1", List.of("C3", "C5"), "Віктор", "", TariffType.STANDARD, false, ""
        ));
        assertEquals(3, service.getAllTickets().size());

        assertThrows(IllegalArgumentException.class, () -> service.bookMultiple(
                "S1", List.of(), "Віктор", "", TariffType.STANDARD, false, ""
        ));
    }

    @Test
    void blocksDoubleBookingOnSameScreening() {
        service.book("S1", "B2", "Іван", "", TariffType.STANDARD, false, "");

        assertThrows(IllegalStateException.class, () ->
                service.book("S1", "B2", "Петро", "", TariffType.STANDARD, false, ""));

        Ticket otherScreening = service.book("S2", "B2", "Петро", "", TariffType.STANDARD, false, "");
        assertEquals("S2", otherScreening.getScreeningId());
    }

    @Test
    void paysCancelsAndAllowsRebookingReleasedSeat() {
        Ticket ticket = service.book("S1", "A3", "Марія", "+380 50 333 22 11", TariffType.VIP, false, "");

        Ticket paid = service.pay(ticket.getId());
        assertEquals(TicketStatus.PAID, paid.getStatus());
        assertThrows(IllegalStateException.class, () -> service.pay(ticket.getId()));

        Ticket cancelled = service.cancel(ticket.getId());
        assertEquals(TicketStatus.CANCELLED, cancelled.getStatus());
        assertThrows(IllegalStateException.class, () -> service.cancel(ticket.getId()));

        Ticket rebooked = service.book("S1", "A3", "Максим", "", TariffType.STANDARD, false, "");
        assertEquals(TicketStatus.RESERVED, rebooked.getStatus());
    }

    @Test
    void rejectsInvalidInputsAndBuildsReceiptTextWithPhoneAndHall() {
        assertThrows(IllegalArgumentException.class, () ->
                service.book("UNKNOWN", "A1", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "A0", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "A11", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "G1", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "A1", "  ", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () -> service.cancel("NO-SUCH-ID"));
        assertThrows(IllegalArgumentException.class, () -> service.pay(null));

        Ticket created = service.book("S1", "C5", "Софія", "+380 63 999 88 77", TariffType.STANDARD, true, "");
        String receipt = service.buildReceiptText(created.getId());
        assertTrue(receipt.contains(created.getId()));
        assertTrue(receipt.contains("C5"));
        assertTrue(receipt.contains("Софія"));
        assertTrue(receipt.contains("+380 63 999 88 77"));
        assertTrue(receipt.contains("Зал 1 (IMAX)"));
    }
}
