package com.pse.minisupermarket.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class VoucherCodeGeneratorTest {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void shouldGenerateAllThreeVoucherCodesWithFixedClock() {
        // 2026-12-01T09:05:07.123+07:00
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T02:05:07.123Z"), VN_ZONE);
        VoucherCodeGenerator generator = new VoucherCodeGenerator(fixedClock);

        assertThat(generator.generateReceiptCode()).isEqualTo("PN-20261201-090507123");
        assertThat(generator.generateOrderCode(LocalDate.of(2026, 12, 1), 1L)).isEqualTo("HD-20261201-000001");
        assertThat(generator.generateOrderCode(LocalDate.of(2026, 12, 1), 123456L)).isEqualTo("HD-20261201-123456");
        assertThat(generator.generateAdjustmentCode()).isEqualTo("DC-20261201-090507123");
    }
}
