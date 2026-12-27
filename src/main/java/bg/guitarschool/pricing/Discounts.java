package bg.guitarschool.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Discounts {

    private Discounts() {
    }

    static BigDecimal apply(BigDecimal price, int percent) {
        return price.multiply(BigDecimal.valueOf(100 - percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
