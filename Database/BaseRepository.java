package Database;
import Models.*;

public abstract class BaseRepository {
    protected final DatabaseConnection db;
    protected final Snapshot s;
    protected BaseRepository(DatabaseConnection db) { this.db=db; this.s=db.state; }
    public Student student(String id) {
        return s.students.stream().filter(x->x.id().equalsIgnoreCase(id)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Student ID not found."));
    }

    public Staff employee(String id) {
        return s.staff.stream().filter(x->x.id().equalsIgnoreCase(id)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Staff ID not found."));
    }
}
