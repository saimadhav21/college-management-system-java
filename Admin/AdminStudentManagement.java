package Admin;
import Database.*;
import Models.Student;
import static Utils.Console.*;

public final class AdminStudentManagement {
    private final DatabaseConnection db;
    private final StudentRepository repo;
    public AdminStudentManagement(DatabaseConnection db) { this.db=db; repo=new StudentRepository(db); }
    private void edit(boolean modify) {
        Student old=modify?repo.student(read("Student ID")):null;
        String id=modify?old.id():read("Student ID");
        String first=read("First name"), last=read("Last name"), branch=read("Branch");
        int year=number("Year (1-4)");
        String contact=read("Contact (10 digits)"), password=read("Password");
        if(modify) repo.modifyStudent(id,first,last,branch,year,contact,password);
        else repo.addStudent(id,first,last,branch,year,contact,password);
        System.out.println(modify?"Student updated.":"Student added.");
    }
    private void search() {
        menu("Search students","Branch","Year","Branch and year","Student ID");
        switch(number("Choice")) {
            case 1 -> students(repo.searchStudents(read("Branch"),null,null));
            case 2 -> students(repo.searchStudents(null,number("Year"),null));
            case 3 -> students(repo.searchStudents(read("Branch"),number("Year"),null));
            case 4 -> students(repo.searchStudents(null,null,read("Student ID")));
            default -> invalid();
        }
    }
    public void run() {
        while(true) try {
            menu("Student Management","Add student","Modify student","Delete student","Display all","Search","Back");
            switch(number("Choice")) {
                case 1 -> edit(false);
                case 2 -> edit(true);
                case 3 -> { repo.deleteStudent(read("Student ID")); System.out.println("Student deleted."); }
                case 4 -> students(db.state.students);
                case 5 -> search();
                case 6 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
