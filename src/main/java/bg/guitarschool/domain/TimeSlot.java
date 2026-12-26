package bg.guitarschool.domain;

import java.time.LocalDateTime;

/** Час, обявен от преподавател. */
public record TimeSlot(int id, int teacherId, LessonType lessonType,
                       LocalDateTime startTime, int durationMinutes) {

    public TimeSlot {
        Validate.notNull(lessonType, "lessonType");
        Validate.notNull(startTime, "startTime");
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("durationMinutes must be positive");
        }
    }

    public LocalDateTime endTime() {
        return startTime.plusMinutes(durationMinutes);
    }

    /** Час, който започва точно когато друг свършва, не се припокрива с него. */
    public boolean overlaps(TimeSlot other) {
        return startTime.isBefore(other.endTime()) && other.startTime.isBefore(endTime());
    }

    public TimeSlot withId(int newId) {
        return new TimeSlot(newId, teacherId, lessonType, startTime, durationMinutes);
    }
}
