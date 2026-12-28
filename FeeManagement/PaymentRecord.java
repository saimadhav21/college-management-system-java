package FeeManagement;
import Models.Payment;
import static Utils.Validation.format;

public final class PaymentRecord {
    private PaymentRecord() {}
    public static void show(Payment p) {
        System.out.println("Txn "+p.id()+" | "+p.studentId()+" | "+p.category()+" | Paid "+format(p.amountCents())+
            " | Remaining "+format(p.remainingCents())+" | "+p.time());
    }
}
