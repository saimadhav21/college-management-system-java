package Student;
import Database.DatabaseConnection;
import static Utils.Console.*;

public final class StudentHomeScreen {
    private final DatabaseConnection db;
    private final String id;
    public StudentHomeScreen(DatabaseConnection db,String id) { this.db=db; this.id=id; }
    public void run() {
        while(true) try {
            menu("Student Dashboard","Personal details","Marks","Payment history","Remaining dues","Change password","Save changes","Log out");
            switch(number("Choice")) {
                case 1 -> StudentProfile.show(db,id);
                case 2 -> StudentMarksDetails.show(db,id);
                case 3 -> StudentFeeDetails.payments(db,id);
                case 4 -> StudentFeeDetails.dues(db,id);
                case 5 -> StudentProfile.changePassword(db,id);
                case 6 -> save(db);
                case 7 -> { if(finish(db)) return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
