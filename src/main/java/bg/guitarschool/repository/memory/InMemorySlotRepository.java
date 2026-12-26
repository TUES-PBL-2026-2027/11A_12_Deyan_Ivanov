package bg.guitarschool.repository.memory;

import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.repository.SlotRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemorySlotRepository implements SlotRepository {
    private final Map<Integer, TimeSlot> slots = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public TimeSlot save(TimeSlot slot) {
        TimeSlot saved = slot.id() == 0 ? slot.withId(nextId++) : slot;
        slots.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<TimeSlot> findById(int id) {
        return Optional.ofNullable(slots.get(id));
    }

    @Override
    public List<TimeSlot> findAll() {
        return new ArrayList<>(slots.values());
    }

    @Override
    public List<TimeSlot> findByTeacherId(int teacherId) {
        return slots.values().stream().filter(s -> s.teacherId() == teacherId).toList();
    }
}
