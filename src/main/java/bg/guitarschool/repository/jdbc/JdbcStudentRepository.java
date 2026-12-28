package bg.guitarschool.repository.jdbc;

import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.repository.StudentRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcStudentRepository implements StudentRepository {
    private static final String SELECT =
            "SELECT id, name, email, level, is_pupil, username, password_hash FROM student";

    private final Database database;

    public JdbcStudentRepository(Database database) {
        this.database = database;
    }

    @Override
    public Student save(Student student) {
        if (student.id() == 0) {
            return student.withId(database.insert(
                    "INSERT INTO student (name, email, level, is_pupil, username, password_hash) "
                            + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id",
                    student.name(), student.email(), student.level().name(), student.isPupil(),
                    student.username(), student.passwordHash()));
        }
        database.update("UPDATE student SET name = ?, email = ?, level = ?, is_pupil = ?, "
                        + "username = ?, password_hash = ? WHERE id = ?",
                student.name(), student.email(), student.level().name(), student.isPupil(),
                student.username(), student.passwordHash(), student.id());
        return student;
    }

    @Override
    public Optional<Student> findById(int id) {
        return database.queryOne(SELECT + " WHERE id = ?", JdbcStudentRepository::map, id);
    }

    @Override
    public Optional<Student> findByUsername(String username) {
        return database.queryOne(SELECT + " WHERE LOWER(username) = LOWER(?)",
                JdbcStudentRepository::map, username);
    }

    @Override
    public List<Student> findAll() {
        return database.query(SELECT + " ORDER BY id", JdbcStudentRepository::map);
    }

    private static Student map(ResultSet row) throws SQLException {
        return new Student(row.getInt("id"), row.getString("name"), row.getString("email"),
                Level.valueOf(row.getString("level")), row.getBoolean("is_pupil"),
                row.getString("username"), row.getString("password_hash"));
    }
}
