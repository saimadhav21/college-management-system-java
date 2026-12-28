import model.*;
import repository.*;
import service.CollegeService;
import java.nio.file.*;
import java.time.*;

public class Seed {
    public static void main(String[] args) throws Exception {
        Path dir=Path.of(args.length==0?"data":args[0]);
        CollegeService s=new CollegeService(new TextRepository(dir));
        if(!s.students().isEmpty() || !s.staff().isEmpty()) throw new IllegalStateException("Use an empty data directory.");
        s.addStudent("S101","Asha","Rao","CSE",2,"9876543210","student123");
        s.addStudent("S102","Rohan","Sen","ECE",1,"9876543211","student123");
        for(Category c:Category.values()) { s.assessFee("S101",c,500000); s.assessFee("S102",c,400000); }
        s.pay("S101",Category.BUS,200000);
        s.addMarks("S101",1,"Mathematics",78); s.addMarks("S101",2,"Programming",35);
        s.addMarks("S102",1,"Physics",65);
        s.addStaff("E101","Meera Kumar","CSE","Professor",true,5000000,"staff123");
        s.addStaff("E102","Arun Das","ECE","Lecturer",true,4000000,"staff123");
        s.paySalary("E101",YearMonth.of(2026,1),1);
        s.save();
    }
}
