package Staff;
import Database.*;
import Models.Staff;
public final class StaffLogin {
    private StaffLogin() {}
    public static Staff authenticate(DatabaseConnection db, String id, String password) {
        try {
            Staff s=new StaffRepository(db).employee(id);
            return s.active() && s.password().equals(password) ? s : null;
        } catch(IllegalArgumentException e) { return null; }
    }
}
