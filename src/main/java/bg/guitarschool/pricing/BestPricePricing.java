package bg.guitarschool.pricing;

import bg.guitarschool.domain.Student;

import java.math.BigDecimal;
import java.util.List;

/** Отстъпките не се сумират: важи най-ниската цена. */
public class BestPricePricing implements PricingStrategy {
    private final List<PricingStrategy> strategies;

    public BestPricePricing(List<PricingStrategy> strategies) {
        this.strategies = List.copyOf(strategies);
    }

    @Override
    public BigDecimal calculate(BigDecimal basePrice, Student student, int lessonNumber) {
        return strategies.stream()
                .map(strategy -> strategy.calculate(basePrice, student, lessonNumber))
                .min(BigDecimal::compareTo)
                .orElse(basePrice);
    }
}
