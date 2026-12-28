package Utils;
import Database.DatabaseConnection;
import Models.*;
import java.io.IOException;
import java.util.*;
import static Utils.Validation.format;

public final class Console {
    private static final Scanner INPUT = new Scanner(System.in);
    private Console() {}
    public static String read(String prompt) {
        System.out.print(prompt + ": ");
        if (!INPUT.hasNextLine()) throw new NoSuchElementException("Input closed");
        return INPUT.nextLine().trim();
    }
    public static int number(String prompt) {
        try { return Integer.parseInt(read(prompt)); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Enter a whole number."); }
    }
    public static void menu(String title, String... options) {
        System.out.println("\n========== " + title + " ==========");
        for (int i=0; i<options.length; i++) System.out.println((i+1)+". "+options[i]);
    }
    public static void invalid() { System.out.println("Invalid choice."); }
    public static void error(RuntimeException e) { System.out.println("Error: "+e.getMessage()); }
    public static void students(Collection<Student> rows) {
        if(rows.isEmpty()) System.out.println("No students found.");
        for(Student s:rows) System.out.println(s.id()+" | "+s.fullName()+" | "+s.branch()+" | Year "+s.year()+" | "+s.contact());
    }
    public static void marks(Collection<Marks> rows) {
        if(rows.isEmpty()) System.out.println("No marks found.");
        for(Marks m:rows) System.out.println(m.studentId()+" | Sem "+m.semester()+" | "+m.subject()+" | "+m.score()+" | "+(m.backlog()?"Backlog":"Pass"));
    }
    public static void staff(Collection<Staff> rows) {
        if(rows.isEmpty()) System.out.println("No staff found.");
        for(Staff s:rows) System.out.println(s.id()+" | "+s.name()+" | "+s.branch()+" | "+s.designation()+" | "+(s.active()?"Active":"Inactive")+" | Basic "+format(s.basicCents()));
    }
    public static void salaries(Collection<Salary> rows) {
        if(rows.isEmpty()) System.out.println("No salary receipts found.");
        for(Salary s:rows) System.out.print(Database.StaffRepository.receipt(s));
    }
    public static boolean save(DatabaseConnection db) {
        try { db.save(); System.out.println("Changes saved to text files."); return true; }
        catch(IOException e) { System.out.println("Save failed: "+e.getMessage()); return false; }
    }
    public static boolean finish(DatabaseConnection db) {
        if(!db.state.dirty) return true;
        String answer=read("Save pending changes? (y/n/cancel)");
        if(answer.equalsIgnoreCase("y")) return save(db);
        if(answer.equalsIgnoreCase("n")) {
            try { db.reload(); System.out.println("Changes discarded."); return true; }
            catch(IOException e) { System.out.println("Reload failed: "+e.getMessage()); }
        }
        return false;
    }
}
