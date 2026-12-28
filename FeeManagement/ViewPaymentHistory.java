package FeeManagement;
import Database.DatabaseConnection;
import Models.*;
import java.time.*;
import java.util.*;
import static Utils.Console.*;

public final class ViewPaymentHistory {
    private ViewPaymentHistory() {}
    public static void show(Collection<Payment> rows) {
        if(rows.isEmpty()) System.out.println("No payments found.");
        for(Payment p:rows) PaymentRecord.show(p);
    }
    public static void all(DatabaseConnection db) { show(db.state.payments); }
    public static void search(DatabaseConnection db) {
        menu("Search transactions","Student ID","Transaction ID","Category","Date");
        int choice=number("Choice"); String key=read("Search value");
        List<Payment> found=switch(choice) {
            case 1 -> db.state.payments.stream().filter(p->p.studentId().equalsIgnoreCase(key)).toList();
            case 2 -> db.state.payments.stream().filter(p->Long.toString(p.id()).equals(key)).toList();
            case 3 -> { Category c=Category.valueOf(key.toUpperCase(Locale.ROOT)); yield db.state.payments.stream().filter(p->p.category()==c).toList(); }
            case 4 -> { LocalDate d=LocalDate.parse(key); yield db.state.payments.stream().filter(p->p.time().toLocalDate().equals(d)).toList(); }
            default -> { invalid(); yield List.of(); }
        };
        show(found);
    }
}
