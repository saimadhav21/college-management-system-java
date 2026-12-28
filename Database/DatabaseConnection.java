package Database;

import Models.*;
import Utils.FileHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.function.Function;

/** UTF-8 tab-separated snapshots. A prepared journal is replayed after an interrupted save. */
public final class DatabaseConnection {
    private static final List<String> FILES = List.of("studentlist.txt", "studentfee.txt",
        "MarksDetails.txt", "staff.txt", "receipt.txt", "validate.txt", "studentids.txt", "recordcount.txt");
    private final Path root;
    public final Snapshot state;
    public DatabaseConnection(Path root) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        Files.createDirectories(this.root);
        recover();
        state=load();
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
        for(String raw:FileHandler.readLines(file)) {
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
    public void save() throws IOException { save(state); state.dirty=false; }
    public void save(Snapshot s) throws IOException {
        recover();
        Map<String,List<String>> out=new LinkedHashMap<>();
        for(String name:FILES) out.put(name,new ArrayList<>());
        for(Student x:s.students) {
            out.get("studentlist.txt").add(row(x.id(),x.firstName(),x.lastName(),x.branch(),x.year(),x.contact(),x.password()));
            out.get("studentids.txt").add(row(x.id()));
        }
        for(Staff x:s.staff) out.get("staff.txt").add(row(x.id(),x.name(),x.branch(),x.designation(),x.active(),x.basicCents(),x.password()));
        for(FeeAccount x:s.fees) out.get("studentfee.txt").add(row("A",x.studentId(),x.category(),x.assessedCents(),0,0,""));
        for(Payment x:s.payments) out.get("studentfee.txt").add(row("P",x.studentId(),x.category(),x.id(),x.amountCents(),x.remainingCents(),x.time()));
        for(Marks x:s.marks) out.get("MarksDetails.txt").add(row(x.studentId(),x.semester(),x.subject(),x.score()));
        for(Salary x:s.salaries) out.get("receipt.txt").add(row(x.receiptId(),x.staffId(),x.month(),x.basicCents(),x.hraCents(),x.taCents(),x.tdsCents(),x.lossCents(),x.netCents(),x.lossDays()));
        out.get("validate.txt").add(row(s.adminId,s.adminPassword));
        long trans=s.payments.stream().mapToLong(Payment::id).max().orElse(0);
        out.get("recordcount.txt").add(row(s.students.size(),s.payments.size(),trans));
        Path pending=root.resolve(".pending");
        Files.createDirectories(pending);
        for(String name:FILES) FileHandler.write(pending.resolve(name),lines(out.get(name)));
        FileHandler.write(pending.resolve("ready"),"ready");
        recover();
    }
    public void reload() throws IOException {
        Snapshot fresh=load();
        state.students.clear(); state.students.addAll(fresh.students);
        state.staff.clear(); state.staff.addAll(fresh.staff);
        state.fees.clear(); state.fees.addAll(fresh.fees);
        state.payments.clear(); state.payments.addAll(fresh.payments);
        state.marks.clear(); state.marks.addAll(fresh.marks);
        state.salaries.clear(); state.salaries.addAll(fresh.salaries);
        state.adminId=fresh.adminId; state.adminPassword=fresh.adminPassword; state.dirty=false;
    }}
