package Student;
import Database.DatabaseConnection;
import FeeManagement.*;

public final class StudentFeeDetails {
    private StudentFeeDetails() {}
    public static void payments(DatabaseConnection db,String id) {
        ViewPaymentHistory.show(db.state.payments.stream().filter(p->p.studentId().equals(id)).toList());
    }
    public static void dues(DatabaseConnection db,String id) { DisplayDues.show(db,id); }
}
