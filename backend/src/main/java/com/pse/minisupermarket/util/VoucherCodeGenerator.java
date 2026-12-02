package com.pse.minisupermarket.util;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Sinh mã chứng từ (PN-, HD-, DC-) theo Mục 5.3 dùng bean Clock (R-03).
 */
@Component
@RequiredArgsConstructor
public class VoucherCodeGenerator {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmssSSS");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final Clock clock;

    public String generateReceiptCode() {
        return "PN-" + LocalDateTime.now(clock).format(DATE_TIME_FMT);
    }

    public String generateOrderCode(LocalDate businessDate, long orderId) {
        return String.format("HD-%s-%06d", businessDate.format(DATE_FMT), orderId);
    }

    public String generateAdjustmentCode() {
        return "DC-" + LocalDateTime.now(clock).format(DATE_TIME_FMT);
    }
}
