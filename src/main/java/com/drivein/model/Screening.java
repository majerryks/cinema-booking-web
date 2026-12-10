package com.drivein.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record Screening(
        String id,
        String title,
        String dateTime,
        String hallName,
        double basePrice,
        int rows,
        int seatsPerRow
) {
    private static final char FIRST_ROW = 'A';

    public Screening {
        if (id == null || id.isBlank() || title == null || title.isBlank()) {
            throw new IllegalArgumentException("ID та назва сеансу обов'язкові");
        }
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Базова ціна має бути більшою за 0");
        }
        if (rows < 1 || seatsPerRow < 1) {
            throw new IllegalArgumentException("Розміри залу мають бути додатними");
        }
    }

    public boolean hasSeat(String seatCode) {
        if (seatCode == null || seatCode.isBlank()) {
            return false;
        }
        String code = seatCode.trim().toUpperCase(Locale.ROOT);
        if (code.length() < 2) {
            return false;
        }
        int rowIndex = code.charAt(0) - FIRST_ROW;
        if (rowIndex < 0 || rowIndex >= rows) {
            return false;
        }
        try {
            int number = Integer.parseInt(code.substring(1));
            return number >= 1 && number <= seatsPerRow;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public List<String> allSeatCodes() {
        List<String> codes = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            char rowLetter = (char) (FIRST_ROW + r);
            for (int n = 1; n <= seatsPerRow; n++) {
                codes.add(rowLetter + String.valueOf(n));
            }
        }
        return codes;
    }
}
