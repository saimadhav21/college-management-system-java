package Database;
import Models.*;
import java.time.*;
import java.util.*;
import java.math.*;
import java.util.function.Predicate;
import static Utils.Validation.*;

public final class StaffRepository extends BaseRepository {
    public StaffRepository(DatabaseConnection db) { super(db); }

    public void addStaff(String sid,String name,String branch,String designation,boolean active,long basic,String password) {
        sid=id(sid); name=field(name,"Name"); branch=field(branch,"Branch"); designation=field(designation,"Designation");
        password=field(password,"Password"); require(basic>0 && basic<=1_000_000_000_000L,"Basic salary must be positive.");
        String key=sid; require(s.staff.stream().noneMatch(x->x.id().equalsIgnoreCase(key)),"Duplicate staff ID.");
        s.staff.addFirst(new Staff(sid,name,branch,designation,active,basic,password)); s.dirty=true;
    }

    public void removeStaff(String sid) {
        Staff x=employee(sid);
        require(s.salaries.stream().noneMatch(p->p.staffId().equals(x.id())),
            "Staff has salary receipts. Retain the record to preserve history.");
        s.staff.remove(x); s.dirty=true;
    }

    public Salary paySalary(String sid,YearMonth month,int lossDays) {
        Staff x=employee(sid); require(x.active(),"Staff member is inactive.");
        require(month!=null && lossDays>=0 && lossDays<=30,"Loss days must be between 0 and 30.");
        require(s.salaries.stream().noneMatch(p->p.staffId().equals(x.id()) && p.month().equals(month)),
            "Salary already paid for this staff member and month.");
        long basic=x.basicCents(), hra=percent(basic,20), ta=percent(basic,5), tds=percent(basic,10);
        long loss=BigDecimal.valueOf(basic).multiply(BigDecimal.valueOf(lossDays))
            .divide(BigDecimal.valueOf(30),0,RoundingMode.HALF_UP).longValueExact();
        long net=basic+hra+ta-tds-loss;
        long id=Math.addExact(s.salaries.stream().mapToLong(Salary::receiptId).max().orElse(0),1);
        Salary p=new Salary(id,x.id(),month,basic,hra,ta,tds,loss,net,lossDays);
        s.salaries.add(p); s.dirty=true; return p;
    }

    public static String receipt(Salary p) {
        return "SALARY RECEIPT\nReceipt: "+p.receiptId()+"\nStaff ID: "+p.staffId()+"\nMonth: "+p.month()
            +"\nBasic: "+format(p.basicCents())+"\nHRA: "+format(p.hraCents())+"\nTA: "+format(p.taCents())
            +"\nTDS: "+format(p.tdsCents())+"\nLoss of pay ("+p.lossDays()+" days): "+format(p.lossCents())
            +"\nNet salary: "+format(p.netCents())+"\n";
    }
}
