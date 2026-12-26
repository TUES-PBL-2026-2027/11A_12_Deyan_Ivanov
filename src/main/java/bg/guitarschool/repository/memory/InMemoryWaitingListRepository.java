package bg.guitarschool.repository.memory;

import bg.guitarschool.domain.WaitingListEntry;
import bg.guitarschool.repository.WaitingListRepository;

import java.util.ArrayList;
import java.util.List;

public class InMemoryWaitingListRepository implements WaitingListRepository {
    private final List<WaitingListEntry> entries = new ArrayList<>();
    private int nextId = 1;

    @Override
    public WaitingListEntry save(WaitingListEntry entry) {
        boolean alreadyWaiting = findBySlotId(entry.slotId()).stream()
                .anyMatch(e -> e.studentId() == entry.studentId());
        if (alreadyWaiting) {
            throw new IllegalStateException("student is already on the waiting list");
        }
        WaitingListEntry saved = entry.withId(nextId++);
        entries.add(saved);
        return saved;
    }

    @Override
    public List<WaitingListEntry> findBySlotId(int slotId) {
        return entries.stream().filter(e -> e.slotId() == slotId).toList();
    }

    @Override
    public void delete(int slotId, int studentId) {
        entries.removeIf(e -> e.slotId() == slotId && e.studentId() == studentId);
    }
}
