import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.*;

public class ControlPanel extends JPanel {

    private MainFrame mainFrame;
    private JButton newGameButton;
    private JButton endGameButton; // <<<< 新增：結束遊戲按鈕宣告
    private JButton rulesButton;
    private JButton endTurnButton;
    private JButton undoButton;
    private JLabel statusLabel;
    private JLabel currentPlayerLabel;

    public ControlPanel(MainFrame frame) {
        this.mainFrame = frame;
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        Dimension buttonSize = new Dimension(180, 30);

        newGameButton = new JButton("新遊戲 (N)");
        newGameButton.setMnemonic(KeyEvent.VK_N);
        newGameButton.setPreferredSize(buttonSize);
        newGameButton.addActionListener(e -> mainFrame.startNewGame());
        add(newGameButton, gbc);

        // <<<< 新增：結束遊戲按鈕初始化與加入
        endGameButton = new JButton("結束遊戲 (Q)");
        endGameButton.setMnemonic(KeyEvent.VK_Q); // 您可以選擇一個適合的助記符，例如Q
        endGameButton.setPreferredSize(buttonSize);
        endGameButton.setEnabled(false); // 初始為禁用
        endGameButton.addActionListener(e -> mainFrame.requestEndGame());
        add(endGameButton, gbc);
        // <<<< 結束新增

        rulesButton = new JButton("遊戲規則 (R)");
        rulesButton.setMnemonic(KeyEvent.VK_R);
        rulesButton.setPreferredSize(buttonSize);
        rulesButton.addActionListener(e -> mainFrame.showRules());
        add(rulesButton, gbc);

        endTurnButton = new JButton("Pass (P)");
        endTurnButton.setMnemonic(KeyEvent.VK_P);
        endTurnButton.setPreferredSize(buttonSize);
        endTurnButton.setEnabled(false);
        endTurnButton.addActionListener(e -> {
            mainFrame.getGameBoardPanel().requestEndTurn();
        });
        add(endTurnButton, gbc);
        
        /* 
        undoButton = new JButton("悔棋 (U) - 待實作");
        undoButton.setMnemonic(KeyEvent.VK_U);
        undoButton.setPreferredSize(buttonSize);
        undoButton.setEnabled(false); 
        undoButton.setToolTipText("此功能將允許您撤銷上一步移動 (尚未完成)。");
        undoButton.addActionListener(e -> {
             updateStatus("提示：悔棋功能正在開發中。");
        });
        add(undoButton, gbc);
        */

        gbc.weighty = 0.1;
        add(Box.createVerticalGlue(), gbc);
        gbc.weighty = 0;

        JPanel infoPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        infoPanel.setBorder(BorderFactory.createTitledBorder("遊戲資訊"));

        currentPlayerLabel = new JLabel("輪到: ---");
        currentPlayerLabel.setHorizontalAlignment(SwingConstants.CENTER);
        infoPanel.add(currentPlayerLabel);

        statusLabel = new JLabel("狀態: 請開始新遊戲");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        infoPanel.add(statusLabel);
        
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 0.2;
        add(infoPanel, gbc);

        setPreferredSize(new Dimension(220, 0));
    }

    public void updateStatus(String message) {
        statusLabel.setText("<html><body style='width: 150px; text-align: center;'>" + message.replace("\n", "<br>") + "</body></html>");
    }

    public void updateCurrentPlayer(String playerInfo) {
        currentPlayerLabel.setText("<html><body style='text-align: center;'>輪到: <b>" + playerInfo + "</b></body></html>");
    }

    public void enableEndTurnButton(boolean enable) {
        endTurnButton.setEnabled(enable);
    }
    
    // <<<< 新增：控制結束遊戲按鈕啟用狀態的方法
    public void enableEndGameButton(boolean enable) {
        endGameButton.setEnabled(enable);
    }
    // <<<< 結束新增
    
    /*
    public void enableUndoButton(boolean enable) {
        // undoButton.setEnabled(enable); // 當悔棋功能完成時啟用
    }
    */
}