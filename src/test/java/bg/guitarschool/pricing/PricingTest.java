package bg.guitarschool.pricing;

import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricingTest {
    private static final BigDecimal BASE = new BigDecimal("30.00");
    private final Student adult = new Student(1, "Елена", "e@example.com", Level.ADVANCED, false);
    private final Student pupil = new Student(2, "Алекс", "a@example.com", Level.BEGINNER, true);

    @Test
    void standardPriceIsTheBasePrice() {
        assertEquals(BASE, new StandardPricing().calculate(BASE, pupil, 10));
    }

    @Test
    void volumeDiscountStartsAtTheFifthLesson() {
        PricingStrategy volume = new VolumeDiscountPricing();

        assertEquals(BASE, volume.calculate(BASE, adult, 4));
        assertEquals(new BigDecimal("27.00"), volume.calculate(BASE, adult, 5));
    }

    @Test
    void onlyPupilsGetPupilDiscount() {
        PricingStrategy discount = new PupilDiscountPricing();

        assertEquals(new BigDecimal("25.50"), discount.calculate(BASE, pupil, 1));
        assertEquals(BASE, discount.calculate(BASE, adult, 1));
    }

    @Test
    void discountsDoNotStack() {
        PricingStrategy best = new BestPricePricing(
                List.of(new VolumeDiscountPricing(), new PupilDiscountPricing()));

        assertEquals(new BigDecimal("25.50"), best.calculate(BASE, pupil, 5));
    }
}
