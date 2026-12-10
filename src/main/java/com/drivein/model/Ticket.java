package com.drivein.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Ticket {

    private static final String ID_PREFIX = "TKT-";
    private static final int ID_LENGTH = 6;

    private String id;
    private String screeningId;
    private String movieTitle;
    private String seatCode;
    private String customerName;
    private String phoneNumber;
    private TariffType tariffType;
    private boolean popcorn;
    private String promoCode;
    private double totalPrice;
    private TicketStatus status;

    public Ticket() {
        // Потрібен для Jackson
    }

    private Ticket(Builder builder) {
        this.id = builder.id;
        this.screeningId = builder.screeningId;
        this.movieTitle = builder.movieTitle;
        this.seatCode = builder.seatCode;
        this.customerName = builder.customerName;
        this.phoneNumber = builder.phoneNumber;
        this.tariffType = builder.tariffType;
        this.popcorn = builder.popcorn;
        this.promoCode = builder.promoCode;
        this.totalPrice = builder.totalPrice;
        this.status = builder.status;
    }

    public static Builder builder(String screeningId, String movieTitle, String seatCode, String customerName) {
        return new Builder(screeningId, movieTitle, seatCode, customerName);
    }

    public void markPaid() {
        if (status != TicketStatus.RESERVED) {
            throw new IllegalStateException("Оплатити можна лише заброньований квиток");
        }
        this.status = TicketStatus.PAID;
    }

    public void cancel() {
        if (status == TicketStatus.CANCELLED) {
            throw new IllegalStateException("Квиток вже скасовано");
        }
        this.status = TicketStatus.CANCELLED;
    }

    public String getId() { return id; }
    public String getScreeningId() { return screeningId; }
    public String getMovieTitle() { return movieTitle; }
    public String getSeatCode() { return seatCode; }
    public String getCustomerName() { return customerName; }
    public String getPhoneNumber() { return phoneNumber == null ? "" : phoneNumber; }
    public TariffType getTariffType() { return tariffType; }
    public boolean isPopcorn() { return popcorn; }
    public String getPromoCode() { return promoCode; }
    public double getTotalPrice() { return totalPrice; }
    public TicketStatus getStatus() { return status; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ticket other)) return false;
        return popcorn == other.popcorn
                && Double.compare(totalPrice, other.totalPrice) == 0
                && Objects.equals(id, other.id)
                && Objects.equals(screeningId, other.screeningId)
                && Objects.equals(movieTitle, other.movieTitle)
                && Objects.equals(seatCode, other.seatCode)
                && Objects.equals(customerName, other.customerName)
                && Objects.equals(getPhoneNumber(), other.getPhoneNumber())
                && tariffType == other.tariffType
                && Objects.equals(promoCode, other.promoCode)
                && status == other.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, screeningId, movieTitle, seatCode, customerName,
                getPhoneNumber(), tariffType, popcorn, promoCode, totalPrice, status);
    }

    public static class Builder {
        private String id;
        private final String screeningId;
        private final String movieTitle;
        private final String seatCode;
        private final String customerName;
        private String phoneNumber = "";
        private TariffType tariffType = TariffType.STANDARD;
        private boolean popcorn = false;
        private String promoCode = "";
        private double totalPrice;
        private TicketStatus status = TicketStatus.RESERVED;

        private Builder(String screeningId, String movieTitle, String seatCode, String customerName) {
            this.screeningId = screeningId;
            this.movieTitle = movieTitle;
            this.seatCode = seatCode;
            this.customerName = customerName;
        }

        public Builder id(String id) { this.id = id; return this; }
        public Builder phoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber == null ? "" : phoneNumber.trim(); return this; }
        public Builder tariffType(TariffType tariffType) { this.tariffType = tariffType; return this; }
        public Builder popcorn(boolean popcorn) { this.popcorn = popcorn; return this; }
        public Builder promoCode(String promoCode) { this.promoCode = promoCode == null ? "" : promoCode.trim().toUpperCase(Locale.ROOT); return this; }
        public Builder totalPrice(double totalPrice) { this.totalPrice = totalPrice; return this; }
        public Builder status(TicketStatus status) { this.status = status; return this; }

        public Ticket build() {
            if (screeningId == null || screeningId.isBlank()) {
                throw new IllegalArgumentException("Сеанс обов'язковий");
            }
            if (movieTitle == null || movieTitle.isBlank()) {
                throw new IllegalArgumentException("Назва фільму обов'язкова");
            }
            if (seatCode == null || seatCode.isBlank()) {
                throw new IllegalArgumentException("Номер місця обов'язковий");
            }
            if (customerName == null || customerName.isBlank()) {
                throw new IllegalArgumentException("Ім'я відвідувача не може бути порожнім");
            }
            if (tariffType == null) {
                throw new IllegalArgumentException("Тариф обов'язковий");
            }
            if (totalPrice < 0) {
                throw new IllegalArgumentException("Ціна не може бути від'ємною");
            }
            if (status == null) {
                throw new IllegalArgumentException("Статус обов'язковий");
            }

            Builder clean = new Builder(
                    screeningId.trim(),
                    movieTitle.trim(),
                    seatCode.trim().toUpperCase(Locale.ROOT),
                    customerName.trim()
            );
            clean.id = (id == null || id.isBlank())
                    ? ID_PREFIX + UUID.randomUUID().toString().substring(0, ID_LENGTH).toUpperCase(Locale.ROOT)
                    : id.trim();
            clean.phoneNumber = phoneNumber;
            clean.tariffType = tariffType;
            clean.popcorn = popcorn;
            clean.promoCode = promoCode;
            clean.totalPrice = Math.round(totalPrice * 100.0) / 100.0;
            clean.status = status;
            return new Ticket(clean);
        }
    }
}
