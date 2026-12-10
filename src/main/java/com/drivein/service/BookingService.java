package com.drivein.service;

import com.drivein.model.Screening;
import com.drivein.model.TariffType;
import com.drivein.model.Ticket;
import com.drivein.pricing.PricingCalculator;
import com.drivein.storage.TicketRepository;

import java.util.List;
import java.util.Locale;

public class BookingService {

    private static final int HALL_ROWS = 6;
    private static final int SEATS_PER_ROW = 10;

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
                new Screening("S1", "Месники: Сходження Доктора Дума (2026)", "Сьогодні, 19:30", "Зал 1 (IMAX)", 260.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S2", "Дюна: Частина третя (2026)", "Сьогодні, 21:00", "Зал 1 (IMAX)", 280.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S3", "Людина-павук: Абсолютно новий день (2026)", "Сьогодні, 18:15", "Зал 2 (Dolby Atmos)", 240.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S4", "Одіссея (2026)", "Завтра, 20:00", "Зал 1 (IMAX)", 270.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S5", "Голодні ігри: Світанок жнив (2026)", "Завтра, 19:00", "Зал 3 (2D)", 210.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S6", "Шрек 5 (2026)", "Сб, 16:00", "Зал 4 (3D)", 190.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S7", "Історія іграшок 5 (2026)", "Нд, 14:30", "Зал 4 (2D)", 180.0, HALL_ROWS, SEATS_PER_ROW),
                new Screening("S8", "Диявол носить Prada 2 (2026)", "Пт, 20:45", "Зал 2 (Dolby Atmos)", 220.0, HALL_ROWS, SEATS_PER_ROW)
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
            String seatCode,
            String customerName,
            String phoneNumber,
            TariffType tariff,
            boolean popcorn,
            String promoCode
    ) {
        Screening screening = requireScreening(screeningId);
        if (!screening.hasSeat(seatCode)) {
            throw new IllegalArgumentException("Місце у залі не існує: " + seatCode);
        }

        String normalizedSeat = seatCode.trim().toUpperCase(Locale.ROOT);
        if (repository.findActive(screening.id(), normalizedSeat).isPresent()) {
            throw new IllegalStateException("Місце " + normalizedSeat + " вже зайняте!");
        }

        double price = calculator.calculate(screening.basePrice(), tariff, popcorn, promoCode);
        Ticket ticket = Ticket.builder(screening.id(), screening.title(), normalizedSeat, customerName)
                .phoneNumber(phoneNumber)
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

        String hall = screening == null ? "-" : screening.hallName();
        String time = screening == null ? "-" : screening.dateTime();

        return "=== КВИТОК КІНОТЕАТРУ «СІНЕМА ХОЛ» ===\n"
                + "Номер квитка:   " + ticket.getId() + "\n"
                + "Фільм:          " + ticket.getMovieTitle() + "\n"
                + "Час сеансу:     " + time + "\n"
                + "Кінозал:        " + hall + "\n"
                + "Місце в залі:   " + ticket.getSeatCode() + "\n"
                + "Відвідувач:     " + ticket.getCustomerName() + "\n"
                + "Номер телефону: " + (ticket.getPhoneNumber().isBlank() ? "не вказано" : ticket.getPhoneNumber()) + "\n"
                + "Тариф:          " + ticket.getTariffType().getLabel() + "\n"
                + "Попкорн:        " + (ticket.isPopcorn() ? "Так" : "Ні") + "\n"
                + "Статус:         " + ticket.getStatus().getLabel() + "\n"
                + "Сума:           " + ticket.getTotalPrice() + " грн\n"
                + "======================================\n";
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
