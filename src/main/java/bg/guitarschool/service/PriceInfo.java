package bg.guitarschool.service;

import java.math.BigDecimal;

/** Данни за цената и оставащите часове до отстъпка. */
public record PriceInfo(BigDecimal basePrice, BigDecimal nextPrice, int activeLessons,
                        int lessonsUntilVolumeDiscount, int volumePercent, int pupilPercent,
                        boolean pupil) {
}
