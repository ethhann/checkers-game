// MainFrame.java
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.*;

public class MainFrame extends JFrame {

    private GameBoardPanel gameBoardPanel;
    private ControlPanel controlPanel;
    private boolean gameInProgress = false; // 追蹤遊戲是否正在進行

    public MainFrame() {
        setTitle("跳棋遊戲 (Chinese Checkers)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10)); // 加入元件間的間隔

        // 設定最小視窗大小
        setMinimumSize(new Dimension(800, 700));


        gameBoardPanel = new GameBoardPanel(this); // 將 MainFrame 實例傳遞過去
        add(gameBoardPanel, BorderLayout.CENTER);

        controlPanel = new ControlPanel(this);
        // 為 ControlPanel 加入一些邊距
        JPanel controlPanelWrapper = new JPanel(new BorderLayout());
        controlPanelWrapper.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10)); // 上、左、下、右 的邊距
        controlPanelWrapper.add(controlPanel, BorderLayout.CENTER);
        add(controlPanelWrapper, BorderLayout.EAST);

        createMenuBar();

        pack();
        setLocationRelativeTo(null); // 視窗置中
        setVisible(true);

        // 初始時不自動開始遊戲，讓使用者透過選單或按鈕啟動
        // showGameSetup();
        getControlPanel().updateStatus("歡迎來到跳棋遊戲！請點擊「新遊戲」開始。");
    }

    private void createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        // 遊戲選單
        JMenu gameMenu = new JMenu("遊戲 (G)");
        gameMenu.setMnemonic(KeyEvent.VK_G);

        JMenuItem newGameItem = new JMenuItem("新遊戲 (N)", KeyEvent.VK_N);
        newGameItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, ActionEvent.CTRL_MASK));
        newGameItem.addActionListener(e -> startNewGame());
        gameMenu.add(newGameItem);

        gameMenu.addSeparator();

        JMenuItem exitItem = new JMenuItem("離開 (X)", KeyEvent.VK_X);
        exitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F4, ActionEvent.ALT_MASK)); // Alt+F4 通常由作業系統處理，但可作為提示
        exitItem.addActionListener(e -> System.exit(0));
        gameMenu.add(exitItem);

        menuBar.add(gameMenu);

        // 幫助選單
        JMenu helpMenu = new JMenu("幫助 (H)");
        helpMenu.setMnemonic(KeyEvent.VK_H);

        JMenuItem rulesItem = new JMenuItem("遊戲規則 (R)", KeyEvent.VK_R);
        rulesItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0)); // F1 快捷鍵
        rulesItem.addActionListener(e -> showRules());
        helpMenu.add(rulesItem);

        JMenuItem aboutItem = new JMenuItem("關於 (A)", KeyEvent.VK_A);
        aboutItem.addActionListener(e -> showAboutDialog());
        helpMenu.add(aboutItem);

        menuBar.add(helpMenu);

        setJMenuBar(menuBar);
    }

    public void showGameSetup() {
        GameSetupDialog setupDialog = new GameSetupDialog(this);
        setupDialog.setVisible(true);

        if (setupDialog.isGameSetupDone()) {
            int playerCount = setupDialog.getPlayerCount();
            int pieceCount = setupDialog.getPieceCount(); // 這將固定為10
            
            controlPanel.updateStatus("遊戲開始！ 玩家數: " + playerCount);
            gameBoardPanel.initializeBoard(playerCount, pieceCount);
            gameInProgress = true;
            controlPanel.enableEndTurnButton(true); // 假設遊戲開始後可以結束回合
        } else {
            controlPanel.updateStatus("遊戲設定已取消。請點擊「新遊戲」開始。");
            gameInProgress = false;
        }
    }

    public GameBoardPanel getGameBoardPanel() {
        return gameBoardPanel;
    }

    public ControlPanel getControlPanel() {
        return controlPanel;
    }

    public void startNewGame() {
        if (gameInProgress) {
            int response = JOptionPane.showConfirmDialog(this,
                    "目前遊戲仍在進行中，確定要開始新遊戲嗎？",
                    "確認新遊戲",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (response == JOptionPane.NO_OPTION || response == JOptionPane.CLOSED_OPTION) {
                return;
            }
        }
        showGameSetup();
    }
    
    public void setGameInProgress(boolean status) {
        this.gameInProgress = status;
    }

    public void showRules() {
        JDialog rulesDialog = new JDialog(this, "遊戲規則", true);
        JTextArea rulesText = new JTextArea(
                "跳棋遊戲規則 (Chinese Checkers Rules)\n\n" +
                "棋子數量：固定為10顆。\n\n" +
                "1. 遊戲目標：\n" +
                "   將己方所有棋子移動到對面目標營區。\n\n" +
                "2. 玩家人數：\n" +
                "   可供 2、3、4、或 6 位玩家進行遊戲。\n\n" +
                "3. 棋子移動：\n" +
                "   - 單步移動：可將任一棋子移動到相鄰的空棋盤點。\n" +
                "   - 跳躍：可跳過任何一方的單個棋子（己方或對方），到達該棋子後方緊鄰的空點。棋子不能停在已被佔據的點。\n" +
                "   - 連續跳躍：如果跳躍後的位置，仍可繼續進行跳躍，則可選擇連續跳躍。一次移動中可進行多次連續跳躍。\n" +
                "   - 棋子一旦進入目標營區，就不能再移出該營區。\n" +
                "   - 如果目標營區中的某個點被非該營區的棋子佔據，玩家仍需將自己的棋子移入營區的其他空點。\n\n" +
                "4. 輪流：\n" +
                "   玩家輪流移動棋子。每次輪到一位玩家時，該玩家只能移動一顆棋子（可進行單步移動或一次或多次連續跳躍）。\n\n" +
                "5. 勝利條件：\n" +
                "   最先將己方所有棋子（10顆）全部移入對面目標營區的玩家獲勝。\n\n" +
                "祝您遊戲愉快！"
        );
        rulesText.setEditable(false);
        rulesText.setLineWrap(true);
        rulesText.setWrapStyleWord(true);
        rulesText.setMargin(new Insets(10, 10, 10, 10)); // 加入邊距

        JScrollPane scrollPane = new JScrollPane(rulesText);
        scrollPane.setPreferredSize(new Dimension(450, 400)); // 調整大小
        rulesDialog.add(scrollPane);
        rulesDialog.pack(); // 自動調整大小
        rulesDialog.setLocationRelativeTo(this);
        rulesDialog.setVisible(true);
    }

    private void showAboutDialog() {
        JOptionPane.showMessageDialog(this,
                "跳棋遊戲 (Chinese Checkers)\n版本: 1.1\n作者: AI 小幫手 (基於使用者提供之程式碼修改)",
                "關於跳棋遊戲",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // 通知遊戲結束的方法，可以從 GameBoardPanel 呼叫
    public void notifyGameOver(Player winner) {
        gameInProgress = false;
        controlPanel.enableEndTurnButton(false);
        String message;
        if (winner == Player.NONE) { // 可能平局或遊戲提前結束
            message = "遊戲結束！";
        } else {
            message = "恭喜玩家 " + winner.toString() + " 獲勝！";
        }
        controlPanel.updateStatus(message);
        JOptionPane.showMessageDialog(this, message, "遊戲結束", JOptionPane.INFORMATION_MESSAGE);
        // 可以在此詢問是否開始新遊戲
         int response = JOptionPane.showConfirmDialog(this,
                "遊戲已結束。要開始新的一局嗎？",
                "開始新遊戲？",
                JOptionPane.YES_NO_OPTION);
        if (response == JOptionPane.YES_OPTION) {
            startNewGame();
        }
    }
}