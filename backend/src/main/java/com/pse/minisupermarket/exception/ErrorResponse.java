package com.pse.minisupermarket.exception;

import java.time.OffsetDateTime;
import java.util.List;

public record ErrorResponse(
        String code,
        String message,
        List<?> details,
        String path,
        OffsetDateTime timestamp
) {
}
