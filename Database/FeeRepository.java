package Database;
import Models.*;
import java.time.*;
import java.util.*;
import java.math.*;
import java.util.function.Predicate;
import static Utils.Validation.*;

public final class FeeRepository extends BaseRepository {
    public FeeRepository(DatabaseConnection db) { super(db); }

    public void assessFee(String sid,Category category,long assessed) {
        Student x=student(sid); require(category!=null && assessed>=0 && assessed<=1_000_000_000_000L,"Invalid fee amount.");
        long paid=s.payments.stream().filter(p->p.studentId().equals(x.id()) && p.category()==category)
            .mapToLong(Payment::amountCents).sum();
        require(assessed>=paid,"Assessment cannot be below the amount already paid.");
        s.fees.removeIf(f->f.studentId().equals(x.id()) && f.category()==category);
        s.fees.add(new FeeAccount(x.id(),category,assessed)); s.dirty=true;
    }

    public long due(String sid,Category category) {
        String key=student(sid).id();
        long assessed=s.fees.stream().filter(f->f.studentId().equals(key) && f.category()==category)
            .mapToLong(FeeAccount::assessedCents).sum();
        long paid=s.payments.stream().filter(p->p.studentId().equals(key) && p.category()==category)
            .mapToLong(Payment::amountCents).sum();
        return assessed-paid;
    }

    public Payment pay(String sid,Category category,long amount) {
        String key=student(sid).id(); require(category!=null,"Choose a category.");
        long due=due(key,category); require(amount>0 && amount<=due,"Payment must be positive and cannot exceed the outstanding due.");
        long id=Math.addExact(s.payments.stream().mapToLong(Payment::id).max().orElse(0),1);
        Payment p=new Payment(id,key,category,amount,due-amount,LocalDateTime.now().withNano(0));
        s.payments.add(p); s.dirty=true; return p;
    }
}
