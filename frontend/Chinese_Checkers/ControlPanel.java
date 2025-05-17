import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;

public class ControlPanel extends JPanel {

    private MainFrame mainFrame;
    private JButton newGameButton;
    private JButton rulesButton;
    private JButton endTurnButton;
    private JButton undoButton; // 新增 Undo 按鈕
    private JLabel statusLabel;
    private JLabel currentPlayerLabel;

    public ControlPanel(MainFrame frame) {
        this.mainFrame = frame;
        // 使用 GridBagLayout 以獲得更好的控制
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER; // 每個元件佔滿一行
        gbc.fill = GridBagConstraints.HORIZONTAL;      // 水平填滿
        gbc.insets = new Insets(5, 5, 5, 5);    // 上下左右的間隔 (5px)

        // 建議按鈕大小一致，並加上圖示 (這裡僅用文字)
        Dimension buttonSize = new Dimension(180, 30); // 範例按鈕大小

        newGameButton = new JButton("新遊戲 (N)");
        newGameButton.setMnemonic(KeyEvent.VK_N); // 助記符 (Alt+N)
        newGameButton.setPreferredSize(buttonSize);
        newGameButton.addActionListener(e -> mainFrame.startNewGame());
        add(newGameButton, gbc);

        rulesButton = new JButton("遊戲規則 (R)");
        rulesButton.setMnemonic(KeyEvent.VK_R);
        rulesButton.setPreferredSize(buttonSize);
        rulesButton.addActionListener(e -> mainFrame.showRules());
        add(rulesButton, gbc);

        endTurnButton = new JButton("結束回合 (E)");
        endTurnButton.setMnemonic(KeyEvent.VK_E);
        endTurnButton.setPreferredSize(buttonSize);
        endTurnButton.setEnabled(false);
        endTurnButton.addActionListener(e -> {
            // 通知遊戲邏輯結束當前回合
            // mainFrame.getGameBoardPanel().endCurrentPlayerTurn(); // 假設 GameBoardPanel 有此方法
            mainFrame.getGameBoardPanel().requestEndTurn(); // GameBoardPanel 應有此方法
        });
        add(endTurnButton, gbc);
        
        // Undo 按鈕 (目前僅為示意，功能尚未完整實作)
        undoButton = new JButton("悔棋 (U) - 待實作");
        undoButton.setMnemonic(KeyEvent.VK_U);
        undoButton.setPreferredSize(buttonSize);
        undoButton.setEnabled(false); // 初始禁用
        undoButton.setToolTipText("此功能將允許您撤銷上一步移動 (尚未完成)。");
        undoButton.addActionListener(e -> {
            // mainFrame.getGameBoardPanel().undoLastMove(); // GameBoardPanel 應有此方法
             updateStatus("提示：悔棋功能正在開發中。");
        });
        add(undoButton, gbc);


        // 增加一些垂直間隔
        gbc.weighty = 0.1; // 給下面的元件一些空間，讓它們不會擠在最上面
        add(Box.createVerticalGlue(), gbc);
        gbc.weighty = 0; // 重設

        // 資訊標籤區塊
        JPanel infoPanel = new JPanel(new GridLayout(0, 1, 5, 5)); // 垂直排列，間隔5px
        infoPanel.setBorder(BorderFactory.createTitledBorder("遊戲資訊")); // 加上標題框

        currentPlayerLabel = new JLabel("輪到: ---");
        currentPlayerLabel.setHorizontalAlignment(SwingConstants.CENTER);
        infoPanel.add(currentPlayerLabel);

        statusLabel = new JLabel("狀態: 請開始新遊戲");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        infoPanel.add(statusLabel);
        
        gbc.fill = GridBagConstraints.BOTH; // 讓 infoPanel 可以填滿分配到的空間
        gbc.weighty = 0.2; // 給予一些垂直空間佔用權重
        add(infoPanel, gbc);

        setPreferredSize(new Dimension(220, 0)); // 設定控制面板的建議寬度
    }

    public void updateStatus(String message) {
        statusLabel.setText("<html><body style='width: 150px; text-align: center;'>" + message.replace("\n", "<br>") + "</body></html>");
    }

    public void updateCurrentPlayer(String playerInfo) {
        // 嘗試使用 HTML 來設定顏色 (如果 Player enum 有 getColorHex() 方法會更好)
        currentPlayerLabel.setText("<html><body style='text-align: center;'>輪到: <b>" + playerInfo + "</b></body></html>");
    }

    public void enableEndTurnButton(boolean enable) {
        endTurnButton.setEnabled(enable);
    }
    
    public void enableUndoButton(boolean enable) {
        // undoButton.setEnabled(enable); // 當悔棋功能完成時啟用
    }
}