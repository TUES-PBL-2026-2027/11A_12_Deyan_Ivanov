package bg.guitarschool.domain;

import java.time.LocalDateTime;

/** Ученик, който чака да се освободи даден час. */
public record WaitingListEntry(int id, int slotId, int studentId, LocalDateTime createdAt) {

    public WaitingListEntry {
        Validate.notNull(createdAt, "createdAt");
    }

    public WaitingListEntry withId(int newId) {
        return new WaitingListEntry(newId, slotId, studentId, createdAt);
    }
}
