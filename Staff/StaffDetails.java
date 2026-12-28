package Staff;
import Database.*;
import java.util.List;
import static Utils.Console.*;

public final class StaffDetails {
    private StaffDetails() {}
    public static void show(DatabaseConnection db,String id) {
        staff(List.of(new StaffRepository(db).employee(id)));
    }
}
