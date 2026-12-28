package service;

import model.*;
import repository.*;
import java.io.IOException;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.function.Predicate;

/** In-memory linked lists are edited first; save commits the complete snapshot. */
public final class CollegeService {
    private final TextRepository repo;
    private final Snapshot s;
    private boolean dirty;
    public CollegeService(TextRepository repo) throws IOException { this.repo=repo; s=repo.load(); }
    public boolean dirty() { return dirty; }
    public void save() throws IOException { repo.save(s); dirty=false; }
    public List<Student> students() { return List.copyOf(s.students); }
    public List<Staff> staff() { return List.copyOf(s.staff); }
    public List<Marks> marks() { return List.copyOf(s.marks); }
    public List<Payment> payments() { return List.copyOf(s.payments); }
    public List<Salary> salaries() { return List.copyOf(s.salaries); }
    private static void require(boolean ok,String msg) { if(!ok) throw new IllegalArgumentException(msg); }
    private static String field(String v,String label) {
        require(v!=null && !v.isBlank() && v.length()<=100 && v.chars().noneMatch(Character::isISOControl),
            label+" must contain 1-100 non-control characters.");
        return v.trim();
    }
    private static String id(String v) {
        v=field(v,"ID"); require(v.matches("[A-Za-z0-9_-]{1,30}"),"ID must use 1-30 letters, digits, _ or -.");
        return v;
    }
    public Student student(String id) {
        return s.students.stream().filter(x->x.id().equalsIgnoreCase(id)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Student ID not found."));
    }
    public Staff employee(String id) {
        return s.staff.stream().filter(x->x.id().equalsIgnoreCase(id)).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Staff ID not found."));
    }
    public boolean login(String role,String id,String password) {
        if(id==null || password==null) return false;
        return switch(role) {
            case "Admin" -> s.adminId.equalsIgnoreCase(id.trim()) && s.adminPassword.equals(password);
            case "Student" -> s.students.stream().anyMatch(x->x.id().equalsIgnoreCase(id.trim()) && x.password().equals(password));
            case "Staff" -> s.staff.stream().anyMatch(x->x.active() && x.id().equalsIgnoreCase(id.trim()) && x.password().equals(password));
            default -> false;
        };
    }
    private Student validatedStudent(String sid,String first,String last,String branch,int year,String contact,String password) {
        sid=id(sid); first=field(first,"First name"); last=field(last,"Last name"); branch=field(branch,"Branch");
        require(year>=1 && year<=4,"Year must be between 1 and 4.");
        require(contact!=null && contact.matches("[0-9]{10}"),"Contact must contain exactly 10 digits.");
        password=field(password,"Password");
        return new Student(sid,first,last,branch,year,contact,password);
    }
    public void addStudent(String sid,String first,String last,String branch,int year,String contact,String password) {
        Student x=validatedStudent(sid,first,last,branch,year,contact,password);
        require(s.students.stream().noneMatch(y->y.id().equalsIgnoreCase(x.id())),"Duplicate student ID.");
        s.students.addFirst(x); dirty=true;
    }
    public void modifyStudent(String sid,String first,String last,String branch,int year,String contact,String password) {
        Student old=student(sid), x=validatedStudent(old.id(),first,last,branch,year,contact,password);
        s.students.set(s.students.indexOf(old),x); dirty=true;
    }
    public void changePassword(String sid,String old,String next) {
        Student x=student(sid); require(x.password().equals(old),"Current password is incorrect.");
        next=field(next,"New password"); require(!next.equals(old),"Choose a different password.");
        modifyStudent(x.id(),x.firstName(),x.lastName(),x.branch(),x.year(),x.contact(),next);
    }
    public void deleteStudent(String sid) {
        Student x=student(sid);
        require(s.fees.stream().noneMatch(f->f.studentId().equals(x.id())) &&
            s.payments.stream().noneMatch(f->f.studentId().equals(x.id())) &&
            s.marks.stream().noneMatch(f->f.studentId().equals(x.id())),
            "Student has fee or marks records. Keep the record to preserve history.");
        s.students.remove(x); dirty=true;
    }
    public List<Student> searchStudents(String branch,Integer year,String sid) {
        Predicate<Student> p=x->(branch==null || x.branch().equalsIgnoreCase(branch))
            && (year==null || x.year()==year) && (sid==null || x.id().equalsIgnoreCase(sid));
        return s.students.stream().filter(p).toList();
    }
    public static long money(String text) {
        try {
            long cents=new BigDecimal(text.trim()).setScale(2,RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
            require(cents>=0 && cents<=1_000_000_000_000L,"Amount must be between 0 and 10 billion.");
            return cents;
        } catch(ArithmeticException|NumberFormatException e) { throw new IllegalArgumentException("Enter a valid amount with at most two decimal places."); }
    }
    public static String format(long cents) { return BigDecimal.valueOf(cents,2).toPlainString(); }
    public void assessFee(String sid,Category category,long assessed) {
        Student x=student(sid); require(category!=null && assessed>=0 && assessed<=1_000_000_000_000L,"Invalid fee amount.");
        long paid=s.payments.stream().filter(p->p.studentId().equals(x.id()) && p.category()==category)
            .mapToLong(Payment::amountCents).sum();
        require(assessed>=paid,"Assessment cannot be below the amount already paid.");
        s.fees.removeIf(f->f.studentId().equals(x.id()) && f.category()==category);
        s.fees.add(new FeeAccount(x.id(),category,assessed)); dirty=true;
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
        s.payments.add(p); dirty=true; return p;
    }
    public void addMarks(String sid,int semester,String subject,int score) {
        String key=student(sid).id(); subject=field(subject,"Subject");
        require(semester>=1 && semester<=8,"Semester must be between 1 and 8.");
        require(score>=0 && score<=100,"Marks must be between 0 and 100.");
        String sub=subject;
        require(s.marks.stream().noneMatch(m->m.studentId().equals(key) && m.semester()==semester && m.subject().equalsIgnoreCase(sub)),
            "Marks already exist for this student, semester and subject.");
        s.marks.add(new Marks(key,semester,subject,score)); dirty=true;
    }
    public void addStaff(String sid,String name,String branch,String designation,boolean active,long basic,String password) {
        sid=id(sid); name=field(name,"Name"); branch=field(branch,"Branch"); designation=field(designation,"Designation");
        password=field(password,"Password"); require(basic>0 && basic<=1_000_000_000_000L,"Basic salary must be positive.");
        String key=sid; require(s.staff.stream().noneMatch(x->x.id().equalsIgnoreCase(key)),"Duplicate staff ID.");
        s.staff.addFirst(new Staff(sid,name,branch,designation,active,basic,password)); dirty=true;
    }
    public void removeStaff(String sid) {
        Staff x=employee(sid);
        require(s.salaries.stream().noneMatch(p->p.staffId().equals(x.id())),
            "Staff has salary receipts. Retain the record to preserve history.");
        s.staff.remove(x); dirty=true;
    }
    private static long percent(long cents,int rate) {
        return BigDecimal.valueOf(cents).multiply(BigDecimal.valueOf(rate))
            .divide(BigDecimal.valueOf(100),0,RoundingMode.HALF_UP).longValueExact();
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
        s.salaries.add(p); dirty=true; return p;
    }
    public static String receipt(Salary p) {
        return "SALARY RECEIPT\nReceipt: "+p.receiptId()+"\nStaff ID: "+p.staffId()+"\nMonth: "+p.month()
            +"\nBasic: "+format(p.basicCents())+"\nHRA: "+format(p.hraCents())+"\nTA: "+format(p.taCents())
            +"\nTDS: "+format(p.tdsCents())+"\nLoss of pay ("+p.lossDays()+" days): "+format(p.lossCents())
            +"\nNet salary: "+format(p.netCents())+"\n";
    }
}
