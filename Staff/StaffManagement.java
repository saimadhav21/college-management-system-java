package Staff;
import Database.*;
import java.util.Locale;
import static Utils.Console.*;
import static Utils.Validation.money;

public final class StaffManagement {
    private final DatabaseConnection db;
    private final StaffRepository repo;
    public StaffManagement(DatabaseConnection db) { this.db=db; repo=new StaffRepository(db); }
    public void run() {
        while(true) try {
            menu("Staff Management","Add staff","Remove staff","Display all","Search staff","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Staff ID"), name=read("Name"), branch=read("Branch"), designation=read("Designation");
                    long basic=money(read("Monthly basic salary")); String password=read("Password");
                    repo.addStaff(id,name,branch,designation,true,basic,password); System.out.println("Staff added.");
                }
                case 2 -> { repo.removeStaff(read("Staff ID")); System.out.println("Staff removed."); }
                case 3 -> staff(db.state.staff);
                case 4 -> {
                    String id=read("Staff ID (blank for all)"), designation=read("Designation (blank for all)");
                    staff(db.state.staff.stream().filter(s->(id.isEmpty()||s.id().equalsIgnoreCase(id)) &&
                        (designation.isEmpty()||s.designation().equalsIgnoreCase(designation))).toList());
                }
                case 5 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
