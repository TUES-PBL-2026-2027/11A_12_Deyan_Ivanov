package bg.guitarschool.pricing;

import bg.guitarschool.domain.Student;

import java.math.BigDecimal;

/** Ученическа отстъпка. */
public class PupilDiscountPricing implements PricingStrategy {
    public static final int PERCENT = 15;

    @Override
    public BigDecimal calculate(BigDecimal basePrice, Student student, int lessonNumber) {
        return student.isPupil() ? Discounts.apply(basePrice, PERCENT) : basePrice;
    }
}
