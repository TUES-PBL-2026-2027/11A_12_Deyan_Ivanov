package bg.guitarschool.repository;

import bg.guitarschool.domain.TimeSlot;

import java.util.List;
import java.util.Optional;

public interface SlotRepository {
    TimeSlot save(TimeSlot slot);

    Optional<TimeSlot> findById(int id);

    List<TimeSlot> findAll();

    List<TimeSlot> findByTeacherId(int teacherId);
}
