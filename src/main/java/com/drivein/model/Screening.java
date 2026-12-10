package com.drivein.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record Screening(
        String id,
        String title,
        String dateTime,
        String fmFrequency,
        double basePrice,
        int rows,
        int baysPerRow
) {
    private static final char FIRST_ROW = 'A';

    public Screening {
        if (id == null || id.isBlank() || title == null || title.isBlank()) {
            throw new IllegalArgumentException("ID та назва сеансу обов'язкові");
        }
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Базова ціна має бути більшою за 0");
        }
        if (rows < 1 || baysPerRow < 1) {
            throw new IllegalArgumentException("Розміри майданчика мають бути додатними");
        }
    }

    public boolean hasBay(String bayCode) {
        if (bayCode == null || bayCode.isBlank()) {
            return false;
        }
        String code = bayCode.trim().toUpperCase(Locale.ROOT);
        if (code.length() < 2) {
            return false;
        }
        int rowIndex = code.charAt(0) - FIRST_ROW;
        if (rowIndex < 0 || rowIndex >= rows) {
            return false;
        }
        try {
            int number = Integer.parseInt(code.substring(1));
            return number >= 1 && number <= baysPerRow;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public List<String> allBayCodes() {
        List<String> codes = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            char rowLetter = (char) (FIRST_ROW + r);
            for (int n = 1; n <= baysPerRow; n++) {
                codes.add(rowLetter + String.valueOf(n));
            }
        }
        return codes;
    }
}
