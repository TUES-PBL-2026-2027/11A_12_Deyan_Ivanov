package bg.guitarschool.service;

import bg.guitarschool.domain.Level;
import bg.guitarschool.domain.Student;
import bg.guitarschool.repository.memory.InMemoryStudentRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {
    private final InMemoryStudentRepository students = new InMemoryStudentRepository();
    private final AuthService auth = new AuthService(students);

    @Test
    void registersAndLogsInStudent() {
        auth.register("Нов ученик", "new@example.com", Level.BEGINNER, true,
                "new_user", "secret");

        Student loggedIn = auth.login("new_user", "secret");

        assertEquals("Нов ученик", loggedIn.name());
    }

    @Test
    void rejectsWrongPassword() {
        auth.register("Нов ученик", "new@example.com", Level.BEGINNER, false,
                "new_user", "secret");

        assertThrows(BusinessRuleException.class, () -> auth.login("new_user", "wrong"));
    }
}
