package Staff;
import Database.*;
import Models.Salary;
import java.time.*;
import java.util.*;
import static Utils.Console.*;
import static Utils.Validation.format;

public final class SalaryManagement {
    private final DatabaseConnection db;
    private final StaffRepository repo;
    public SalaryManagement(DatabaseConnection db) { this.db=db; repo=new StaffRepository(db); }
    public static void history(DatabaseConnection db,String id) {
        String key=new StaffRepository(db).employee(id).id();
        salaries(db.state.salaries.stream().filter(s->s.staffId().equals(key)).toList());
    }
    public static void receipt(DatabaseConnection db,String owner) {
        String id=read("Receipt ID");
        Salary s=db.state.salaries.stream().filter(p->Long.toString(p.receiptId()).equals(id) &&
            (owner==null||p.staffId().equals(owner))).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Receipt not found."));
        salaries(List.of(s));
    }
    public void run() {
        while(true) try {
            menu("Salary Management","Process salary","History by staff ID","Monthly expenditure","View receipt","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Staff ID"); YearMonth month=YearMonth.parse(read("Month (YYYY-MM)"));
                    Salary p=repo.paySalary(id,month,number("Loss days (0-30)"));
                    System.out.println("Salary processed."); salaries(List.of(p));
                }
                case 2 -> history(db,read("Staff ID"));
                case 3 -> {
                    YearMonth month=YearMonth.parse(read("Month (YYYY-MM)"));
                    List<Salary> list=db.state.salaries.stream().filter(s->s.month().equals(month)).toList();
                    salaries(list);
                    System.out.println("Total net expenditure: "+format(list.stream().mapToLong(Salary::netCents).sum()));
                }
                case 4 -> receipt(db,null);
                case 5 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException | DateTimeException e) { error(e); }
    }
}
