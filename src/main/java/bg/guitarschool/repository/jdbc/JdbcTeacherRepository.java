package bg.guitarschool.repository.jdbc;

import bg.guitarschool.domain.LessonType;
import bg.guitarschool.domain.Teacher;
import bg.guitarschool.repository.TeacherRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcTeacherRepository implements TeacherRepository {
    private static final String SELECT = "SELECT id, name, specialty FROM teacher";

    private final Database database;

    public JdbcTeacherRepository(Database database) {
        this.database = database;
    }

    @Override
    public Teacher save(Teacher teacher) {
        if (teacher.id() == 0) {
            return teacher.withId(database.insert(
                    "INSERT INTO teacher (name, specialty) VALUES (?, ?) RETURNING id",
                    teacher.name(), teacher.specialty().name()));
        }
        database.update("UPDATE teacher SET name = ?, specialty = ? WHERE id = ?",
                teacher.name(), teacher.specialty().name(), teacher.id());
        return teacher;
    }

    @Override
    public Optional<Teacher> findById(int id) {
        return database.queryOne(SELECT + " WHERE id = ?", JdbcTeacherRepository::map, id);
    }

    @Override
    public List<Teacher> findAll() {
        return database.query(SELECT + " ORDER BY id", JdbcTeacherRepository::map);
    }

    private static Teacher map(ResultSet row) throws SQLException {
        return new Teacher(row.getInt("id"), row.getString("name"),
                LessonType.valueOf(row.getString("specialty")));
    }
}
