package Staff;
import Database.DatabaseConnection;
import static Utils.Console.*;

public final class StaffHomeScreen {
    private final DatabaseConnection db;
    private final String id;
    public StaffHomeScreen(DatabaseConnection db,String id) { this.db=db; this.id=id; }
    public void run() {
        while(true) try {
            menu("Staff Dashboard","Personal details","Salary history","View receipt","Log out");
            switch(number("Choice")) {
                case 1 -> StaffDetails.show(db,id);
                case 2 -> SalaryManagement.history(db,id);
                case 3 -> SalaryManagement.receipt(db,id);
                case 4 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
