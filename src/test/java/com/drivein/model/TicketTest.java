package com.drivein.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TicketTest {

    @Test
    void builderCreatesValidTicketAndTrimsFields() {
        Ticket ticket = Ticket.builder("S1", "Назад у майбутнє", "a1", "  Іван Петренко ")
                .carPlate("aa1234bb")
                .tariffType(TariffType.VIP)
                .popcorn(true)
                .promoCode("retro10")
                .totalPrice(350.0)
                .build();

        assertNotNull(ticket.getId());
        assertEquals("A1", ticket.getBayCode());
        assertEquals("Іван Петренко", ticket.getCustomerName());
        assertEquals("AA1234BB", ticket.getCarPlate());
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
    void screeningValidatesFirstLastAndInvalidBays() {
        Screening screening = new Screening("S1", "Фільм", "21:00", "104.5 FM", 250, 3, 6);

        assertTrue(screening.hasBay("A1"));
        assertTrue(screening.hasBay("C6"));
        assertFalse(screening.hasBay("A0"));
        assertFalse(screening.hasBay("A7"));
        assertFalse(screening.hasBay("D1"));
        assertFalse(screening.hasBay(null));
    }

    @Test
    void ticketStatusTransitionsPreventDoublePayOrCancel() {
        Ticket ticket = Ticket.builder("S1", "Фільм", "B2", "Анна").totalPrice(250).build();

        ticket.markPaid();
        assertEquals(TicketStatus.PAID, ticket.getStatus());
        assertThrows(IllegalStateException.class, ticket::markPaid);

        ticket.cancel();
        assertEquals(TicketStatus.CANCELLED, ticket.getStatus());
        assertThrows(IllegalStateException.class, ticket::cancel);
        assertThrows(IllegalStateException.class, ticket::markPaid);
    }
}
