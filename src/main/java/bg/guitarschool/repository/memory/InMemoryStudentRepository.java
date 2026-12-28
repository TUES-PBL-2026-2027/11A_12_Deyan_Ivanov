package bg.guitarschool.repository.memory;

import bg.guitarschool.domain.Student;
import bg.guitarschool.repository.StudentRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryStudentRepository implements StudentRepository {
    private final Map<Integer, Student> students = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public Student save(Student student) {
        boolean emailTaken = students.values().stream()
                .anyMatch(s -> s.id() != student.id() && s.email().equalsIgnoreCase(student.email()));
        if (emailTaken) {
            throw new IllegalStateException("email already registered: " + student.email());
        }
        boolean usernameTaken = student.username() != null && students.values().stream()
                .anyMatch(s -> s.id() != student.id() && s.username() != null
                        && s.username().equalsIgnoreCase(student.username()));
        if (usernameTaken) {
            throw new IllegalStateException("username already registered: " + student.username());
        }
        Student saved = student.id() == 0 ? student.withId(nextId++) : student;
        students.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Student> findById(int id) {
        return Optional.ofNullable(students.get(id));
    }

    @Override
    public Optional<Student> findByUsername(String username) {
        return students.values().stream()
                .filter(student -> student.username() != null
                        && student.username().equalsIgnoreCase(username))
                .findFirst();
    }

    @Override
    public List<Student> findAll() {
        return new ArrayList<>(students.values());
    }
}
