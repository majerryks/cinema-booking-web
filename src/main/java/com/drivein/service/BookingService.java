package com.drivein.service;

import com.drivein.model.Screening;
import com.drivein.model.TariffType;
import com.drivein.model.Ticket;
import com.drivein.pricing.PricingCalculator;
import com.drivein.storage.TicketRepository;

import java.util.List;

public class BookingService {

    public BookingService(TicketRepository repository, PricingCalculator calculator) {
    }

    public List<Screening> getScreenings() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public double previewPrice(String screeningId, TariffType tariff, boolean popcorn, String promoCode) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public Ticket book(
            String screeningId,
            String bayCode,
            String customerName,
            String carPlate,
            TariffType tariff,
            boolean popcorn,
            String promoCode
    ) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public Ticket pay(String ticketId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public Ticket cancel(String ticketId) {
        throw new UnsupportedOperationException("Not implemented");
    }

    public List<Ticket> getAllTickets() {
        throw new UnsupportedOperationException("Not implemented");
    }

    public String buildReceiptText(String ticketId) {
        throw new UnsupportedOperationException("Not implemented");
    }
}
