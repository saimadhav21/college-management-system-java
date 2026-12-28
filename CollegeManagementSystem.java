import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.math.*;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

/** Standalone console application. Compile with javac CollegeManagementSystem.java. */
public class CollegeManagementSystem {
    public enum Category { BUS, LIBRARY, LABORATORY, EXAM }

public record FeeAccount(String studentId, Category category, long assessedCents) {}

public record Marks(String studentId, int semester, String subject, int score) {
    public boolean backlog() { return score < 40; }
}

public record Payment(long id, String studentId, Category category, long amountCents,
                      long remainingCents, LocalDateTime time) {}

public record Salary(long receiptId, String staffId, YearMonth month, long basicCents,
                     long hraCents, long taCents, long tdsCents, long lossCents,
                     long netCents, int lossDays) {}

public record Staff(String id, String name, String branch, String designation, boolean active,
                    long basicCents, String password) {
    @Override public String toString() { return id + " - " + name; }
}

public record Student(String id, String firstName, String lastName, String branch,
                      int year, String contact, String password) {
    public String fullName() { return firstName + " " + lastName; }
    @Override public String toString() { return id + " - " + fullName(); }
}

public static final class Snapshot {
    public final LinkedList<Student> students = new LinkedList<>();
    public final LinkedList<Staff> staff = new LinkedList<>();
    public final LinkedList<FeeAccount> fees = new LinkedList<>();
    public final LinkedList<Payment> payments = new LinkedList<>();
    public final LinkedList<Marks> marks = new LinkedList<>();
    public final LinkedList<Salary> salaries = new LinkedList<>();
    public String adminId = "admin", adminPassword = "admin123";
}

/** UTF-8 tab-separated snapshots. A prepared journal is replayed after an interrupted save. */
public static final class TextRepository {
    private static final List<String> FILES = List.of("studentlist.txt", "studentfee.txt",
        "MarksDetails.txt", "staff.txt", "receipt.txt", "validate.txt", "studentids.txt", "recordcount.txt");
    private final Path root;
    public TextRepository(Path root) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        Files.createDirectories(this.root);
        recover();
    }
    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
    }
    private static String unescape(String s) {
        StringBuilder b = new StringBuilder();
        for (int i=0;i<s.length();i++) {
            char c=s.charAt(i);
            if (c!='\\') { b.append(c); continue; }
            if (++i==s.length()) throw new IllegalArgumentException("Incomplete escape");
            b.append(switch(s.charAt(i)) {
                case '\\' -> '\\'; case 't' -> '\t'; case 'n' -> '\n'; case 'r' -> '\r';
                default -> throw new IllegalArgumentException("Unknown escape");
            });
        }
        return b.toString();
    }
    private static String row(Object... values) {
        StringJoiner j=new StringJoiner("\t");
        for(Object v:values) j.add(escape(String.valueOf(v)));
        return j.toString();
    }
    private <T> void read(String name, List<T> dest, int fields, Function<String[],T> parse) throws IOException {
        Path file=root.resolve(name);
        if (!Files.exists(file)) return;
        int line=0;
        for(String raw:Files.readAllLines(file,StandardCharsets.UTF_8)) {
            line++;
            if(raw.isEmpty()) continue;
            try {
                String[] a=raw.split("\t",-1);
                if(a.length!=fields) throw new IllegalArgumentException("Expected "+fields+" fields");
                for(int i=0;i<a.length;i++) a[i]=unescape(a[i]);
                dest.add(parse.apply(a));
            } catch(RuntimeException e) { throw new IOException(name+" line "+line+" is invalid",e); }
        }
    }
    public Snapshot load() throws IOException {
        Snapshot s=new Snapshot();
        read("studentlist.txt",s.students,7,a->new Student(a[0],a[1],a[2],a[3],Integer.parseInt(a[4]),a[5],a[6]));
        read("staff.txt",s.staff,7,a->new Staff(a[0],a[1],a[2],a[3],Boolean.parseBoolean(a[4]),Long.parseLong(a[5]),a[6]));
        List<String[]> fees=new ArrayList<>();
        read("studentfee.txt",fees,7,a->a);
        try {
            for(String[] a:fees) {
                if(a[0].equals("A")) s.fees.add(new FeeAccount(a[1],Category.valueOf(a[2]),Long.parseLong(a[3])));
                else if(a[0].equals("P")) s.payments.add(new Payment(Long.parseLong(a[3]),a[1],
                    Category.valueOf(a[2]),Long.parseLong(a[4]),Long.parseLong(a[5]),LocalDateTime.parse(a[6])));
                else throw new IllegalArgumentException("Unknown fee record type");
            }
        } catch(RuntimeException e) { throw new IOException("Invalid studentfee.txt record",e); }
        read("MarksDetails.txt",s.marks,4,a->new Marks(a[0],Integer.parseInt(a[1]),a[2],Integer.parseInt(a[3])));
        read("receipt.txt",s.salaries,10,a->new Salary(Long.parseLong(a[0]),a[1],YearMonth.parse(a[2]),
            Long.parseLong(a[3]),Long.parseLong(a[4]),Long.parseLong(a[5]),Long.parseLong(a[6]),
            Long.parseLong(a[7]),Long.parseLong(a[8]),Integer.parseInt(a[9])));
        List<String[]> admins=new ArrayList<>();
        read("validate.txt",admins,2,a->a);
        if(admins.size()>1) throw new IOException("Multiple administrator records");
        if(!admins.isEmpty()) { s.adminId=admins.get(0)[0]; s.adminPassword=admins.get(0)[1]; }
        else if(Files.exists(root.resolve("validate.txt"))) throw new IOException("Administrator record is empty");
        return s;
    }
    private static String lines(List<String> rows) {
        return rows.isEmpty() ? "" : String.join("\n",rows)+"\n";
    }
    private void recover() throws IOException {
        Path pending=root.resolve(".pending");
        if(!Files.exists(pending.resolve("ready"))) return;
        for(String name:FILES) {
            Path temp=root.resolve(name+".new");
            Files.copy(pending.resolve(name),temp,StandardCopyOption.REPLACE_EXISTING);
            try { Files.move(temp,root.resolve(name),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException e) { Files.move(temp,root.resolve(name),StandardCopyOption.REPLACE_EXISTING); }
        }
        Files.delete(pending.resolve("ready"));
        for(String name:FILES) Files.deleteIfExists(pending.resolve(name));
        Files.deleteIfExists(pending);
    }
    public void save(Snapshot s) throws IOException {
        recover();
        Map<String,List<String>> out=new LinkedHashMap<>();
        for(String name:FILES) out.put(name,new ArrayList<>());
        for(Student x:s.students) {
            out.get("studentlist.txt").add(row(x.id(),x.firstName(),x.lastName(),x.branch(),x.year(),x.contact(),x.password()));
            out.get("studentids.txt").add(row(x.id()));
        }
        for(Staff x:s.staff) out.get("staff.txt").add(row(x.id(),x.name(),x.branch(),x.designation(),x.active(),x.basicCents(),x.password()));
        for(FeeAccount x:s.fees) out.get("studentfee.txt").add(row("A",x.studentId(),x.category(),x.assessedCents(),0,0,0));
        for(Payment x:s.payments) out.get("studentfee.txt").add(row("P",x.studentId(),x.category(),x.id(),x.amountCents(),x.remainingCents(),x.time()));
        for(Marks x:s.marks) out.get("MarksDetails.txt").add(row(x.studentId(),x.semester(),x.subject(),x.score()));
        for(Salary x:s.salaries) out.get("receipt.txt").add(row(x.receiptId(),x.staffId(),x.month(),x.basicCents(),x.hraCents(),x.taCents(),x.tdsCents(),x.lossCents(),x.netCents(),x.lossDays()));
        out.get("validate.txt").add(row(s.adminId,s.adminPassword));
        long trans=s.payments.stream().mapToLong(Payment::id).max().orElse(0);
        out.get("recordcount.txt").add(row(s.students.size(),s.payments.size(),trans));
        Path pending=root.resolve(".pending");
        Files.createDirectories(pending);
        for(String name:FILES) Files.writeString(pending.resolve(name),lines(out.get(name)),StandardCharsets.UTF_8);
        Files.writeString(pending.resolve("ready"),"ready",StandardCharsets.UTF_8);
        recover();
    }
}

/** In-memory linked lists are edited first; save commits the complete snapshot. */
public static final class CollegeService {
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

    private final Scanner input = new Scanner(System.in);
    private final TextRepository repository;
    private CollegeService service;
    private CollegeManagementSystem(Path data) throws IOException {
        repository = new TextRepository(data);
        service = new CollegeService(repository);
    }
    private String read(String prompt) {
        System.out.print(prompt + ": ");
        if (!input.hasNextLine()) throw new NoSuchElementException("Input closed");
        return input.nextLine().trim();
    }
    private int number(String prompt) {
        try { return Integer.parseInt(read(prompt)); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Enter a whole number."); }
    }
    private void title(String name) {
        System.out.println("\n========== " + name + " ==========");
    }
    private void menu(String name, String... options) {
        title(name);
        for (int i=0;i<options.length;i++) System.out.println((i+1)+". "+options[i]);
    }
    private void invalid() { System.out.println("Invalid choice."); }
    private void show(Collection<?> rows, Function<Object,String> display) {
        if(rows.isEmpty()) System.out.println("No records found.");
        else for(Object row:rows) System.out.println(display.apply(row));
    }
    private void students(Collection<Student> rows) {
        show(rows,o->{Student s=(Student)o; return s.id()+" | "+s.fullName()+" | "+s.branch()+" | Year "+s.year()+" | "+s.contact();});
    }
    private void marks(Collection<Marks> rows) {
        show(rows,o->{Marks m=(Marks)o; return m.studentId()+" | Sem "+m.semester()+" | "+m.subject()+" | "+m.score()+" | "+(m.backlog()?"Backlog":"Pass");});
    }
    private void payments(Collection<Payment> rows) {
        show(rows,o->{Payment p=(Payment)o; return "Txn "+p.id()+" | "+p.studentId()+" | "+p.category()+" | Paid "+CollegeService.format(p.amountCents())+" | Remaining "+CollegeService.format(p.remainingCents())+" | "+p.time();});
    }
    private void staff(Collection<Staff> rows) {
        show(rows,o->{Staff s=(Staff)o; return s.id()+" | "+s.name()+" | "+s.branch()+" | "+s.designation()+" | "+(s.active()?"Active":"Inactive")+" | Basic "+CollegeService.format(s.basicCents());});
    }
    private void salaries(Collection<Salary> rows) {
        show(rows,o->CollegeService.receipt((Salary)o));
    }
    private void dues(String id) {
        Collection<Student> rows=id==null?service.students():List.of(service.student(id));
        for(Student s:rows) {
            System.out.print(s.id()+" | "+s.fullName());
            for(Category c:Category.values()) System.out.print(" | "+c+" "+CollegeService.format(service.due(s.id(),c)));
            System.out.println();
        }
        if(rows.isEmpty()) System.out.println("No students found.");
    }
    private Category category() {
        menu("Fee category","Bus","Library","Laboratory","Exam");
        int n=number("Choice");
        if(n<1 || n>4) throw new IllegalArgumentException("Choose a category from 1 to 4.");
        return Category.values()[n-1];
    }
    private void studentForm(boolean edit) {
        Student old=edit?service.student(read("Student ID")):null;
        String id=edit?old.id():read("Student ID");
        String first=read("First name"), last=read("Last name"), branch=read("Branch");
        int year=number("Year (1-4)");
        String contact=read("Contact (10 digits)"), password=read("Password");
        if(edit) service.modifyStudent(id,first,last,branch,year,contact,password);
        else service.addStudent(id,first,last,branch,year,contact,password);
        System.out.println("Student "+(edit?"updated":"added")+".");
    }
    private void studentManagement() {
        while(true) try {
            menu("Student Management","Add student","Modify student","Delete student","Display all","Search","Back");
            switch(number("Choice")) {
                case 1 -> studentForm(false);
                case 2 -> studentForm(true);
                case 3 -> {service.deleteStudent(read("Student ID")); System.out.println("Student deleted.");}
                case 4 -> students(service.students());
                case 5 -> {
                    menu("Search students","Branch","Year","Branch and year","Student ID");
                    switch(number("Choice")) {
                        case 1 -> students(service.searchStudents(read("Branch"),null,null));
                        case 2 -> students(service.searchStudents(null,number("Year"),null));
                        case 3 -> students(service.searchStudents(read("Branch"),number("Year"),null));
                        case 4 -> students(service.searchStudents(null,null,read("Student ID")));
                        default -> invalid();
                    }
                }
                case 6 -> {return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException e) {System.out.println("Error: "+e.getMessage());}
    }
    private void feeManagement() {
        while(true) try {
            menu("Fee Management","Set assessment","Make payment","Payment history","Search transactions","Individual dues","All dues","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Student ID"); Category c=category();
                    service.assessFee(id,c,CollegeService.money(read("Total assessment")));
                    System.out.println("Assessment saved in memory.");
                }
                case 2 -> {
                    String id=read("Student ID"); dues(id); Category c=category();
                    Payment p=service.pay(id,c,CollegeService.money(read("Amount")));
                    System.out.println("Payment recorded. Transaction ID: "+p.id()); payments(List.of(p));
                }
                case 3 -> payments(service.payments());
                case 4 -> {
                    menu("Search transactions","Student ID","Transaction ID","Category","Date");
                    int choice=number("Choice"); String key=read("Search value");
                    List<Payment> found=switch(choice) {
                        case 1 -> service.payments().stream().filter(p->p.studentId().equalsIgnoreCase(key)).toList();
                        case 2 -> service.payments().stream().filter(p->Long.toString(p.id()).equals(key)).toList();
                        case 3 -> {Category c=Category.valueOf(key.toUpperCase(Locale.ROOT)); yield service.payments().stream().filter(p->p.category()==c).toList();}
                        case 4 -> {LocalDate d=LocalDate.parse(key); yield service.payments().stream().filter(p->p.time().toLocalDate().equals(d)).toList();}
                        default -> {invalid(); yield List.of();}
                    };
                    payments(found);
                }
                case 5 -> dues(read("Student ID"));
                case 6 -> dues(null);
                case 7 -> {return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException | DateTimeException e) {System.out.println("Error: "+e.getMessage());}
    }
    private void marksManagement() {
        while(true) try {
            menu("Marks Management","Add marks","Display by student","Display by semester","Display backlogs","Display all","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Student ID"); int sem=number("Semester (1-8)");
                    String subject=read("Subject"); int score=number("Marks (0-100)");
                    service.addMarks(id,sem,subject,score); System.out.println("Marks added.");
                }
                case 2 -> {String id=service.student(read("Student ID")).id(); marks(service.marks().stream().filter(m->m.studentId().equals(id)).toList());}
                case 3 -> {int sem=number("Semester"); if(sem<1||sem>8) throw new IllegalArgumentException("Semester must be 1-8."); marks(service.marks().stream().filter(m->m.semester()==sem).toList());}
                case 4 -> marks(service.marks().stream().filter(Marks::backlog).toList());
                case 5 -> marks(service.marks());
                case 6 -> {return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException e) {System.out.println("Error: "+e.getMessage());}
    }
    private void staffManagement() {
        while(true) try {
            menu("Staff Management","Add staff","Remove staff","Display staff","Pay salary","Salary by staff ID","Monthly expenditure","Search staff","View receipt","Back");
            switch(number("Choice")) {
                case 1 -> {
                    String id=read("Staff ID"), name=read("Name"), branch=read("Branch"), designation=read("Designation");
                    long basic=CollegeService.money(read("Monthly basic salary"));
                    String password=read("Password");
                    service.addStaff(id,name,branch,designation,true,basic,password); System.out.println("Staff added.");
                }
                case 2 -> {service.removeStaff(read("Staff ID")); System.out.println("Staff removed.");}
                case 3 -> staff(service.staff());
                case 4 -> {
                    String id=read("Staff ID"); YearMonth month=YearMonth.parse(read("Month (YYYY-MM)"));
                    Salary p=service.paySalary(id,month,number("Loss days (0-30)"));
                    System.out.println("Salary processed."); salaries(List.of(p));
                }
                case 5 -> {String id=service.employee(read("Staff ID")).id(); salaries(service.salaries().stream().filter(p->p.staffId().equals(id)).toList());}
                case 6 -> {
                    YearMonth month=YearMonth.parse(read("Month (YYYY-MM)"));
                    List<Salary> list=service.salaries().stream().filter(p->p.month().equals(month)).toList();
                    salaries(list); System.out.println("Total net expenditure: "+CollegeService.format(list.stream().mapToLong(Salary::netCents).sum()));
                }
                case 7 -> {
                    String branch=read("Designation (blank for all)");
                    staff(service.staff().stream().filter(s->branch.isEmpty()||s.designation().equalsIgnoreCase(branch)).toList());
                }
                case 8 -> receipt(null);
                case 9 -> {return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException | DateTimeException e) {System.out.println("Error: "+e.getMessage());}
    }
    private void receipt(String owner) {
        String id=read("Receipt ID");
        Salary p=service.salaries().stream().filter(s->Long.toString(s.receiptId()).equals(id)
            && (owner==null || s.staffId().equals(owner))).findFirst()
            .orElseThrow(()->new IllegalArgumentException("Receipt not found."));
        salaries(List.of(p));
    }
    private void save() throws IOException {
        service.save(); System.out.println("Changes saved to text files.");
    }
    private void admin() {
        while(true) try {
            menu("Admin Dashboard","Student management","Fee management","Marks management","Staff management","Save changes","Log out");
            switch(number("Choice")) {
                case 1 -> studentManagement();
                case 2 -> feeManagement();
                case 3 -> marksManagement();
                case 4 -> staffManagement();
                case 5 -> save();
                case 6 -> {if(finish()) return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException | IOException e) {System.out.println("Error: "+e.getMessage());}
    }
    private void studentDashboard(String id) {
        while(true) try {
            menu("Student Dashboard","Personal details","Marks","Payment history","Remaining dues","Change password","Save changes","Log out");
            switch(number("Choice")) {
                case 1 -> students(List.of(service.student(id)));
                case 2 -> marks(service.marks().stream().filter(m->m.studentId().equals(id)).toList());
                case 3 -> payments(service.payments().stream().filter(p->p.studentId().equals(id)).toList());
                case 4 -> dues(id);
                case 5 -> {String old=read("Current password"), next=read("New password"); service.changePassword(id,old,next); System.out.println("Password changed. Save to keep it.");}
                case 6 -> save();
                case 7 -> {if(finish()) return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException | IOException e) {System.out.println("Error: "+e.getMessage());}
    }
    private void staffDashboard(String id) {
        while(true) try {
            menu("Staff Dashboard","Personal details","Salary history","View receipt","Log out");
            switch(number("Choice")) {
                case 1 -> staff(List.of(service.employee(id)));
                case 2 -> salaries(service.salaries().stream().filter(s->s.staffId().equals(id)).toList());
                case 3 -> receipt(id);
                case 4 -> {return;}
                default -> invalid();
            }
        } catch(IllegalArgumentException e) {System.out.println("Error: "+e.getMessage());}
    }
    private boolean finish() throws IOException {
        if(!service.dirty()) return true;
        String answer=read("Save pending changes? (y/n/cancel)");
        if(answer.equalsIgnoreCase("y")) {save(); return true;}
        if(answer.equalsIgnoreCase("n")) {service=new CollegeService(repository); System.out.println("Changes discarded."); return true;}
        return false;
    }
    private void start() throws IOException {
        while(true) try {
            menu("College Management System","Admin login","Student login","Staff login","Exit");
            int choice=number("Choice");
            if(choice==4) {if(finish()) {System.out.println("Goodbye."); return;} continue;}
            if(choice<1||choice>3) {invalid(); continue;}
            String role=switch(choice){case 1->"Admin";case 2->"Student";default->"Staff";};
            String id=read(role+" ID"), password=read("Password");
            if(!service.login(role,id,password)) {System.out.println("Invalid credentials."); continue;}
            System.out.println("Login successful.");
            switch(choice) {
                case 1 -> admin();
                case 2 -> studentDashboard(service.student(id).id());
                case 3 -> staffDashboard(service.employee(id).id());
            }
        } catch(IllegalArgumentException e) {System.out.println("Error: "+e.getMessage());}
    }
    public static void main(String[] args) {
        try {
            CollegeManagementSystem app=new CollegeManagementSystem(Path.of(args.length==0?"data":args[0]));
            try {app.start();}
            catch(NoSuchElementException e) {
                if(app.service.dirty()) {app.save();}
                System.out.println("\nInput closed.");
            }
        } catch(IOException | RuntimeException e) {System.err.println("Unable to run: "+e.getMessage());}
    }
}
