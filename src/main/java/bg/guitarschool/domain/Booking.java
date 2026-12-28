package bg.guitarschool.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Записване на ученик в час. Отказаните записвания се пазят като история. */
public record Booking(int id, int studentId, int slotId, BookingStatus status,
                      BigDecimal price, LocalDateTime createdAt) {

    public Booking {
        Validate.notNull(status, "status");
        Validate.notNull(price, "price");
        Validate.notNull(createdAt, "createdAt");
        if (price.signum() < 0) {
            throw new IllegalArgumentException("price must not be negative");
        }
    }

    public boolean isActive() {
        return status == BookingStatus.CONFIRMED;
    }

    public Booking cancelled() {
        return new Booking(id, studentId, slotId, BookingStatus.CANCELLED, price, createdAt);
    }

    public Booking withId(int newId) {
        return new Booking(newId, studentId, slotId, status, price, createdAt);
    }

    public Booking withPrice(BigDecimal newPrice) {
        return new Booking(id, studentId, slotId, status, newPrice, createdAt);
    }
}
