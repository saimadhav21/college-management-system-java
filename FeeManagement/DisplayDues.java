package FeeManagement;
import Database.*;
import Models.*;
import java.util.*;
import static Utils.Validation.format;

public final class DisplayDues {
    private DisplayDues() {}
    public static void show(DatabaseConnection db,String id) {
        FeeRepository repo=new FeeRepository(db);
        Collection<Student> rows=id==null?db.state.students:List.of(repo.student(id));
        if(rows.isEmpty()) System.out.println("No students found.");
        for(Student s:rows) {
            System.out.print(s.id()+" | "+s.fullName());
            for(Category c:Category.values()) System.out.print(" | "+c+" "+format(repo.due(s.id(),c)));
            System.out.println();
        }
    }
}
