import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

public class ControlPanel extends JPanel {

    private MainFrame mainFrame;
    private JButton newGameButton;
    private JButton endGameButton;
    private JLabel statusLabel;
    private JLabel currentPlayerLabel;

    private JPanel aiButtonPanel;
    private List<JButton> aiButtons = new ArrayList<>();
    private Map<Player, Boolean> aiLoadedStatus = new EnumMap<>(Player.class);

    private JButton startBattleButton;

    private static final Map<Player, String> playerColorHexMap = new EnumMap<>(Player.class);
    static {
        playerColorHexMap.put(Player.PURPLE, "#800080");
        playerColorHexMap.put(Player.BLUE, "#0000FF");
        playerColorHexMap.put(Player.YELLOW, "#E5B800");
        playerColorHexMap.put(Player.GREEN, "#008000");
        playerColorHexMap.put(Player.RED, "#FF0000");
        playerColorHexMap.put(Player.ORANGE, "#FFA500");
    }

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
        // newGameButton.setHorizontalAlignment(SwingConstants.LEFT); // <<<< 已移除靠左對齊
        add(newGameButton, gbc);

        endGameButton = new JButton("結束遊戲 (Q)");
        endGameButton.setMnemonic(KeyEvent.VK_Q);
        endGameButton.setPreferredSize(buttonSize);
        endGameButton.setEnabled(false);
        endGameButton.addActionListener(e -> mainFrame.requestEndGame());
        // endGameButton.setHorizontalAlignment(SwingConstants.LEFT); // <<<< 已移除靠左對齊
        add(endGameButton, gbc);

        aiButtonPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        add(aiButtonPanel, gbc);

        startBattleButton = new JButton("⚔️ 開始對戰 ⚔️");
        startBattleButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        startBattleButton.setPreferredSize(new Dimension(180, 40));
        startBattleButton.setVisible(false);
        startBattleButton.addActionListener(e -> {
            updateStatus("對戰開始！由 AI 接管。");
            startBattleButton.setEnabled(false);
            mainFrame.startAiBattle();
        });
        // startBattleButton.setHorizontalAlignment(SwingConstants.LEFT); // <<<< 已移除靠左對齊
        add(startBattleButton, gbc);

        gbc.weighty = 1.0;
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

    public void setupAiButtons(Player[] activePlayers) {
        clearAiButtons();
        if (activePlayers == null || activePlayers.length == 0) return;
        Dimension buttonSize = new Dimension(180, 35);

        for (Player player : activePlayers) {
            String hexColor = playerColorHexMap.getOrDefault(player, "#000000");
            String baseStyle = "color: " + hexColor + ";";
             if (player == Player.YELLOW) {
                baseStyle += " text-shadow: -1px -1px 0 #333, 1px -1px 0 #333, -1px 1px 0 #333, 1px 1px 0 #333;";
            }
            final String finalStyle = baseStyle;

            JButton aiButton = new JButton("<html>載入 <b style='" + finalStyle + "'>" + player.toString() + "</b> AI </html>");
            aiButton.setPreferredSize(buttonSize);
            // aiButton.setHorizontalAlignment(SwingConstants.LEFT); // <<<< 已移除靠左對齊

            aiButton.addActionListener(e -> {
                JFileChooser fileChooser = new JFileChooser();
                fileChooser.setDialogTitle("請為 " + player.toString() + " 玩家選擇 AI 演算法檔案");
                int result = fileChooser.showOpenDialog(mainFrame);
                if (result == JFileChooser.APPROVE_OPTION) {
                    File selectedFile = fileChooser.getSelectedFile();
                    updateStatus("已為 " + player.toString() + " 載入檔案:\n" + selectedFile.getName());

                    JButton clickedButton = (JButton) e.getSource();
                    clickedButton.setText("<html>✅ <b style='" + finalStyle + "'>" + player.toString() + "</b> AI 已載入</html>");
                    clickedButton.setEnabled(false);

                    aiLoadedStatus.put(player, true);

                    if (aiLoadedStatus.size() == aiButtons.size()) {
                        startBattleButton.setVisible(true);
                        startBattleButton.setEnabled(true);
                    }
                } else {
                    updateStatus(player.toString() + " 的 AI 載入已取消。");
                }
            });
            aiButtons.add(aiButton);
            aiButtonPanel.add(aiButton);
        }
        aiButtonPanel.revalidate();
        aiButtonPanel.repaint();
    }

    public void clearAiButtons() {
        for (JButton button : aiButtons) {
            aiButtonPanel.remove(button);
        }
        aiButtons.clear();
        aiLoadedStatus.clear();
        startBattleButton.setVisible(false);
        aiButtonPanel.revalidate();
        aiButtonPanel.repaint();
    }

    public void updateStatus(String message) {
        statusLabel.setText("<html><body style='width: 150px; text-align: center;'>" + message.replace("\n", "<br>") + "</body></html>");
    }

    public void updateCurrentPlayer(Player player) {
        if (player == null || player == Player.NONE) {
            currentPlayerLabel.setText("輪到: ---");
        } else {
            String hexColor = playerColorHexMap.getOrDefault(player, "#000000");
            String style = "color: " + hexColor + ";";
            if (player == Player.YELLOW) {
                style += " text-shadow: -1px -1px 0 #333, 1px -1px 0 #333, -1px 1px 0 #333, 1px 1px 0 #333;";
            }
            currentPlayerLabel.setText("<html><body style='text-align: center;'>輪到: <b style='" + style + "'>" + player.toString() + "</b></body></html>");
        }
    }

    public void enableEndGameButton(boolean enable) {
        endGameButton.setEnabled(enable);
    }
}