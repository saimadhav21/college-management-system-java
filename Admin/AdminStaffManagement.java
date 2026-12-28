package Admin;
import Database.DatabaseConnection;
import Staff.*;
import static Utils.Console.*;

public final class AdminStaffManagement {
    private final DatabaseConnection db;
    public AdminStaffManagement(DatabaseConnection db) { this.db=db; }
    public void run() {
        while(true) try {
            menu("Staff Administration","Staff records","Salary management","Back");
            switch(number("Choice")) {
                case 1 -> new StaffManagement(db).run();
                case 2 -> new SalaryManagement(db).run();
                case 3 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
