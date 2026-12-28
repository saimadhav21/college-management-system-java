package Admin;
import Database.DatabaseConnection;
import java.time.DateTimeException;
import static Utils.Console.*;

public final class AdminHomeScreen {
    private final DatabaseConnection db;
    public AdminHomeScreen(DatabaseConnection db) { this.db=db; }
    public void run() {
        while(true) try {
            menu("Admin Dashboard","Student management","Fee management","Marks management","Staff management","Save changes","Log out");
            switch(number("Choice")) {
                case 1 -> new AdminStudentManagement(db).run();
                case 2 -> new AdminFeeManagement(db).run();
                case 3 -> new AdminMarksManagement(db).run();
                case 4 -> new AdminStaffManagement(db).run();
                case 5 -> save(db);
                case 6 -> { if(finish(db)) return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException | DateTimeException e) { error(e); }
    }
}
