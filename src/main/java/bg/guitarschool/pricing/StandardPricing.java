package bg.guitarschool.pricing;

import bg.guitarschool.domain.Student;

import java.math.BigDecimal;

public class StandardPricing implements PricingStrategy {
    @Override
    public BigDecimal calculate(BigDecimal basePrice, Student student, int lessonNumber) {
        return basePrice;
    }
}
