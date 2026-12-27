package bg.guitarschool.notification;

import bg.guitarschool.domain.TimeSlot;

/** Реагира на освободен час (Observer). */
public interface SlotListener {
    void onSlotFreed(TimeSlot slot);
}
