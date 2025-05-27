import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

public class GameBoardPanel extends JPanel {

    private static final int PREFERRED_WIDTH = 700;
    private static final int PREFERRED_HEIGHT = 600;

    private MainFrame mainFrame;
    private List<Piece> piecesList;
    private List<Piece> activePiecesList;
    private List<BoardSpot> boardSpots;
    private Player currentPlayer = Player.NONE;
    private int playerCountSetting;
    private Player[] activePlayers;

    // <<<< 移除：選取與高亮相關的變數 >>>>
    // private Piece selectedPiece = null;
    // private javax.swing.Timer pulseTimer;
    // private double currentPulseFactor = 1.0;
    // private boolean pulsingUp = true;
    // ...等相關變數都已移除

    private Piece movingPiece = null;
    private Point animationStartScreenPoint = null;
    private Point animationEndScreenPoint = null;
    private BoardSpot animationTargetSpot = null;
    private double animationProgress = 0.0;
    private javax.swing.Timer animationTimer;
    private final int ANIMATION_TOTAL_FRAMES = 15;
    private final int ANIMATION_FRAME_DELAY = 18;
    private boolean isAnimating = false;

    private static final Map<String, Color> colorNameMap = new HashMap<>();
    private static final Map<String, Player> playerEnumMap = new HashMap<>();

    static {
        colorNameMap.put("PURPLE", new Color(128, 0, 128));
        playerEnumMap.put("PURPLE", Player.PURPLE);
        colorNameMap.put("BLUE", Color.BLUE);
        playerEnumMap.put("BLUE", Player.BLUE);
        colorNameMap.put("YELLOW", Color.YELLOW);
        playerEnumMap.put("YELLOW", Player.YELLOW);
        colorNameMap.put("GREEN", Color.GREEN);
        playerEnumMap.put("GREEN", Player.GREEN);
        colorNameMap.put("RED", Color.RED);
        playerEnumMap.put("RED", Player.RED);
        colorNameMap.put("ORANGE", Color.ORANGE);
        playerEnumMap.put("ORANGE", Player.ORANGE);
    }

    class BoardSpot {
        int logicalX, logicalY;
        int screenX, screenY;
        static final int DIAMETER = 30;
        Piece occupyingPiece = null;
        boolean isActualBoardSpot = false;

        public BoardSpot(int logicalX, int logicalY, int screenX, int screenY, boolean isActual) {
            this.logicalX = logicalX;
            this.logicalY = logicalY;
            this.screenX = screenX;
            this.screenY = screenY;
            this.isActualBoardSpot = isActual;
        }

        public void draw(Graphics2D g2d) {
            if (!isActualBoardSpot) return;
            if (occupyingPiece == null) {
                g2d.setColor(new Color(200,200,200));
                g2d.fillOval(screenX - DIAMETER / 2, screenY - DIAMETER / 2, DIAMETER, DIAMETER);
                g2d.setColor(Color.DARK_GRAY);
                g2d.drawOval(screenX - DIAMETER / 2, screenY - DIAMETER / 2, DIAMETER, DIAMETER);
            }
        }
        public boolean isClicked(int mouseX, int mouseY) {
            if (!isActualBoardSpot) return false;
            double distance = Math.sqrt(Math.pow(mouseX - screenX, 2) + Math.pow(mouseY - screenY, 2));
            return distance <= DIAMETER / 2.0;
        }
        public boolean isOccupied() { return occupyingPiece != null; }
        public void setOccupyingPiece(Piece piece) {
            this.occupyingPiece = piece;
            if (piece != null) {
                piece.setScreenPos(this.screenX, this.screenY);
                piece.setLogicalPos(this.logicalX, this.logicalY);
            }
        }
        public Piece getOccupyingPiece() { return occupyingPiece; }
    }

    public GameBoardPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setPreferredSize(new Dimension(PREFERRED_WIDTH, PREFERRED_HEIGHT));
        setBackground(new Color(240, 240, 240));
        setBorder(BorderFactory.createEtchedBorder());

        piecesList = new ArrayList<>();
        activePiecesList = new ArrayList<>();
        boardSpots = new ArrayList<>();

        loadBoardDataFromFile("座標資料.txt");

        addComponentListener(new ComponentAdapter() {
            private boolean initialUpdateDone = false;
            @Override
            public void componentResized(ComponentEvent e) {
                updateBoardSpotsScreenCoordinates();
                initialUpdateDone = true;
            }

            @Override
            public void componentShown(ComponentEvent e) {
                if (!initialUpdateDone) {
                    updateBoardSpotsScreenCoordinates();
                    initialUpdateDone = true;
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isAnimating) return;
                handleMouseClick(e.getX(), e.getY());
            }
        });

        // <<<< 移除：高亮閃爍的計時器已被移除 >>>>
        // pulseTimer = new Timer(...)
    }
    
    public Player[] getActivePlayers() {
        return activePlayers;
    }

    private void updateBoardSpotsScreenCoordinates() {
        if (boardSpots == null || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        for (BoardSpot spot : boardSpots) {
            Point p = convertLogicalToScreen(spot.logicalX, spot.logicalY);
            spot.screenX = p.x;
            spot.screenY = p.y;
            if (spot.occupyingPiece != null && spot.occupyingPiece != movingPiece) {
                spot.occupyingPiece.setScreenPos(spot.screenX, spot.screenY);
            }
        }
        repaint();
    }

    private Point convertLogicalToScreen(int logicalX, int logicalY) {
        final int HEX_SIZE = 23;
        final int PANEL_WIDTH = getWidth();
        final int PANEL_HEIGHT = getHeight();
        final int OFFSET_X = PANEL_WIDTH / 2;
        final int OFFSET_Y = PANEL_HEIGHT / 2 + 20;

        int screenX = OFFSET_X + (int) (HEX_SIZE * (Math.sqrt(3) * logicalX + Math.sqrt(3) / 2 * logicalY));
        int screenY = OFFSET_Y - (int) (HEX_SIZE * (3.0 / 2.0 * logicalY));
        return new Point(screenX, screenY);
    }

    private void loadBoardDataFromFile(String resourcePath) {
        piecesList.clear();
        boardSpots.clear();

        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath);
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            if (is == null) {
                System.err.println("Error: Cannot find the board data file in classpath: " + resourcePath);
                if (mainFrame != null && mainFrame.getControlPanel() != null) {
                     mainFrame.getControlPanel().updateStatus("錯誤：找不到棋盤資料檔案！");
                }
                return;
            }
            String line;
            boolean dataSectionStarted = false;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("data = [") || line.startsWith("[") && !dataSectionStarted) {
                    dataSectionStarted = true;
                    if (line.startsWith("data = [") ) line = line.substring("data = [".length());
                    else if (line.startsWith("[")) line = line.substring(1);
                    if (line.endsWith("]")) line = line.substring(0, line.length() -1);
                    if (line.isEmpty()) continue;
                }
                if (!dataSectionStarted || line.equals("]") || line.isEmpty()) {
                    if (line.equals("]")) dataSectionStarted = false;
                    continue;
                }
                if (line.endsWith(",")) line = line.substring(0, line.length() - 1);
                if (line.startsWith("(") && line.endsWith(")")) line = line.substring(1, line.length() - 1);

                String[] parts = line.split(",");
                if (parts.length == 3) {
                    try {
                        int logicalX = Integer.parseInt(parts[0].trim());
                        int logicalY = Integer.parseInt(parts[1].trim());
                        String colorString = parts[2].trim().replace("\"", "");
                        Point initialScreenPos = convertLogicalToScreen(logicalX, logicalY);
                        BoardSpot spot = new BoardSpot(logicalX, logicalY, initialScreenPos.x, initialScreenPos.y, true);
                        boardSpots.add(spot);

                        Player owner = playerEnumMap.getOrDefault(colorString.toUpperCase(), Player.NONE);
                        Color pieceColor = colorNameMap.get(colorString.toUpperCase());

                        if (owner != Player.NONE && pieceColor != null) {
                            Piece piece = new Piece(logicalX, logicalY, pieceColor, owner);
                            piecesList.add(piece);
                        }
                    } catch (NumberFormatException e) { System.err.println("Skipping malformed coordinate data: " + line + " -> " + e.getMessage()); }
                } else { System.err.println("Skipping line due to incorrect number of parts: " + line); }
            }
        } catch (IOException | NullPointerException e) {
            System.err.println("Error reading board data from resource: " + resourcePath); e.printStackTrace();
            if (mainFrame != null && mainFrame.getControlPanel() != null) { mainFrame.getControlPanel().updateStatus("錯誤：讀取棋盤資料失敗！");}
        }
    }

    public void initializeBoard(int playerCount, int numberOfPiecesPerPlayer) {
        this.playerCountSetting = playerCount;
        if (isAnimating && animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        activePiecesList.clear();
        // <<<< 移除：不再需要處理 selectedPiece
        isAnimating = false;
        movingPiece = null;

        for (BoardSpot spot : boardSpots) {
            spot.setOccupyingPiece(null);
        }

        List<Player> currentActivePlayersList = new ArrayList<>();
        switch (playerCountSetting) {
            case 2:
                currentActivePlayersList.add(Player.GREEN);
                currentActivePlayersList.add(Player.PURPLE);
                break;
            case 3:
                currentActivePlayersList.add(Player.YELLOW);
                currentActivePlayersList.add(Player.BLUE);
                currentActivePlayersList.add(Player.PURPLE);
                break;
            case 4:
                currentActivePlayersList.add(Player.BLUE);
                currentActivePlayersList.add(Player.RED);
                currentActivePlayersList.add(Player.YELLOW);
                currentActivePlayersList.add(Player.ORANGE);
                break;
            case 6:
                currentActivePlayersList.add(Player.GREEN);
                currentActivePlayersList.add(Player.YELLOW);
                currentActivePlayersList.add(Player.ORANGE);
                currentActivePlayersList.add(Player.RED);
                currentActivePlayersList.add(Player.BLUE);
                currentActivePlayersList.add(Player.PURPLE);
                break;
            default:
                activePlayers = new Player[0];
                currentPlayer = Player.NONE;
                updatePlayerTurnInControlPanel();
                repaint();
                return;
        }
        activePlayers = currentActivePlayersList.toArray(new Player[0]);

        Map<Player, Integer> piecesAddedCountMap = new HashMap<>();
        for(Player p : activePlayers) {
            piecesAddedCountMap.put(p, 0);
        }

        for (Piece pieceFromFile : piecesList) {
            Player pieceOwner = pieceFromFile.getOwner();
            boolean isOwnerActivePlayer = false;
            for (Player activeP : activePlayers) {
                if (pieceOwner == activeP) {
                    isOwnerActivePlayer = true;
                    break;
                }
            }
            if (isOwnerActivePlayer) {
                if (piecesAddedCountMap.get(pieceOwner) < numberOfPiecesPerPlayer) {
                    activePiecesList.add(pieceFromFile);
                    for (BoardSpot spot : boardSpots) {
                        if (spot.logicalX == pieceFromFile.getLogicalX() && spot.logicalY == pieceFromFile.getLogicalY()) {
                            spot.setOccupyingPiece(pieceFromFile);
                            break;
                        }
                    }
                    piecesAddedCountMap.put(pieceOwner, piecesAddedCountMap.get(pieceOwner) + 1);
                }
            }
        }

        if (activePlayers.length > 0) {
            currentPlayer = activePlayers[0];
        } else {
            currentPlayer = Player.NONE;
        }
        updatePlayerTurnInControlPanel();
        repaint();
    }

    public void clearBoardDisplay() {
        if (isAnimating && animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        isAnimating = false;
        movingPiece = null;
        activePiecesList.clear();
        // <<<< 移除：不再需要處理 selectedPiece
        currentPlayer = Player.NONE;
        for (BoardSpot spot : boardSpots) {
            spot.setOccupyingPiece(null);
        }
        activePlayers = new Player[0];
        updatePlayerTurnInControlPanel();
        repaint();
    }
    
    private void startPieceMoveAnimation(Piece pieceToMove, BoardSpot fromSpot, BoardSpot targetSpotToAnimateTo) {
        if (isAnimating) return;

        isAnimating = true;
        movingPiece = pieceToMove;
        // <<<< 移除：不再需要處理 selectedPiece

        animationStartScreenPoint = new Point(fromSpot.screenX, fromSpot.screenY);
        animationEndScreenPoint = new Point(targetSpotToAnimateTo.screenX, targetSpotToAnimateTo.screenY);
        this.animationTargetSpot = targetSpotToAnimateTo;
        animationProgress = 0.0;

        fromSpot.setOccupyingPiece(null);

        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }

        animationTimer = new javax.swing.Timer(ANIMATION_FRAME_DELAY, e -> {
            animationProgress += 1.0 / ANIMATION_TOTAL_FRAMES;
            if (animationProgress >= 1.0) {
                animationProgress = 1.0;
                ((javax.swing.Timer)e.getSource()).stop();
                movingPiece.setScreenPos(animationEndScreenPoint.x, animationEndScreenPoint.y);
                this.animationTargetSpot.setOccupyingPiece(movingPiece);
                if (mainFrame.getControlPanel() != null) {
                    mainFrame.getControlPanel().updateStatus(currentPlayer + " 移動棋子到 (" + this.animationTargetSpot.logicalX + "," + this.animationTargetSpot.logicalY + ")");
                }
                movingPiece = null;
                isAnimating = false;
                if (checkWinCondition(currentPlayer)) {
                    this.mainFrame.notifyGameOver(currentPlayer);
                } else {
                    switchPlayer();
                }
            } else {
                int currentX = (int) (animationStartScreenPoint.x + (animationEndScreenPoint.x - animationStartScreenPoint.x) * animationProgress);
                int currentY = (int) (animationStartScreenPoint.y + (animationEndScreenPoint.y - animationStartScreenPoint.y) * animationProgress);
                movingPiece.setScreenPos(currentX, currentY);
            }
            repaint();
        });
        animationTimer.start();
    }

    // <<<< 修改：停用滑鼠點擊功能 >>>>
    private void handleMouseClick(int x, int y) {
        // 因為選取功能已完全停用，所以這個方法可以留空，或只顯示提示訊息。
        if (mainFrame.getControlPanel() != null && (currentPlayer != Player.NONE)) {
            mainFrame.getControlPanel().updateStatus("手動選取功能已停用。\n請由 AI 控制棋局。");
        }
        return;
    }

    private boolean isValidMove(Piece piece, BoardSpot from, BoardSpot to) {
        return true;
    }

    public void requestEndTurn() {
        if (isAnimating) {
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：請等待棋子移動完成。");
            return;
        }
        if (currentPlayer == Player.NONE || activePlayers == null || activePlayers.length == 0) {
             if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：遊戲尚未開始或已結束。");
            return;
        }
        // <<<< 移除：不再需要處理 selectedPiece
        if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus(currentPlayer + " 選擇結束回合（未移動）。");
        switchPlayer();
    }

    private BoardSpot findSpotForPiece(Piece piece) {
        if (piece == null) return null;
        for (BoardSpot spot : boardSpots) {
            if (spot.getOccupyingPiece() == piece) {
                return spot;
            }
        }
        return null;
    }

    private boolean checkWinCondition(Player player) {
        return false;
    }

    private void switchPlayer() {
        // <<<< 移除：不再需要處理 selectedPiece

        if (activePlayers == null || activePlayers.length == 0) {
            currentPlayer = Player.NONE;
        } else {
            int currentIdx = -1;
            for (int i = 0; i < activePlayers.length; i++) {
                if (activePlayers[i] == currentPlayer) {
                    currentIdx = i;
                    break;
                }
            }
            if (currentIdx != -1) {
                int nextIdx = (currentIdx + 1) % activePlayers.length;
                currentPlayer = activePlayers[nextIdx];
            } else if (activePlayers.length > 0) {
                currentPlayer = activePlayers[0];
            } else {
                currentPlayer = Player.NONE;
            }
        }
        updatePlayerTurnInControlPanel();
        if (currentPlayer != Player.NONE && mainFrame.getControlPanel() != null) {
             mainFrame.getControlPanel().updateStatus(currentPlayer.toString() + " 的回合。");
        } else if (currentPlayer == Player.NONE && mainFrame.getControlPanel() != null) {
            mainFrame.getControlPanel().updateStatus("遊戲結束或等待開始。");
        }
        repaint();
    }

    private void updatePlayerTurnInControlPanel() {
        if (mainFrame != null && mainFrame.getControlPanel() != null) {
            mainFrame.getControlPanel().updateCurrentPlayer(currentPlayer);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        for (BoardSpot spot : boardSpots) {
            spot.draw(g2d);
        }

        // <<<< 修改：簡化繪圖邏輯 >>>>
        for (Piece piece : activePiecesList) {
            if (piece != movingPiece) {
                // 直接繪製，不再需要判斷是否被選中
                piece.draw(g2d);
            }
        }

        if (movingPiece != null) {
            movingPiece.draw(g2d);
        }
    }
}