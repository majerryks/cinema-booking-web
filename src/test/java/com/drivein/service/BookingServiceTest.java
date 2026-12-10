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
    void booksFirstAndLastBoundaryBays() {
        Ticket first = service.book("S1", "A1", "Дмитро", "KA1111AA", TariffType.STANDARD, false, "");
        // S1 basePrice = 250; STUDENT = 200; +100 popcorn = 300; RETRO10 (-10%) = 270.0
        Ticket last = service.book("S1", "c6", "Олена", "", TariffType.STUDENT, true, "RETRO10");

        assertEquals("A1", first.getBayCode());
        assertEquals(250.0, first.getTotalPrice());
        assertEquals(TicketStatus.RESERVED, first.getStatus());

        assertEquals("C6", last.getBayCode());
        assertEquals(270.0, last.getTotalPrice());
    }

    @Test
    void blocksDoubleBookingOnSameScreening() {
        service.book("S1", "B2", "Іван", "", TariffType.STANDARD, false, "");

        assertThrows(IllegalStateException.class, () ->
                service.book("S1", "B2", "Петро", "", TariffType.STANDARD, false, ""));

        // Те саме місце на інший сеанс бронюється вільно
        Ticket otherScreening = service.book("S2", "B2", "Петро", "", TariffType.STANDARD, false, "");
        assertEquals("S2", otherScreening.getScreeningId());
    }

    @Test
    void paysCancelsAndAllowsRebookingReleasedBay() {
        Ticket ticket = service.book("S1", "A3", "Марія", "", TariffType.VIP, false, "");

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
    void rejectsInvalidInputsAndBuildsReceiptText() {
        assertThrows(IllegalArgumentException.class, () ->
                service.book("UNKNOWN", "A1", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "A0", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "D1", "Іван", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () ->
                service.book("S1", "A1", "  ", "", TariffType.STANDARD, false, ""));
        assertThrows(IllegalArgumentException.class, () -> service.cancel("NO-SUCH-ID"));
        assertThrows(IllegalArgumentException.class, () -> service.pay(null));

        Ticket created = service.book("S1", "B4", "Софія", "BC7777EE", TariffType.STANDARD, true, "");
        String receipt = service.buildReceiptText(created.getId());
        assertTrue(receipt.contains(created.getId()));
        assertTrue(receipt.contains("B4"));
        assertTrue(receipt.contains("Софія"));
        assertTrue(receipt.contains("104.5 FM"));
    }
}
