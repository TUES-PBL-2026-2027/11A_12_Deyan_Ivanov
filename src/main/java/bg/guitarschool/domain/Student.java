package bg.guitarschool.domain;

/** Ученик в школата. isPupil дава право на ученическа отстъпка. */
public record Student(int id, String name, String email, Level level, boolean isPupil) {

    public Student {
        name = Validate.notBlank(name, "name");
        email = Validate.notBlank(email, "email");
        Validate.notNull(level, "level");
    }

    public Student withId(int newId) {
        return new Student(newId, name, email, level, isPupil);
    }
}
