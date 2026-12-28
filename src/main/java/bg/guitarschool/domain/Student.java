package bg.guitarschool.domain;

/** Ученик в школата. isPupil дава право на ученическа отстъпка. */
public record Student(int id, String name, String email, Level level, boolean isPupil,
                      String username, String passwordHash) {

    public Student {
        name = Validate.notBlank(name, "name");
        email = Validate.notBlank(email, "email");
        Validate.notNull(level, "level");
    }

    public Student(int id, String name, String email, Level level, boolean isPupil) {
        this(id, name, email, level, isPupil, null, null);
    }

    public Student withId(int newId) {
        return new Student(newId, name, email, level, isPupil, username, passwordHash);
    }

    public boolean hasCredentials() {
        return username != null && !username.isBlank() && passwordHash != null && !passwordHash.isBlank();
    }

    public Student withCredentials(String newUsername, String newPasswordHash) {
        return new Student(id, name, email, level, isPupil, newUsername, newPasswordHash);
    }
}
