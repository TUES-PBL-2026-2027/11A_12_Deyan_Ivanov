package bg.guitarschool.repository.memory;

import bg.guitarschool.domain.Teacher;
import bg.guitarschool.repository.TeacherRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryTeacherRepository implements TeacherRepository {
    private final Map<Integer, Teacher> teachers = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public Teacher save(Teacher teacher) {
        Teacher saved = teacher.id() == 0 ? teacher.withId(nextId++) : teacher;
        teachers.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Teacher> findById(int id) {
        return Optional.ofNullable(teachers.get(id));
    }

    @Override
    public List<Teacher> findAll() {
        return new ArrayList<>(teachers.values());
    }
}
