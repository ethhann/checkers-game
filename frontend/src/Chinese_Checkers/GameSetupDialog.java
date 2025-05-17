// GameSetupDialog.java
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class GameSetupDialog extends JDialog {
    private JComboBox<Integer> playerCountComboBox;
    // private JComboBox<Integer> pieceCountComboBox; // REMOVED: 棋子數量選擇
    private JButton okButton;
    private JButton cancelButton;
    private boolean setupDone = false;
    private static final int FIXED_PIECE_COUNT = 10; // 固定棋子數量

    public GameSetupDialog(Frame owner) {
        super(owner, "遊戲設定", true);
        // 將佈局從 3x2 改為 2x2，因為少了一行
        setLayout(new GridLayout(2, 2, 10, 10)); // MODIFIED: Layout rows

        // 玩家人數選擇 (參考您的規則 2-6人)
        add(new JLabel("選擇玩家人數:"));
        Integer[] playerCounts = {2, 3, 4, 6}; // 規則中不建議5人局
        playerCountComboBox = new JComboBox<>(playerCounts);
        add(playerCountComboBox);

        // REMOVED: 棋子數量選擇的 JLabel 和 JComboBox
        // add(new JLabel("選擇棋子數量:"));
        // Integer[] pieceCounts = {10, 15};
        // pieceCountComboBox = new JComboBox<>(pieceCounts);
        // add(pieceCountComboBox);
        // playerCountComboBox.addActionListener(e -> updatePieceCountOptions());
        // updatePieceCountOptions(); // 初始更新也不再需要

        okButton = new JButton("確定");
        okButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setupDone = true;
                setVisible(false);
            }
        });

        cancelButton = new JButton("取消");
        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setupDone = false;
                setVisible(false);
            }
        });

        add(okButton);
        add(cancelButton);

        pack();
        setLocationRelativeTo(owner);
    }

    // REMOVED: updatePieceCountOptions() 方法不再需要
    /*
    private void updatePieceCountOptions() {
        int selectedPlayerCount = (Integer) playerCountComboBox.getSelectedItem();
        if (selectedPlayerCount == 4 || selectedPlayerCount == 6) {
            pieceCountComboBox.setSelectedItem(10);
            pieceCountComboBox.setEnabled(false);
        } else {
            pieceCountComboBox.setEnabled(true);
        }
    }
    */

    public boolean isGameSetupDone() {
        return setupDone;
    }

    public int getPlayerCount() {
        if (playerCountComboBox.getSelectedItem() != null) {
            return (Integer) playerCountComboBox.getSelectedItem();
        }
        return 2; // 預設返回2位玩家，如果沒有選擇
    }

    public int getPieceCount() {
        return FIXED_PIECE_COUNT; // MODIFIED: 固定返回10
    }
}