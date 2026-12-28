package Database;
import Models.*;
import java.time.*;
import java.util.*;
import java.math.*;
import java.util.function.Predicate;
import static Utils.Validation.*;

public final class MarksRepository extends BaseRepository {
    public MarksRepository(DatabaseConnection db) { super(db); }

    public void addMarks(String sid,int semester,String subject,int score) {
        String key=student(sid).id(); subject=field(subject,"Subject");
        require(semester>=1 && semester<=8,"Semester must be between 1 and 8.");
        require(score>=0 && score<=100,"Marks must be between 0 and 100.");
        String sub=subject;
        require(s.marks.stream().noneMatch(m->m.studentId().equals(key) && m.semester()==semester && m.subject().equalsIgnoreCase(sub)),
            "Marks already exist for this student, semester and subject.");
        s.marks.add(new Marks(key,semester,subject,score)); s.dirty=true;
    }
}
