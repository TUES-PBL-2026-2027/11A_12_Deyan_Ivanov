package bg.guitarschool.pricing;

import bg.guitarschool.domain.Student;

import java.math.BigDecimal;

/** Отстъпка от петия урок нататък. */
public class VolumeDiscountPricing implements PricingStrategy {
    public static final int MIN_LESSONS = 5;
    public static final int PERCENT = 10;

    @Override
    public BigDecimal calculate(BigDecimal basePrice, Student student, int lessonNumber) {
        return lessonNumber >= MIN_LESSONS ? Discounts.apply(basePrice, PERCENT) : basePrice;
    }
}
