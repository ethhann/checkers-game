import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.*;

public class MainFrame extends JFrame {

    private GameBoardPanel gameBoardPanel;
    private ControlPanel controlPanel;
    private boolean gameInProgress = false;

    public MainFrame() {
        setTitle("跳棋");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        setMinimumSize(new Dimension(800, 700));

        gameBoardPanel = new GameBoardPanel(this);
        add(gameBoardPanel, BorderLayout.CENTER);

        controlPanel = new ControlPanel(this);
        JPanel controlPanelWrapper = new JPanel(new BorderLayout());
        controlPanelWrapper.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));
        controlPanelWrapper.add(controlPanel, BorderLayout.CENTER);
        add(controlPanelWrapper, BorderLayout.EAST);

        createMenuBar();

        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        getControlPanel().updateStatus("歡迎來到跳棋遊戲！請點擊「新遊戲」開始。");
    }

    private void createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu gameMenu = new JMenu("遊戲 (G)");
        gameMenu.setMnemonic(KeyEvent.VK_G);

        JMenuItem newGameItem = new JMenuItem("新遊戲 (N)", KeyEvent.VK_N);
        newGameItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, ActionEvent.CTRL_MASK));
        newGameItem.addActionListener(e -> startNewGame());
        gameMenu.add(newGameItem);
        
        JMenuItem endGameItem = new JMenuItem("結束目前遊戲 (Q)");
        endGameItem.addActionListener(e -> requestEndGame());
        gameMenu.add(endGameItem);
        
        gameMenu.addSeparator();

        JMenuItem exitItem = new JMenuItem("離開 (X)", KeyEvent.VK_X);
        exitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F4, ActionEvent.ALT_MASK));
        exitItem.addActionListener(e -> System.exit(0));
        gameMenu.add(exitItem);

        menuBar.add(gameMenu);

        JMenu helpMenu = new JMenu("幫助 (H)");
        helpMenu.setMnemonic(KeyEvent.VK_H);

        JMenuItem rulesItem = new JMenuItem("遊戲規則 (R)", KeyEvent.VK_R);
        rulesItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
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
            int pieceCount = setupDialog.getPieceCount();
            
            controlPanel.updateStatus("遊戲開始！ 玩家數: " + playerCount);
            gameBoardPanel.initializeBoard(playerCount, pieceCount);
            
            Player[] activePlayers = gameBoardPanel.getActivePlayers();
            controlPanel.setupAiButtons(activePlayers);

            gameInProgress = true;
            controlPanel.enableEndGameButton(true);
        } else {
            controlPanel.updateStatus("遊戲設定已取消。請點擊「新遊戲」開始。");
            if (!gameInProgress) {
                 controlPanel.enableEndGameButton(false);
            }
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
                    "目前遊戲仍在進行中，確定要開始新遊戲嗎？\n(目前遊戲將會結束)",
                    "確認新遊戲",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (response == JOptionPane.NO_OPTION || response == JOptionPane.CLOSED_OPTION) {
                return;
            }
            performGameCleanup("準備開始新遊戲..."); 
        }
        showGameSetup();
    }
    
    public void setGameInProgress(boolean status) {
        this.gameInProgress = status;
        controlPanel.enableEndGameButton(status);
    }

    public void requestEndGame() {
        if (!gameInProgress) {
            controlPanel.updateStatus("提示：目前沒有遊戲在進行中。");
            return;
        }
        int response = JOptionPane.showConfirmDialog(this,
                "您確定要結束目前的遊戲嗎？",
                "結束遊戲",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (response == JOptionPane.YES_OPTION) {
            performGameCleanup("遊戲已由玩家手動結束。\n請點擊「新遊戲」開始。");
        }
    }
    
    private void performGameCleanup(String statusMessage) {
        gameInProgress = false;
        controlPanel.enableEndGameButton(false);
        controlPanel.clearAiButtons();
        controlPanel.updateStatus(statusMessage);
        if (gameBoardPanel != null) {
            gameBoardPanel.clearBoardDisplay();
        }
        controlPanel.updateCurrentPlayer(Player.NONE);

        // <<<< 新增：確保遊戲選單在清理後恢復啟用 >>>>
        if (getJMenuBar() != null && getJMenuBar().getMenuCount() > 0) {
            getJMenuBar().getMenu(0).setEnabled(true);
        }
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
        rulesText.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(rulesText);
        scrollPane.setPreferredSize(new Dimension(450, 400));
        rulesDialog.add(scrollPane);
        rulesDialog.pack();
        rulesDialog.setLocationRelativeTo(this);
        rulesDialog.setVisible(true);
    }

    private void showAboutDialog() {
        JOptionPane.showMessageDialog(this,
                "跳棋遊戲 (Chinese Checkers)\n版本: 1.1\n作者: 第三組",
                "關於跳棋遊戲",
                JOptionPane.INFORMATION_MESSAGE);
    }
    
    // <<<< 新增：AI 對戰的進入點方法 >>>>
    public void startAiBattle() {
        System.out.println("[Debug] AI Battle has been started by the user.");
        // 在此處您可以開始您的 AI 對戰循環。
        // 為避免凍結 GUI，複雜的遊戲循環建議在新執行緒(Thread)中執行。
        
        // 禁用「遊戲」選單，防止使用者干擾
        if (getJMenuBar() != null && getJMenuBar().getMenuCount() > 0) {
            getJMenuBar().getMenu(0).setEnabled(false);
        }
        controlPanel.updateStatus("AI 對戰中...");
    }
    // <<<< 結束新增 >>>>

    public void notifyGameOver(Player winner) {
        String gameOverMessage;
        if (winner == Player.NONE) {
            gameOverMessage = "遊戲結束！";
        } else {
            gameOverMessage = "恭喜玩家 " + winner.toString() + " 獲勝！";
        }
        
        JOptionPane.showMessageDialog(this, gameOverMessage, "遊戲結束", JOptionPane.INFORMATION_MESSAGE);
        
        int response = JOptionPane.showConfirmDialog(this,
                "遊戲已結束。要開始新的一局嗎？",
                "開始新遊戲？",
                JOptionPane.YES_NO_OPTION);

        if (response == JOptionPane.YES_OPTION) {
            startNewGame();
        } else {
            performGameCleanup(gameOverMessage + "\n請點擊「新遊戲」開始新局。");
        }
    }
}