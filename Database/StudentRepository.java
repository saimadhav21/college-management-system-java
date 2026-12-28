package Database;
import Models.*;
import java.time.*;
import java.util.*;
import java.math.*;
import java.util.function.Predicate;
import static Utils.Validation.*;

public final class StudentRepository extends BaseRepository {
    public StudentRepository(DatabaseConnection db) { super(db); }

    private Student validatedStudent(String sid,String first,String last,String branch,int year,String contact,String password) {
        sid=id(sid); first=field(first,"First name"); last=field(last,"Last name"); branch=field(branch,"Branch");
        require(year>=1 && year<=4,"Year must be between 1 and 4.");
        require(contact!=null && contact.matches("[0-9]{10}"),"Contact must contain exactly 10 digits.");
        password=field(password,"Password");
        return new Student(sid,first,last,branch,year,contact,password);
    }

    public void addStudent(String sid,String first,String last,String branch,int year,String contact,String password) {
        Student x=validatedStudent(sid,first,last,branch,year,contact,password);
        require(s.students.stream().noneMatch(y->y.id().equalsIgnoreCase(x.id())),"Duplicate student ID.");
        s.students.addFirst(x); s.dirty=true;
    }

    public void modifyStudent(String sid,String first,String last,String branch,int year,String contact,String password) {
        Student old=student(sid), x=validatedStudent(old.id(),first,last,branch,year,contact,password);
        s.students.set(s.students.indexOf(old),x); s.dirty=true;
    }

    public void changePassword(String sid,String old,String next) {
        Student x=student(sid); require(x.password().equals(old),"Current password is incorrect.");
        next=field(next,"New password"); require(!next.equals(old),"Choose a different password.");
        modifyStudent(x.id(),x.firstName(),x.lastName(),x.branch(),x.year(),x.contact(),next);
    }

    public void deleteStudent(String sid) {
        Student x=student(sid);
        require(s.fees.stream().noneMatch(f->f.studentId().equals(x.id())) &&
            s.payments.stream().noneMatch(f->f.studentId().equals(x.id())) &&
            s.marks.stream().noneMatch(f->f.studentId().equals(x.id())),
            "Student has fee or marks records. Keep the record to preserve history.");
        s.students.remove(x); s.dirty=true;
    }

    public List<Student> searchStudents(String branch,Integer year,String sid) {
        Predicate<Student> p=x->(branch==null || x.branch().equalsIgnoreCase(branch))
            && (year==null || x.year()==year) && (sid==null || x.id().equalsIgnoreCase(sid));
        return s.students.stream().filter(p).toList();
    }
}
