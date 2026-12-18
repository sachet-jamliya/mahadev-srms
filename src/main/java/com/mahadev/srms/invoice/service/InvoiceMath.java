package com.mahadev.srms.invoice.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Money rules for invoices: GST-inclusive price split, financial year, and amounts in Indian words. */
public final class InvoiceMath {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final String[] ONES = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
    private static final String[] TENS = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

    private InvoiceMath() {
    }

    static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    /** Taxable value of a GST-inclusive price: price / (1 + rate/100). */
    static BigDecimal taxableValue(BigDecimal inclusivePrice, BigDecimal gstRate) {
        BigDecimal divisor = BigDecimal.ONE.add(gstRate.divide(HUNDRED, 6, RoundingMode.HALF_UP));
        return inclusivePrice.divide(divisor, 2, RoundingMode.HALF_UP);
    }

    /** Indian financial year of a date, e.g. 2026-12-01 -> "2026-27", 2027-03-31 -> "2026-27". */
    static String financialYear(LocalDate date) {
        int start = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return "%d-%02d".formatted(start, (start + 1) % 100);
    }

    /** e.g. 125000.50 -> "Rupees One Lakh Twenty Five Thousand and Fifty Paise Only" */
    public static String rupeesInWords(BigDecimal amount) {
        BigDecimal value = money(amount);
        long rupees = value.longValue();
        int paise = value.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        StringBuilder words = new StringBuilder("Rupees ").append(rupees == 0 ? "Zero" : indian(rupees));
        if (paise > 0) {
            words.append(" and ").append(belowHundred(paise)).append(" Paise");
        }
        return words.append(" Only").toString();
    }

    private static String indian(long n) {
        StringBuilder sb = new StringBuilder();
        long crore = n / 10_000_000;
        n %= 10_000_000;
        if (crore > 0) {
            sb.append(indian(crore)).append(" Crore ");
        }
        long lakh = n / 100_000;
        n %= 100_000;
        if (lakh > 0) {
            sb.append(belowHundred((int) lakh)).append(" Lakh ");
        }
        long thousand = n / 1000;
        n %= 1000;
        if (thousand > 0) {
            sb.append(belowHundred((int) thousand)).append(" Thousand ");
        }
        long hundred = n / 100;
        n %= 100;
        if (hundred > 0) {
            sb.append(ONES[(int) hundred]).append(" Hundred ");
        }
        if (n > 0) {
            sb.append(belowHundred((int) n));
        }
        return sb.toString().trim();
    }

    private static String belowHundred(int n) {
        if (n < 20) {
            return ONES[n];
        }
        return (TENS[n / 10] + " " + ONES[n % 10]).trim();
    }
}
