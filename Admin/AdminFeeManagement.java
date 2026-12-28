package Admin;
import Database.*;
import FeeManagement.*;
import Models.Category;
import static Utils.Console.*;
import static Utils.Validation.*;

public final class AdminFeeManagement {
    private final DatabaseConnection db;
    private final FeeRepository repo;
    public AdminFeeManagement(DatabaseConnection db) { this.db=db; repo=new FeeRepository(db); }
    public void run() {
        while(true) try {
            menu("Fee Management","Set assessment","Make payment","Payment history","Search transactions","Individual dues","All dues","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Student ID"); Category c=MakePayment.category();
                    repo.assessFee(id,c,money(read("Total assessment"))); System.out.println("Assessment updated.");
                }
                case 2 -> MakePayment.run(db);
                case 3 -> ViewPaymentHistory.all(db);
                case 4 -> ViewPaymentHistory.search(db);
                case 5 -> DisplayDues.show(db,read("Student ID"));
                case 6 -> DisplayDues.show(db,null);
                case 7 -> { return; }
                default -> invalid();
            }
        } catch(IllegalArgumentException e) { error(e); }
    }
}
