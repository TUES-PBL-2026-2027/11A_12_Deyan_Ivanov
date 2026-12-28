package bg.guitarschool.repository.jdbc;

import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.TimeSlot;
import bg.guitarschool.repository.SlotRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class JdbcSlotRepository implements SlotRepository {
    private static final String SELECT =
            "SELECT id, teacher_id, lesson_type, start_time, duration_minutes FROM time_slot";

    private final Database database;

    public JdbcSlotRepository(Database database) {
        this.database = database;
    }

    @Override
    public TimeSlot save(TimeSlot slot) {
        if (slot.id() == 0) {
            return slot.withId(database.insert(
                    "INSERT INTO time_slot (teacher_id, lesson_type, start_time, duration_minutes) "
                            + "VALUES (?, ?, ?, ?) RETURNING id",
                    slot.teacherId(), slot.lessonType().name(), slot.startTime(), slot.durationMinutes()));
        }
        database.update("UPDATE time_slot SET teacher_id = ?, lesson_type = ?, start_time = ?, "
                        + "duration_minutes = ? WHERE id = ?",
                slot.teacherId(), slot.lessonType().name(), slot.startTime(), slot.durationMinutes(),
                slot.id());
        return slot;
    }

    @Override
    public Optional<TimeSlot> findById(int id) {
        return database.queryOne(SELECT + " WHERE id = ?", JdbcSlotRepository::map, id);
    }

    @Override
    public List<TimeSlot> findAll() {
        return database.query(SELECT + " ORDER BY id", JdbcSlotRepository::map);
    }

    @Override
    public List<TimeSlot> findByTeacherId(int teacherId) {
        return database.query(SELECT + " WHERE teacher_id = ? ORDER BY id",
                JdbcSlotRepository::map, teacherId);
    }

    private static TimeSlot map(ResultSet row) throws SQLException {
        return new TimeSlot(row.getInt("id"), row.getInt("teacher_id"),
                LessonType.valueOf(row.getString("lesson_type")),
                row.getObject("start_time", LocalDateTime.class), row.getInt("duration_minutes"));
    }
}
