package bg.guitarschool.service;

import bg.guitarschool.domain.Teacher;
import bg.guitarschool.domain.TimeSlot;

/** Един час и дали е свободен, зает или записан от конкретния ученик. */
public record SlotStatus(TimeSlot slot, Teacher teacher, int bookedByStudentId) {
    public boolean isFree() {
        return bookedByStudentId == 0;
    }
}
