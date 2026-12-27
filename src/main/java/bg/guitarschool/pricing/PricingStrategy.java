package bg.guitarschool.pricing;

import bg.guitarschool.domain.Student;

import java.math.BigDecimal;

/** Правило за цена на урок. Ново правило = нов клас. */
public interface PricingStrategy {

    /** lessonNumber е поредният активен урок на ученика, включително новия. */
    BigDecimal calculate(BigDecimal basePrice, Student student, int lessonNumber);
}
