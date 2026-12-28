import Database.*;
import Models.*;
import java.nio.file.*;
import java.time.*;

public class RepositoryTest {
    private static int checks;
    private static void check(boolean ok) { checks++; if(!ok) throw new AssertionError("Check "+checks); }
    private static void invalid(Runnable r) {
        try { r.run(); throw new AssertionError("Expected validation failure"); }
        catch(IllegalArgumentException e) { checks++; }
    }
    public static void main(String[] args) throws Exception {
        Path path=Files.createTempDirectory("college-repository-");
        DatabaseConnection db=new DatabaseConnection(path);
        StudentRepository students=new StudentRepository(db);
        FeeRepository fees=new FeeRepository(db);
        MarksRepository marks=new MarksRepository(db);
        StaffRepository staff=new StaffRepository(db);
        students.addStudent("S1","Ada","Rao","CSE",2,"9876543210","pass");
        invalid(()->students.addStudent("s1","A","B","CSE",1,"9876543210","pass"));
        invalid(()->students.addStudent("S2","A","B","CSE",1,"123","pass"));
        check(students.searchStudents("cse",2,null).size()==1);
        fees.assessFee("S1",Category.BUS,10000);
        invalid(()->fees.pay("S1",Category.BUS,10001));
        invalid(()->fees.pay("S1",Category.BUS,-1));
        check(fees.pay("S1",Category.BUS,2500).id()==1);
        check(fees.due("S1",Category.BUS)==7500);
        marks.addMarks("S1",1,"Math",39); marks.addMarks("S1",1,"Lab",40);
        check(db.state.marks.get(0).backlog() && !db.state.marks.get(1).backlog());
        invalid(()->marks.addMarks("S1",1,"Math",50));
        staff.addStaff("E1","Pat Sen","CSE","Professor",true,1000000,"staffpass");
        check(staff.paySalary("E1",YearMonth.of(2026,1),3).netCents()==1050000);
        invalid(()->staff.paySalary("E1",YearMonth.of(2026,1),0));
        invalid(()->students.deleteStudent("S1"));
        invalid(()->staff.removeStaff("E1"));
        students.changePassword("S1","pass","newpass");
        db.save();
        DatabaseConnection reopened=new DatabaseConnection(path);
        check(new StudentRepository(reopened).student("S1").password().equals("newpass"));
        check(new FeeRepository(reopened).due("S1",Category.BUS)==7500);
        check(reopened.state.salaries.size()==1 && reopened.state.marks.size()==2);
        System.out.println("Passed "+checks+" repository checks.");
    }
}
