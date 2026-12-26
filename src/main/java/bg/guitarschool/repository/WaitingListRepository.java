package bg.guitarschool.repository;

import bg.guitarschool.domain.WaitingListEntry;

import java.util.List;

public interface WaitingListRepository {
    WaitingListEntry save(WaitingListEntry entry);

    List<WaitingListEntry> findBySlotId(int slotId);

    void delete(int slotId, int studentId);
}
