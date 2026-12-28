package ui;

import model.*;
import service.CollegeService;
import repository.TextRepository;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

public final class App extends JFrame {
    private CollegeService service;
    private final TextRepository repo;
    private String role, user;
    private JTabbedPane tabs;
    private JLabel status;
    private static final Color NAVY=new Color(25,43,67), BLUE=new Color(32,98,162);
    public App(TextRepository repo) throws IOException {
        super("College Management System"); this.repo=repo; service=new CollegeService(repo);
        setSize(1080,720); setMinimumSize(new Dimension(820,540)); setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter(){ public void windowClosing(WindowEvent e) { if(resolveChanges()) dispose(); }});
        loginScreen();
    }
    private void message(String s) { JOptionPane.showMessageDialog(this,s,"College Management",JOptionPane.INFORMATION_MESSAGE); }
    private void run(Runnable r) {
        try { r.run(); } catch(RuntimeException e) {
            JOptionPane.showMessageDialog(this,e.getMessage()==null?"Operation failed.":e.getMessage(),"Unable to complete",JOptionPane.ERROR_MESSAGE);
        }
    }
    private JPanel header(String title,String subtitle) {
        JPanel p=new JPanel(new BorderLayout()); p.setBackground(NAVY); p.setBorder(BorderFactory.createEmptyBorder(16,22,16,22));
        JLabel t=new JLabel(title); t.setForeground(Color.WHITE); t.setFont(t.getFont().deriveFont(Font.BOLD,23f));
        JLabel sub=new JLabel(subtitle); sub.setForeground(new Color(197,215,232));
        p.add(t,BorderLayout.NORTH); p.add(sub,BorderLayout.SOUTH); return p;
    }
    private void loginScreen() {
        role=null; user=null; getContentPane().removeAll(); setLayout(new BorderLayout());
        add(header("College Management System","Academic administration  |  Desktop workspace"),BorderLayout.NORTH);
        JPanel center=new JPanel(new GridBagLayout()); JPanel form=new JPanel(new GridLayout(0,1,8,8));
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(205,215,225)),
            BorderFactory.createEmptyBorder(22,28,22,28)));
        JLabel heading=new JLabel("Sign in"); heading.setFont(heading.getFont().deriveFont(Font.BOLD,20f)); form.add(heading);
        JComboBox<String> roles=new JComboBox<>(new String[]{"Admin","Student","Staff"});
        JTextField id=new JTextField(24); JPasswordField pass=new JPasswordField(24);
        form.add(new JLabel("Role")); form.add(roles); form.add(new JLabel("ID")); form.add(id);
        form.add(new JLabel("Password")); form.add(pass);
        JButton sign=new JButton("Sign in"); sign.setBackground(BLUE); sign.setForeground(Color.WHITE); form.add(sign);
        Runnable action=()->{
            String r=(String)roles.getSelectedItem(), u=id.getText().trim();
            if(!service.login(r,u,new String(pass.getPassword()))) { message("Invalid credentials or inactive staff account."); return; }
            role=r; user=r.equals("Student")?service.student(u).id():r.equals("Staff")?service.employee(u).id():u;
            dashboard(0);
        };
        sign.addActionListener(e->run(action)); pass.addActionListener(e->run(action));
        center.add(form); add(center,BorderLayout.CENTER); revalidate(); repaint();
    }
    private boolean resolveChanges() {
        if(!service.dirty()) return true;
        int choice=JOptionPane.showConfirmDialog(this,"Save pending changes?","Unsaved changes",JOptionPane.YES_NO_CANCEL_OPTION);
        try {
            if(choice==JOptionPane.YES_OPTION) { service.save(); return true; }
            if(choice==JOptionPane.NO_OPTION) { service=new CollegeService(repo); return true; }
        } catch(IOException e) { message("Could not save or reload: "+e.getMessage()); }
        return false;
    }
    private void save() {
        try { service.save(); updateStatus(); message("Changes saved."); }
        catch(IOException e) { message("Save failed. Keep the application open and retry. "+e.getMessage()); }
    }
    private void updateStatus() { if(status!=null) status.setText(service.dirty()?"Pending changes - use Save changes":"All changes saved"); }
    private void dashboard(int selected) {
        getContentPane().removeAll(); setLayout(new BorderLayout());
        JPanel top=header(role+" dashboard","Signed in as "+user);
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.RIGHT)); controls.setOpaque(false);
        if(!role.equals("Staff")) { JButton save=new JButton("Save changes"); save.addActionListener(e->save()); controls.add(save); }
        JButton logout=new JButton("Log out"); logout.addActionListener(e->{if(resolveChanges()) loginScreen();}); controls.add(logout);
        top.add(controls,BorderLayout.EAST); add(top,BorderLayout.NORTH);
        tabs=new JTabbedPane();
        if(role.equals("Admin")) { studentsTab(); feesTab(); marksTab(false); staffTab(); salaryTab(false); }
        else if(role.equals("Student")) { profileTab(); marksTab(true); myFeesTab(); }
        else { profileTab(); salaryTab(true); }
        add(tabs,BorderLayout.CENTER);
        status=new JLabel(); status.setBorder(BorderFactory.createEmptyBorder(8,14,8,14)); updateStatus(); add(status,BorderLayout.SOUTH);
        tabs.setSelectedIndex(Math.min(selected,tabs.getTabCount()-1)); revalidate(); repaint();
    }
    private void refresh() { dashboard(tabs.getSelectedIndex()); }
    private record Input(String label,String value,String[] choices,boolean secret) {}
    private Input f(String label,String value) { return new Input(label,value,null,false); }
    private Input pw(String label) { return new Input(label,"",null,true); }
    private Input choice(String label,String[] values) { return new Input(label,"",values,false); }
    private String[] form(String title,Input... fields) {
        JPanel p=new JPanel(new GridLayout(0,2,9,9)); List<JComponent> entries=new ArrayList<>();
        for(Input f:fields) {
            p.add(new JLabel(f.label())); JComponent c;
            if(f.choices()!=null) c=new JComboBox<>(f.choices());
            else if(f.secret()) c=new JPasswordField(f.value(),20);
            else c=new JTextField(f.value(),20);
            entries.add(c); p.add(c);
        }
        if(JOptionPane.showConfirmDialog(this,p,title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION) return null;
        String[] a=new String[entries.size()];
        for(int i=0;i<a.length;i++) {
            JComponent c=entries.get(i);
            a[i]=c instanceof JComboBox<?> b ? String.valueOf(b.getSelectedItem()) :
                c instanceof JPasswordField w ? new String(w.getPassword()) : ((JTextField)c).getText().trim();
        }
        return a;
    }
    private String ask(String label) { String[] a=form(label,f(label,"")); return a==null?null:a[0]; }
    private int num(String s) { try { return Integer.parseInt(s); } catch(NumberFormatException e) { throw new IllegalArgumentException("Enter a whole number."); } }
    private YearMonth month(String s) { try { return YearMonth.parse(s); } catch(DateTimeException e) { throw new IllegalArgumentException("Enter month as YYYY-MM."); } }
    private JPanel panel(String name,String[] columns,List<Object[]> rows, Object... actions) {
        JPanel p=new JPanel(new BorderLayout(8,8)); p.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        DefaultTableModel model=new DefaultTableModel(columns,0) { public boolean isCellEditable(int r,int c) { return false; } };
        for(Object[] row:rows) model.addRow(row);
        JTable table=new JTable(model); table.setAutoCreateRowSorter(true); table.setRowHeight(25);
        table.setFillsViewportHeight(true); table.getTableHeader().setReorderingAllowed(false);
        p.add(new JScrollPane(table),BorderLayout.CENTER);
        if(actions.length>0) {
            JPanel bar=new JPanel(new FlowLayout(FlowLayout.LEFT));
            for(int i=0;i<actions.length;i+=2) {
                JButton b=new JButton((String)actions[i]); Runnable r=(Runnable)actions[i+1];
                b.addActionListener(e->run(r)); bar.add(b);
            }
            p.add(bar,BorderLayout.NORTH);
        }
        tabs.addTab(name,p); return p;
    }
    private List<Object[]> studentRows(List<Student> list) {
        List<Object[]> out=new ArrayList<>();
        for(Student x:list) out.add(new Object[]{x.id(),x.firstName(),x.lastName(),x.branch(),x.year(),x.contact()});
        return out;
    }
    private static final String[] STUDENT_COL={"ID","First name","Last name","Branch","Year","Contact"};
    private void studentsTab() {
        panel("Students",STUDENT_COL,studentRows(service.students()),
          "Add",(Runnable)()->studentForm(null), "Modify",(Runnable)()->{
              String id=ask("Student ID"); if(id!=null) studentForm(service.student(id));
          }, "Delete",(Runnable)()->{
              String id=ask("Student ID"); if(id!=null && JOptionPane.showConfirmDialog(this,"Delete student "+id+"?","Confirm",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) { service.deleteStudent(id); refresh(); }
          }, "Search",(Runnable)()->{
              String[] a=form("Search students",f("Branch (optional)",""),f("Year (optional)",""),f("ID (optional)",""));
              if(a!=null) results("Student search",STUDENT_COL,studentRows(service.searchStudents(a[0].isEmpty()?null:a[0],a[1].isEmpty()?null:num(a[1]),a[2].isEmpty()?null:a[2])));
          }, "Refresh",(Runnable)this::refresh);
    }
    private void studentForm(Student x) {
        String[] a=form(x==null?"Add student":"Modify student",
          f("ID",x==null?"":x.id()),f("First name",x==null?"":x.firstName()),f("Last name",x==null?"":x.lastName()),
          f("Branch",x==null?"":x.branch()),f("Year (1-4)",x==null?"1":""+x.year()),
          f("Contact (10 digits)",x==null?"":x.contact()),pw(x==null?"Password":"Password (enter desired password)"));
        if(a==null) return;
        if(x==null) service.addStudent(a[0],a[1],a[2],a[3],num(a[4]),a[5],a[6]);
        else { if(!x.id().equalsIgnoreCase(a[0])) throw new IllegalArgumentException("Student ID cannot be changed.");
            service.modifyStudent(x.id(),a[1],a[2],a[3],num(a[4]),a[5],a[6]); }
        refresh();
    }
    private void results(String title,String[] cols,List<Object[]> rows) {
        DefaultTableModel m=new DefaultTableModel(cols,0) { public boolean isCellEditable(int r,int c){return false;} };
        for(Object[] row:rows) m.addRow(row);
        JTable t=new JTable(m); t.setAutoCreateRowSorter(true); t.setRowHeight(24);
        JScrollPane sp=new JScrollPane(t); sp.setPreferredSize(new Dimension(760,320));
        JOptionPane.showMessageDialog(this,sp,title,JOptionPane.PLAIN_MESSAGE);
    }
    private String[] categories() { return Arrays.stream(Category.values()).map(Enum::name).toArray(String[]::new); }
    private static final String[] PAY_COL={"Transaction","Student","Category","Paid","Remaining","Time"};
    private List<Object[]> payRows(List<Payment> list) {
        List<Object[]> out=new ArrayList<>();
        for(Payment p:list) out.add(new Object[]{p.id(),p.studentId(),p.category(),CollegeService.format(p.amountCents()),CollegeService.format(p.remainingCents()),p.time()});
        return out;
    }
    private List<Object[]> dueRows(String only) {
        List<Object[]> out=new ArrayList<>();
        for(Student s:service.students()) if(only==null || s.id().equals(only))
            out.add(new Object[]{s.id(),s.fullName(),CollegeService.format(service.due(s.id(),Category.BUS)),
              CollegeService.format(service.due(s.id(),Category.LIBRARY)),CollegeService.format(service.due(s.id(),Category.LABORATORY)),
              CollegeService.format(service.due(s.id(),Category.EXAM))});
        return out;
    }
    private static final String[] DUE_COL={"Student","Name","Bus","Library","Laboratory","Exam"};
    private void feesTab() {
        panel("Fees",PAY_COL,payRows(service.payments()),
          "Assess fee",(Runnable)()->{String[] a=form("Set total assessment",f("Student ID",""),choice("Category",categories()),f("Total amount",""));
             if(a!=null){service.assessFee(a[0],Category.valueOf(a[1]),CollegeService.money(a[2])); refresh();}},
          "Make payment",(Runnable)()->{String[] a=form("Make payment",f("Student ID",""),choice("Category",categories()),f("Amount",""));
             if(a!=null){Payment p=service.pay(a[0],Category.valueOf(a[1]),CollegeService.money(a[2])); refresh(); message("Payment recorded. Transaction "+p.id());}},
          "Dues",(Runnable)()->{String id=ask("Student ID (blank for all)"); if(id!=null){if(!id.isEmpty()) id=service.student(id).id(); results("Outstanding dues",DUE_COL,dueRows(id.isEmpty()?null:id));}},
          "Search",(Runnable)()->{
             String[] a=form("Search transactions",f("Student ID (optional)",""),f("Transaction ID (optional)",""),f("Category (optional)",""),f("Date YYYY-MM-DD (optional)",""));
             if(a!=null && !a[3].isEmpty()) {
                 try { LocalDate.parse(a[3]); } catch(DateTimeException e) { throw new IllegalArgumentException("Enter date as YYYY-MM-DD."); }
             }
             if(a!=null) { List<Payment> list=service.payments().stream().filter(p->(a[0].isEmpty()||p.studentId().equalsIgnoreCase(a[0]))
              &&(a[1].isEmpty()||Long.toString(p.id()).equals(a[1]))&&(a[2].isEmpty()||p.category().name().equalsIgnoreCase(a[2]))
              &&(a[3].isEmpty()||p.time().toLocalDate().toString().equals(a[3]))).toList();
              results("Transaction search",PAY_COL,payRows(list)); }
          });
    }
    private static final String[] MARK_COL={"Student","Semester","Subject","Marks","Result"};
    private List<Object[]> markRows(List<Marks> list) {
        List<Object[]> out=new ArrayList<>(); for(Marks m:list) out.add(new Object[]{m.studentId(),m.semester(),m.subject(),m.score(),m.backlog()?"Backlog":"Pass"}); return out;
    }
    private void marksTab(boolean own) {
        List<Marks> list=service.marks().stream().filter(m->!own||m.studentId().equals(user)).toList();
        if(own) { panel("Marks",MARK_COL,markRows(list)); return; }
        panel("Marks",MARK_COL,markRows(list),
          "Add marks",(Runnable)()->{String[] a=form("Add marks",f("Student ID",""),f("Semester (1-8)","1"),f("Subject",""),f("Marks (0-100)",""));
             if(a!=null){service.addMarks(a[0],num(a[1]),a[2],num(a[3])); refresh();}},
          "Search",(Runnable)()->{String[] a=form("Search marks",f("Student ID (optional)",""),f("Semester (optional)",""));
             if(a!=null) results("Marks search",MARK_COL,markRows(service.marks().stream().filter(m->(a[0].isEmpty()||m.studentId().equalsIgnoreCase(a[0]))&&(a[1].isEmpty()||m.semester()==num(a[1]))).toList()));},
          "Backlogs",(Runnable)()->results("Backlogs (below 40)",MARK_COL,markRows(service.marks().stream().filter(Marks::backlog).toList())));
    }
    private void staffTab() {
        List<Object[]> rows=new ArrayList<>(); for(Staff s:service.staff()) rows.add(new Object[]{s.id(),s.name(),s.branch(),s.designation(),s.active()?"Active":"Inactive",CollegeService.format(s.basicCents())});
        panel("Staff",new String[]{"ID","Name","Branch","Designation","Status","Basic salary"},rows,
          "Add",(Runnable)()->{String[] a=form("Add staff",f("ID",""),f("Name",""),f("Branch",""),f("Designation",""),
              choice("Status",new String[]{"Active","Inactive"}),f("Monthly basic salary",""),pw("Password"));
              if(a!=null){service.addStaff(a[0],a[1],a[2],a[3],a[4].equals("Active"),CollegeService.money(a[5]),a[6]);refresh();}},
          "Remove",(Runnable)()->{String id=ask("Staff ID"); if(id!=null && JOptionPane.showConfirmDialog(this,"Remove staff "+id+"?","Confirm",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){service.removeStaff(id);refresh();}},
          "Search",(Runnable)()->{String[] a=form("Search staff",f("ID (optional)",""),f("Designation (optional)",""));
              if(a!=null) { List<Object[]> found=new ArrayList<>();
                  for(Staff s:service.staff()) if((a[0].isEmpty()||s.id().equalsIgnoreCase(a[0]))&&(a[1].isEmpty()||s.designation().equalsIgnoreCase(a[1])))
                      found.add(new Object[]{s.id(),s.name(),s.branch(),s.designation(),s.active()?"Active":"Inactive",CollegeService.format(s.basicCents())});
                  results("Staff search",new String[]{"ID","Name","Branch","Designation","Status","Basic salary"},found);
              }});
    }
    private static final String[] SAL_COL={"Receipt","Staff","Month","Basic","HRA","TA","TDS","Loss","Net"};
    private List<Object[]> salaryRows(List<Salary> list) {
        List<Object[]> rows=new ArrayList<>(); for(Salary s:list) rows.add(new Object[]{s.receiptId(),s.staffId(),s.month(),
          CollegeService.format(s.basicCents()),CollegeService.format(s.hraCents()),CollegeService.format(s.taCents()),
          CollegeService.format(s.tdsCents()),CollegeService.format(s.lossCents()),CollegeService.format(s.netCents())}); return rows;
    }
    private void salaryTab(boolean own) {
        List<Salary> list=service.salaries().stream().filter(s->!own||s.staffId().equals(user)).toList();
        Runnable receipt=()->{
            String id=ask("Receipt ID"); if(id==null) return;
            Salary p=list.stream().filter(s->Long.toString(s.receiptId()).equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Receipt not found."));
            JTextArea area=new JTextArea(CollegeService.receipt(p)); area.setEditable(false); area.setFont(new Font(Font.MONOSPACED,Font.PLAIN,14));
            int c=JOptionPane.showOptionDialog(this,new JScrollPane(area),"Salary receipt",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,new String[]{"Export text","Close"},"Close");
            if(c==0) { JFileChooser fc=new JFileChooser(); fc.setSelectedFile(new File("salary-"+p.receiptId()+".txt"));
                if(fc.showSaveDialog(this)==JFileChooser.APPROVE_OPTION) {
                    Path path=fc.getSelectedFile().toPath();
                    if(Files.exists(path) && JOptionPane.showConfirmDialog(this,"Replace existing file?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
                    try { Files.writeString(path,CollegeService.receipt(p)); message("Receipt exported."); }
                    catch(IOException e){throw new IllegalArgumentException("Export failed: "+e.getMessage());}
                }
            }
        };
        if(own) panel("Salary history",SAL_COL,salaryRows(list),"View receipt",receipt);
        else panel("Salary",SAL_COL,salaryRows(list),
          "Pay salary",(Runnable)()->{String[] a=form("Process salary",f("Staff ID",""),f("Month (YYYY-MM)",YearMonth.now().toString()),f("Loss days (0-30)","0"));
            if(a!=null){Salary p=service.paySalary(a[0],month(a[1]),num(a[2])); refresh(); message(CollegeService.receipt(p));}},
          "View receipt",receipt,
          "By staff",(Runnable)()->{String id=ask("Staff ID"); if(id!=null){String key=service.employee(id).id(); results("Salary details",SAL_COL,salaryRows(service.salaries().stream().filter(s->s.staffId().equals(key)).toList()));}},
          "Monthly expense",(Runnable)()->{String m=ask("Month (YYYY-MM)"); if(m!=null){YearMonth ym=month(m);
            List<Salary> a=service.salaries().stream().filter(s->s.month().equals(ym)).toList();
            long total=a.stream().mapToLong(Salary::netCents).sum(); results("Monthly salaries",SAL_COL,salaryRows(a)); message("Total net expenditure: "+CollegeService.format(total));}});
    }
    private void profileTab() {
        List<Object[]> rows=new ArrayList<>();
        if(role.equals("Student")) {
            Student s=service.student(user); rows.add(new Object[]{s.id(),s.firstName(),s.lastName(),s.branch(),s.year(),s.contact()});
            panel("My details",STUDENT_COL,rows,"Change password",(Runnable)()->{String[] a=form("Change password",pw("Current password"),pw("New password"));
                if(a!=null){service.changePassword(user,a[0],a[1]);refresh();message("Password changed. Save changes to keep it.");}});
        } else { Staff s=service.employee(user); rows.add(new Object[]{s.id(),s.name(),s.branch(),s.designation(),s.active()?"Active":"Inactive",CollegeService.format(s.basicCents())});
            panel("My details",new String[]{"ID","Name","Branch","Designation","Status","Basic salary"},rows); }
    }
    private void myFeesTab() {
        panel("My dues",DUE_COL,dueRows(user));
        panel("My payments",PAY_COL,payRows(service.payments().stream().filter(p->p.studentId().equals(user)).toList()));
    }
}
