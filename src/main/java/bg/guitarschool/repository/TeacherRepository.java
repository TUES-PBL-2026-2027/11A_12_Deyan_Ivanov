package bg.guitarschool.repository;

import bg.guitarschool.domain.Teacher;

import java.util.List;
import java.util.Optional;

public interface TeacherRepository {
    /** Записва нов преподавател (id = 0) или обновява съществуващ. */
    Teacher save(Teacher teacher);

    Optional<Teacher> findById(int id);

    List<Teacher> findAll();
}
