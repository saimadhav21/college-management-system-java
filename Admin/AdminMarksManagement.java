package Admin;
import Database.*;
import Models.*;
import static Utils.Console.*;

public final class AdminMarksManagement {
    private final DatabaseConnection db;
    private final MarksRepository repo;
    public AdminMarksManagement(DatabaseConnection db) { this.db=db; repo=new MarksRepository(db); }
    public void run() {
        while(true) try {
            menu("Marks Management","Add marks","Display by student","Display by semester","Display backlogs","Display all","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Student ID"); int sem=number("Semester");
                    String subject=read("Subject"); int score=number("Marks (0-100)");
                    repo.addMarks(id,sem,subject,score); System.out.println("Marks added.");
                }
                case 2 -> { String id=repo.student(read("Student ID")).id(); marks(db.state.marks.stream().filter(m->m.studentId().equals(id)).toList()); }
                case 3 -> { int sem=number("Semester"); if(sem<1||sem>8) throw new IllegalArgumentException("Semester must be 1-8.");
                    marks(db.state.marks.stream().filter(m->m.semester()==sem).toList()); }
                case 4 -> marks(db.state.marks.stream().filter(Marks::backlog).toList());
                case 5 -> marks(db.state.marks);
                case 6 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
