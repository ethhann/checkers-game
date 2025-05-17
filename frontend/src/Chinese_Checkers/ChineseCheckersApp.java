import javax.swing.SwingUtilities;
import javax.swing.UIManager;


public class ChineseCheckersApp {

    public static void main(String[] args) {
        // 設定為系統預設的外觀與風格 (System Look and Feel)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println("無法設定系統預設的外觀與風格，將使用 Java 預設風格 (Metal)。");
            e.printStackTrace();
        }

        // 使用 SwingUtilities.invokeLater 確保 GUI 更新在事件分派執行緒中執行
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new MainFrame();
            }
        });
    }
}