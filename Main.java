import Admin.*;
import Student.*;
import Staff.*;
import Database.DatabaseConnection;
import Models.*;
import Utils.Constants;
import java.io.IOException;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.util.NoSuchElementException;
import static Utils.Console.*;

public class Main {
    public static void main(String[] args) {
        try {
            DatabaseConnection db=new DatabaseConnection(Path.of(args.length==0?Constants.DEFAULT_DATA_DIRECTORY:args[0]));
            try {
                while(true) {
                    try {
                        menu("College Management System","Admin login","Student login","Staff login","Exit");
                        int choice=number("Choice");
                        if(choice==4) {
                            if(finish(db)) { System.out.println("Goodbye."); return; }
                            continue;
                        }
                        if(choice<1 || choice>3) { invalid(); continue; }
                        String id=read("ID"), password=read("Password");
                        if(choice==1) {
                            if(!AdminLogin.matches(db,id,password)) { System.out.println("Invalid credentials."); continue; }
                            System.out.println("Login successful."); new AdminHomeScreen(db).run();
                        } else if(choice==2) {
                            Student s=StudentLogin.authenticate(db,id,password);
                            if(s==null) { System.out.println("Invalid credentials."); continue; }
                            System.out.println("Login successful."); new StudentHomeScreen(db,s.id()).run();
                        } else {
                            Staff s=StaffLogin.authenticate(db,id,password);
                            if(s==null) { System.out.println("Invalid credentials."); continue; }
                            System.out.println("Login successful."); new StaffHomeScreen(db,s.id()).run();
                        }
                    } catch(IllegalArgumentException | DateTimeException e) { error(e); }
                }
            } catch(NoSuchElementException e) {
                if(db.state.dirty) save(db);
                System.out.println("\nInput closed.");
            }
        } catch(IOException e) { System.err.println("Unable to open records: "+e.getMessage()); }
    }
}
