package Database;
import java.util.LinkedList;
import Models.*;
public final class Snapshot {
    public boolean dirty;
    public final LinkedList<Student> students = new LinkedList<>();
    public final LinkedList<Staff> staff = new LinkedList<>();
    public final LinkedList<FeeAccount> fees = new LinkedList<>();
    public final LinkedList<Payment> payments = new LinkedList<>();
    public final LinkedList<Marks> marks = new LinkedList<>();
    public final LinkedList<Salary> salaries = new LinkedList<>();
    public String adminId = "admin", adminPassword = "admin123";
}
