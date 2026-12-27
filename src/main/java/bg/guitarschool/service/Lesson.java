package bg.guitarschool.service;

import bg.guitarschool.domain.Booking;
import bg.guitarschool.domain.TimeSlot;

/** Записване заедно с часа, за който е. */
public record Lesson(Booking booking, TimeSlot slot) {
}
