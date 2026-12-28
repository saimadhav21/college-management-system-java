package Student;
import Database.*;
import Models.Student;
public final class StudentLogin {
    private StudentLogin() {}
    public static Student authenticate(DatabaseConnection db, String id, String password) {
        try {
            Student s=new StudentRepository(db).student(id);
            return s.password().equals(password) ? s : null;
        } catch(IllegalArgumentException e) { return null; }
    }
}
