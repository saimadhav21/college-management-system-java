package Student;
import Database.*;
import Models.Student;
import static Utils.Console.*;

public final class StudentProfile {
    private StudentProfile() {}
    public static void show(DatabaseConnection db,String id) {
        students(java.util.List.of(new StudentRepository(db).student(id)));
    }
    public static void changePassword(DatabaseConnection db,String id) {
        String old=read("Current password"), next=read("New password");
        new StudentRepository(db).changePassword(id,old,next);
        System.out.println("Password changed. Save to keep it.");
    }
}
