import model.*;
import repository.*;
import service.CollegeService;
import java.nio.file.*;
import java.time.*;

public class OperationsTest {
    static int checks;
    static void check(boolean b) { checks++; if(!b) throw new AssertionError("Check "+checks); }
    static void invalid(Runnable r) {
        try { r.run(); throw new AssertionError("Expected validation failure"); }
        catch(IllegalArgumentException expected) { checks++; }
    }
    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("college-test-");
        CollegeService s=new CollegeService(new TextRepository(dir));
        check(s.login("Admin","admin","admin123"));
        s.addStudent("S1","Ada","Rao","CSE",2,"9876543210","pass");
        s.addStudent("S2","Sam","Lee","ECE",1,"9876543211","pass");
        invalid(()->s.addStudent("s1","A","B","CSE",1,"9876543210","pass"));
        invalid(()->s.addStudent("S3","A","B","CSE",1,"123","pass"));
        check(s.searchStudents("cse",2,null).size()==1);
        s.modifyStudent("S2","Sam","Li","ECE",2,"9876543211","pass");
        s.deleteStudent("S2");
        s.assessFee("S1",Category.BUS,10000);
        invalid(()->s.pay("S1",Category.BUS,-1));
        invalid(()->s.pay("S1",Category.BUS,10001));
        check(s.pay("S1",Category.BUS,2500).id()==1);
        check(s.due("S1",Category.BUS)==7500);
        invalid(()->s.addMarks("missing",1,"Math",50));
        invalid(()->s.addMarks("S1",1,"Math",101));
        s.addMarks("S1",1,"Math",39);
        s.addMarks("S1",1,"Lab",40);
        check(s.marks().get(0).backlog() && !s.marks().get(1).backlog());
        invalid(()->s.addMarks("S1",1,"math",50));
        s.addStaff("E1","Pat Sen","CSE","Professor",true,1000000,"staffpass");
        invalid(()->s.addStaff("e1","A","B","C",true,100,"p"));
        Salary sal=s.paySalary("E1",YearMonth.of(2026,1),3);
        check(sal.netCents()==1050000);
        invalid(()->s.paySalary("E1",YearMonth.of(2026,1),0));
        invalid(()->s.deleteStudent("S1"));
        invalid(()->s.removeStaff("E1"));
        s.changePassword("S1","pass","newpass");
        s.save();
        CollegeService t=new CollegeService(new TextRepository(dir));
        check(t.login("Student","S1","newpass"));
        check(t.login("Staff","E1","staffpass"));
        check(t.due("S1",Category.BUS)==7500 && t.salaries().size()==1 && t.marks().size()==2);
        check(!t.dirty());
        System.out.println("Passed "+checks+" checks. Test data: "+dir);
    }
}
