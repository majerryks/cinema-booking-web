package com.drivein.service;

import com.drivein.model.Screening;
import com.drivein.model.TariffType;
import com.drivein.model.Ticket;
import com.drivein.pricing.PricingCalculator;
import com.drivein.storage.TicketRepository;

import java.util.List;
import java.util.Locale;

public class BookingService {

    private static final int DEFAULT_ROWS = 3;
    private static final int DEFAULT_BAYS_PER_ROW = 6;
    private static final double FIRST_SCREENING_PRICE = 250.0;
    private static final double SECOND_SCREENING_PRICE = 270.0;
    private static final double THIRD_SCREENING_PRICE = 220.0;

    private final TicketRepository repository;
    private final PricingCalculator calculator;
    private final List<Screening> screenings;

    public BookingService(TicketRepository repository, PricingCalculator calculator) {
        if (repository == null || calculator == null) {
            throw new IllegalArgumentException("Репозиторій та калькулятор обов'язкові");
        }
        this.repository = repository;
        this.calculator = calculator;
        this.screenings = List.of(
                new Screening("S1", "Назад у майбутнє (1985)", "Пт, 21:00", "104.5 FM",
                        FIRST_SCREENING_PRICE, DEFAULT_ROWS, DEFAULT_BAYS_PER_ROW),
                new Screening("S2", "Кримінальне чтиво (1994)", "Сб, 22:00", "101.9 FM",
                        SECOND_SCREENING_PRICE, DEFAULT_ROWS, DEFAULT_BAYS_PER_ROW),
                new Screening("S3", "Бріолін (1978)", "Нд, 20:30", "98.7 FM",
                        THIRD_SCREENING_PRICE, DEFAULT_ROWS, DEFAULT_BAYS_PER_ROW)
        );
    }

    public List<Screening> getScreenings() {
        return screenings;
    }

    public double previewPrice(String screeningId, TariffType tariff, boolean popcorn, String promoCode) {
        Screening screening = requireScreening(screeningId);
        return calculator.calculate(screening.basePrice(), tariff, popcorn, promoCode);
    }

    public synchronized Ticket book(
            String screeningId,
            String bayCode,
            String customerName,
            String carPlate,
            TariffType tariff,
            boolean popcorn,
            String promoCode
    ) {
        Screening screening = requireScreening(screeningId);
        if (!screening.hasBay(bayCode)) {
            throw new IllegalArgumentException("Паркомісце не існує: " + bayCode);
        }

        String normalizedBay = bayCode.trim().toUpperCase(Locale.ROOT);
        if (repository.findActive(screening.id(), normalizedBay).isPresent()) {
            throw new IllegalStateException("Паркомісце " + normalizedBay + " вже зайняте!");
        }

        double price = calculator.calculate(screening.basePrice(), tariff, popcorn, promoCode);
        Ticket ticket = Ticket.builder(screening.id(), screening.title(), normalizedBay, customerName)
                .carPlate(carPlate)
                .tariffType(tariff)
                .popcorn(popcorn)
                .promoCode(promoCode)
                .totalPrice(price)
                .build();

        return repository.save(ticket);
    }

    public synchronized Ticket pay(String ticketId) {
        Ticket ticket = requireTicket(ticketId);
        ticket.markPaid();
        return repository.save(ticket);
    }

    public synchronized Ticket cancel(String ticketId) {
        Ticket ticket = requireTicket(ticketId);
        ticket.cancel();
        return repository.save(ticket);
    }

    public List<Ticket> getAllTickets() {
        return repository.findAll();
    }

    public String buildReceiptText(String ticketId) {
        Ticket ticket = requireTicket(ticketId);
        Screening screening = screenings.stream()
                .filter(s -> s.id().equals(ticket.getScreeningId()))
                .findFirst()
                .orElse(null);

        String fm = screening == null ? "-" : screening.fmFrequency();
        String time = screening == null ? "-" : screening.dateTime();

        return "=== КВИТОК АВТОКІНОТЕАТРУ «РЕТРО ЕКРАН» ===\n"
                + "Номер квитка: " + ticket.getId() + "\n"
                + "Фільм:        " + ticket.getMovieTitle() + "\n"
                + "Час показу:   " + time + "\n"
                + "FM-частота:   " + fm + "\n"
                + "Паркомісце:   " + ticket.getBayCode() + "\n"
                + "Відвідувач:   " + ticket.getCustomerName() + "\n"
                + "Номер авто:   " + (ticket.getCarPlate().isBlank() ? "не вказано" : ticket.getCarPlate()) + "\n"
                + "Тариф:        " + ticket.getTariffType().getLabel() + "\n"
                + "Попкорн:      " + (ticket.isPopcorn() ? "Так" : "Ні") + "\n"
                + "Статус:       " + ticket.getStatus().getLabel() + "\n"
                + "Сума:         " + ticket.getTotalPrice() + " грн\n"
                + "===========================================\n";
    }

    private Screening requireScreening(String screeningId) {
        return screenings.stream()
                .filter(s -> s.id().equals(screeningId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Сеанс не знайдено: " + screeningId));
    }

    private Ticket requireTicket(String ticketId) {
        return repository.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Квиток не знайдено: " + ticketId));
    }
}
