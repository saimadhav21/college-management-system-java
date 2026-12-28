import javax.swing.*;
import java.nio.file.Path;
import repository.TextRepository;
import ui.App;

public final class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                Path data=Path.of(args.length==0?"data":args[0]);
                new App(new TextRepository(data)).setVisible(true);
            } catch(Exception e) {
                JOptionPane.showMessageDialog(null,"Cannot open college records: "+e.getMessage(),
                    "Startup error",JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
