package bg.guitarschool.repository.jdbc;

import bg.guitarschool.domain.WaitingListEntry;
import bg.guitarschool.repository.WaitingListRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class JdbcWaitingListRepository implements WaitingListRepository {
    private final Database database;

    public JdbcWaitingListRepository(Database database) {
        this.database = database;
    }

    @Override
    public WaitingListEntry save(WaitingListEntry entry) {
        return entry.withId(database.insert(
                "INSERT INTO waiting_list (slot_id, student_id, created_at) VALUES (?, ?, ?) RETURNING id",
                entry.slotId(), entry.studentId(), entry.createdAt()));
    }

    @Override
    public List<WaitingListEntry> findBySlotId(int slotId) {
        return database.query("SELECT id, slot_id, student_id, created_at FROM waiting_list "
                + "WHERE slot_id = ? ORDER BY created_at, id", JdbcWaitingListRepository::map, slotId);
    }

    @Override
    public void delete(int slotId, int studentId) {
        database.update("DELETE FROM waiting_list WHERE slot_id = ? AND student_id = ?",
                slotId, studentId);
    }

    private static WaitingListEntry map(ResultSet row) throws SQLException {
        return new WaitingListEntry(row.getInt("id"), row.getInt("slot_id"), row.getInt("student_id"),
                row.getObject("created_at", LocalDateTime.class));
    }
}
