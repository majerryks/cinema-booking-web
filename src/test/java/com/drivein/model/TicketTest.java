package com.drivein.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TicketTest {

    @Test
    void builderCreatesValidTicketAndTrimsFields() {
        Ticket ticket = Ticket.builder("S1", "Месники: Сходження Доктора Дума (2026)", "a1", "  Іван Петренко ")
                .phoneNumber(" +380 67 123 45 67 ")
                .tariffType(TariffType.VIP)
                .popcorn(true)
                .promoCode("retro10")
                .totalPrice(350.0)
                .build();

        assertNotNull(ticket.getId());
        assertEquals("A1", ticket.getSeatCode());
        assertEquals("Іван Петренко", ticket.getCustomerName());
        assertEquals("+380 67 123 45 67", ticket.getPhoneNumber());
        assertEquals("RETRO10", ticket.getPromoCode());
        assertEquals(TicketStatus.RESERVED, ticket.getStatus());
    }

    @Test
    void builderRejectsBlankNameOrNegativePrice() {
        assertThrows(IllegalArgumentException.class, () ->
                Ticket.builder("S1", "Фільм", "A1", "   ").totalPrice(200).build());
        assertThrows(IllegalArgumentException.class, () ->
                Ticket.builder("S1", "Фільм", "A1", "Олег").totalPrice(-10).build());
    }

    @Test
    void screeningValidatesFirstLastAndInvalidSeats() {
        Screening screening = new Screening("S1", "Фільм", "19:30", "Зал 1 (IMAX)", 260, 6, 10);

        assertTrue(screening.hasSeat("A1"));
        assertTrue(screening.hasSeat("F10"));
        assertFalse(screening.hasSeat("A0"));
        assertFalse(screening.hasSeat("A11"));
        assertFalse(screening.hasSeat("G1"));
        assertFalse(screening.hasSeat(null));
    }

    @Test
    void ticketStatusTransitionsPreventDoublePayOrCancel() {
        Ticket ticket = Ticket.builder("S1", "Фільм", "B2", "Анна").totalPrice(260).build();

        ticket.markPaid();
        assertEquals(TicketStatus.PAID, ticket.getStatus());
        assertThrows(IllegalStateException.class, ticket::markPaid);

        ticket.cancel();
        assertEquals(TicketStatus.CANCELLED, ticket.getStatus());
        assertThrows(IllegalStateException.class, ticket::cancel);
        assertThrows(IllegalStateException.class, ticket::markPaid);
    }
}
