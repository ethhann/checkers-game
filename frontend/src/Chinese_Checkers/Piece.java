// Piece.java
import java.awt.Color;
import java.awt.Graphics2D;

// Player enum 定义
enum Player {
    PURPLE, BLUE, YELLOW, GREEN, RED, ORANGE, NONE // 对应 Python 文件中的颜色字符串
}

class Piece {
    int logicalX, logicalY; // 棋子的逻辑坐标
    Color color;
    Player owner;
    boolean selected;
    int screenX, screenY; // 绘制时的屏幕坐标中心点
    static final int DIAMETER = 26; // 棋子直径 (比 BoardSpot 略小)
    static final int HIGHLIGHT_DIAMETER_BASE = DIAMETER + 8; // 基礎高亮大小

    public Piece(int logicalX, int logicalY, Color color, Player owner) {
        this.logicalX = logicalX;
        this.logicalY = logicalY;
        this.color = color;
        this.owner = owner;
        this.selected = false;
    }

    // 修改 draw 方法以接受脈衝因子
    public void draw(Graphics2D g2d, double pulseFactor) {
        if (owner == Player.NONE) return;
        if (screenX == 0 && screenY == 0 && owner != Player.NONE) {
             // System.err.println("Warning: Piece " + owner + " at ("+logicalX+","+logicalY+") has no screen position set for drawing for drawing.");
             // return; // 如果棋子尚未被放置到棋盤點上，可能 screenX/Y 會是0
        }


        if (selected) {
            g2d.setColor(new Color(0, 180, 255, 150)); // 更明顯的選中顏色 (半透明藍色)
            // 根據 pulseFactor 調整高亮大小
            int currentHighlightDiameter = (int)(HIGHLIGHT_DIAMETER_BASE * pulseFactor);
            if (currentHighlightDiameter < DIAMETER) currentHighlightDiameter = DIAMETER; // 最小不小於棋子本身

            g2d.fillOval(screenX - currentHighlightDiameter / 2,
                         screenY - currentHighlightDiameter / 2,
                         currentHighlightDiameter, currentHighlightDiameter);
        }

        g2d.setColor(color);
        g2d.fillOval(screenX - DIAMETER / 2, screenY - DIAMETER / 2, DIAMETER, DIAMETER);
        g2d.setColor(Color.BLACK); // 棋子邊框
        g2d.drawOval(screenX - DIAMETER / 2, screenY - DIAMETER / 2, DIAMETER, DIAMETER);
    }

    // 保留一個不帶 pulseFactor 的 draw 方法，用於不需要脈衝的地方 (例如移動中的棋子)
    public void draw(Graphics2D g2d) {
        draw(g2d, 1.0); // 預設 pulseFactor 為 1.0 (無脈衝)
    }


    public boolean isClicked(int mouseX, int mouseY) {
        if (owner == Player.NONE) return false;
        // 即使 screenX/Y 是 0 (例如棋子在面板初始化但未設定位置時被點擊)，也應該基於距離判斷，
        // 但通常這種情況下棋子不應該能被點擊。這裡假設 screenX/Y 已被正確設定。
        if (screenX == 0 && screenY == 0 && owner != Player.NONE) return false;
        double distance = Math.sqrt(Math.pow(mouseX - screenX, 2) + Math.pow(mouseY - screenY, 2));
        return distance <= DIAMETER / 2.0;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setScreenPos(int x, int y) {
        this.screenX = x;
        this.screenY = y;
    }

    public void setLogicalPos(int lx, int ly) {
        this.logicalX = lx;
        this.logicalY = ly;
    }

    public int getLogicalX() { return logicalX; }
    public int getLogicalY() { return logicalY; }
    public Player getOwner() { return owner; }
    public Color getColor() { return color; }
    public String getColorHex() {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }
}