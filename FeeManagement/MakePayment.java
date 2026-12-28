package FeeManagement;
import Database.*;
import Models.*;
import static Utils.Console.*;
import static Utils.Validation.money;

public final class MakePayment {
    private MakePayment() {}
    public static Category category() {
        menu("Fee category","Bus","Library","Laboratory","Exam");
        int n=number("Choice");
        if(n<1||n>4) throw new IllegalArgumentException("Choose a category from 1 to 4.");
        return Category.values()[n-1];
    }
    public static void run(DatabaseConnection db) {
        String id=read("Student ID"); DisplayDues.show(db,id);
        Category c=category();
        Payment p=new FeeRepository(db).pay(id,c,money(read("Amount")));
        System.out.println("Payment recorded. Transaction ID: "+p.id()); PaymentRecord.show(p);
    }
}
