package Student;
import Database.DatabaseConnection;
import static Utils.Console.*;

public final class StudentMarksDetails {
    private StudentMarksDetails() {}
    public static void show(DatabaseConnection db,String id) {
        marks(db.state.marks.stream().filter(m->m.studentId().equals(id)).toList());
    }
}
