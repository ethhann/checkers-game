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
import java.util.Arrays;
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
    private Piece selectedPiece = null;
    private Player currentPlayer = Player.NONE;
    private int playerCountSetting;
    private Player[] activePlayers;

    private javax.swing.Timer pulseTimer;
    private double currentPulseFactor = 1.0;
    private boolean pulsingUp = true;
    private final int PULSE_DELAY = 80;
    private final double PULSE_STEP = 0.08;
    private final double PULSE_MAX = 1.25;
    private final double PULSE_MIN = 0.75;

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
        int screenX, screenY; // 這些將被快取
        static final int DIAMETER = 30;
        Piece occupyingPiece = null;
        boolean isActualBoardSpot = false;

        public BoardSpot(int logicalX, int logicalY, int screenX, int screenY, boolean isActual) {
            this.logicalX = logicalX;
            this.logicalY = logicalY;
            // 初始 screenX, screenY 可能基於 PREFERRED_WIDTH/HEIGHT 或 0
            // 會在 updateBoardSpotsScreenCoordinates 中被正確設定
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
            // screenX 和 screenY 現在應該是已經計算好的快取值
            double distance = Math.sqrt(Math.pow(mouseX - screenX, 2) + Math.pow(mouseY - screenY, 2));
            return distance <= DIAMETER / 2.0;
        }
        public boolean isOccupied() { return occupyingPiece != null; }
        public void setOccupyingPiece(Piece piece) {
            this.occupyingPiece = piece;
            if (piece != null) {
                // 當棋子放到棋盤點上時，使用棋盤點的 (已快取的) 螢幕座標設定棋子位置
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

        loadBoardDataFromFile("座標資料.txt"); // 載入邏輯座標和初始(可能不準確的)螢幕座標

        // <<<< 新增：ComponentListener 用於監聽面板大小變化 >>>>
        addComponentListener(new ComponentAdapter() {
            private boolean initialUpdateDone = false;
            @Override
            public void componentResized(ComponentEvent e) {
                System.out.println("[Debug] GameBoardPanel resized.");
                updateBoardSpotsScreenCoordinates();
                initialUpdateDone = true; // 如果因 resize 更新了，也算初始更新完成
            }

            @Override
            public void componentShown(ComponentEvent e) {
                // 當面板首次顯示時，其大小通常已確定，此時更新一次座標
                // 避免在 resize 之前就呼叫，或者重複呼叫
                if (!initialUpdateDone) {
                    System.out.println("[Debug] GameBoardPanel shown for the first time (or not yet updated via resize).");
                    updateBoardSpotsScreenCoordinates();
                    initialUpdateDone = true;
                }
            }
        });
        // <<<< 結束新增 >>>>

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isAnimating) return;
                handleMouseClick(e.getX(), e.getY());
            }
        });

        pulseTimer = new Timer(PULSE_DELAY, e -> {
            if (pulsingUp) {
                currentPulseFactor += PULSE_STEP;
                if (currentPulseFactor >= PULSE_MAX) {
                    currentPulseFactor = PULSE_MAX;
                    pulsingUp = false;
                }
            } else {
                currentPulseFactor -= PULSE_STEP;
                if (currentPulseFactor <= PULSE_MIN) {
                    currentPulseFactor = PULSE_MIN;
                    pulsingUp = true;
                }
            }
            if (selectedPiece != null) {
                repaint();
            }
        });
        pulseTimer.start();
    }

    // <<<< 新增：方法用於計算並快取所有棋盤點的螢幕座標 >>>>
    private void updateBoardSpotsScreenCoordinates() {
        if (boardSpots == null || getWidth() <= 0 || getHeight() <= 0) {
            // 如果 boardSpots 未載入或面板大小無效，則不進行更新
            System.out.println("[Debug] updateBoardSpotsScreenCoordinates skipped: spots not loaded or panel size invalid.");
            return;
        }
        System.out.println("[Debug] Updating board spot screen coordinates. Panel size: " + getWidth() + "x" + getHeight());
        for (BoardSpot spot : boardSpots) {
            Point p = convertLogicalToScreen(spot.logicalX, spot.logicalY);
            spot.screenX = p.x;
            spot.screenY = p.y;
            // 如果該點上有棋子且棋子不在動畫中，也更新棋子的螢幕位置以同步
            if (spot.occupyingPiece != null && spot.occupyingPiece != movingPiece) {
                spot.occupyingPiece.setScreenPos(spot.screenX, spot.screenY);
            }
        }
        repaint(); // 更新座標後，重繪棋盤
    }
    // <<<< 結束新增 >>>>

    private Point convertLogicalToScreen(int logicalX, int logicalY) {
        final int HEX_SIZE = 23;
        // 現在總是使用 getWidth() 和 getHeight()，因為 updateBoardSpotsScreenCoordinates
        // 會在面板有有效大小後才被呼叫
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
            // ... (檔案讀取邏輯不變) ...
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
                        // 初始 screenPos 可能不準確，依賴後續 updateBoardSpotsScreenCoordinates
                        Point initialScreenPos = convertLogicalToScreen(logicalX, logicalY); // May use PREFERRED_WIDTH if getWidth is 0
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

    // <<<< 修改：repaint 方法 >>>>
    // 現在 repaint 僅觸發重繪，不重新計算棋盤點座標
    @Override
    public void repaint() {
        super.repaint();
    }
    // <<<< 結束修改 >>>>

    public void initializeBoard(int playerCount, int numberOfPiecesPerPlayer) {
        this.playerCountSetting = playerCount;
        System.out.println("GameBoardPanel: Initializing for " + playerCountSetting + " players, each with " + numberOfPiecesPerPlayer + " pieces.");

        // 確保 updateBoardSpotsScreenCoordinates 已經執行過至少一次，
        // 使得 boardSpots 的 screenX/Y 是基於當前實際面板大小的。
        // ComponentListener 中的 componentShown 和 componentResized 應該會處理這個。
        // 如果在 initializeBoard 時面板大小為0，convertLogicalToScreen 可能會用預設大小，
        // 然後 componentShown/Resized 會修正它。

        if (isAnimating && animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        activePiecesList.clear();
        if (selectedPiece != null) {
            selectedPiece.setSelected(false);
            selectedPiece = null;
        }
        isAnimating = false;
        movingPiece = null;

        for (BoardSpot spot : boardSpots) {
            spot.setOccupyingPiece(null); // 這會清除棋子，並將棋子的 screenPos 設為0 (如果piece為null)
        }

        List<Player> currentActivePlayersList = new ArrayList<>();
        // ... (玩家設定邏輯不變) ...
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
                System.err.println("Unsupported player count: " + playerCountSetting);
                if (mainFrame.getControlPanel() != null) {
                    mainFrame.getControlPanel().updateStatus("錯誤：不支援的玩家人數 " + playerCountSetting);
                }
                activePlayers = new Player[0];
                currentPlayer = Player.NONE;
                updatePlayerTurnInControlPanel();
                super.repaint(); // 這裡的 super.repaint() 就好
                return;
        }
        activePlayers = currentActivePlayersList.toArray(new Player[0]);
        System.out.println("[Debug] initializeBoard - Active players set to: " + Arrays.toString(activePlayers));


        Map<Player, Integer> piecesAddedCountMap = new HashMap<>();
        for(Player p : activePlayers) {
            piecesAddedCountMap.put(p, 0);
        }

        for (Piece pieceFromFile : piecesList) { // 使用不同的變數名以避免與成員變數 piece 混淆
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
                    // 為遊戲創建新的棋子實例，或重用 pieceFromFile (取決於設計)
                    // 假設我們重用，但要確保其狀態被正確重設
                    activePiecesList.add(pieceFromFile);

                    for (BoardSpot spot : boardSpots) {
                        if (spot.logicalX == pieceFromFile.getLogicalX() && spot.logicalY == pieceFromFile.getLogicalY()) {
                            spot.setOccupyingPiece(pieceFromFile); // 這會使用 spot 快取的 screenX/Y 更新 piece 的 screenPos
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
        System.out.println("[Debug] initializeBoard - Current player set to: " + currentPlayer);

        updatePlayerTurnInControlPanel();
        repaint(); // 觸發重繪，使用已快取的棋盤點座標和新設定的棋子
    }

    public void clearBoardDisplay() {
        // ... (此方法內容不變，但 repaint() 的行為已改變) ...
        if (isAnimating && animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        isAnimating = false;
        movingPiece = null;

        activePiecesList.clear();
        if (selectedPiece != null) {
            selectedPiece.setSelected(false);
            selectedPiece = null;
        }
        currentPlayer = Player.NONE;
        System.out.println("[Debug] clearBoardDisplay - Current player set to NONE.");


        for (BoardSpot spot : boardSpots) {
            spot.setOccupyingPiece(null);
        }

        activePlayers = new Player[0];
        System.out.println("[Debug] clearBoardDisplay - Active players cleared.");


        updatePlayerTurnInControlPanel();
        repaint();
    }

    private void startPieceMoveAnimation(Piece pieceToMove, BoardSpot fromSpot, BoardSpot targetSpotToAnimateTo) {
        // ... (此方法內容不變， repaint() 的行為已改變) ...
        if (isAnimating) return;

        isAnimating = true;
        movingPiece = pieceToMove;
        if (selectedPiece == movingPiece) {
            selectedPiece.setSelected(false);
            selectedPiece = null;
        }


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


    private void handleMouseClick(int x, int y) {
        // ... (此方法內容不變， repaint() 的行為已改變) ...
        if (isAnimating) return;

        if (currentPlayer == Player.NONE || activePlayers == null || activePlayers.length == 0) {
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：請先開始新遊戲。");
            return;
        }

        for (Piece piece : activePiecesList) {
            if (piece.isClicked(x, y)) {
                if (piece.getOwner() == currentPlayer) {
                    if (selectedPiece != null) {
                        selectedPiece.setSelected(false);
                    }
                    selectedPiece = piece;
                    selectedPiece.setSelected(true);
                    currentPulseFactor = PULSE_MAX;
                    pulsingUp = false;
                    if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus(currentPlayer + " 選取了棋子 (" + piece.getLogicalX() + "," + piece.getLogicalY() + "). 請點擊目標位置。");
                } else if (piece.getOwner() != Player.NONE) {
                    if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：現在是 " + currentPlayer + " 的回合，不能移動 " + piece.getOwner() + " 的棋子。");
                    if (selectedPiece != null) {
                        selectedPiece.setSelected(false);
                        selectedPiece = null;
                    }
                }
                repaint();
                return;
            }
        }

        if (selectedPiece != null) {
            for (BoardSpot targetSpot : boardSpots) {
                if (targetSpot.isClicked(x, y) && targetSpot.isActualBoardSpot) {
                    if (!targetSpot.isOccupied()) {
                        BoardSpot oldSpot = findSpotForPiece(selectedPiece);
                        if (oldSpot != null && oldSpot != targetSpot) {
                            if (isValidMove(selectedPiece, oldSpot, targetSpot)) {
                                startPieceMoveAnimation(selectedPiece, oldSpot, targetSpot);
                            } else {
                                if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：無效移動！請依規則移動。");
                            }
                        } else {
                             if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：無效移動或點擊原位。");
                        }
                        repaint();
                        return;
                    } else {
                        if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：目標位置 (" + targetSpot.logicalX + "," + targetSpot.logicalY + ") 已被佔據。");
                        return;
                    }
                }
            }
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus(currentPlayer + " 選取了棋子。請點擊一個有效的目標位置或重新選取棋子。");
        }
    }

    private boolean isValidMove(Piece piece, BoardSpot from, BoardSpot to) {
        System.out.println("[isValidMove Placeholder] Checking move for " + piece.getOwner() + " from ("+from.logicalX+","+from.logicalY+") to ("+to.logicalX+","+to.logicalY+")");
        return true;
    }


    public void requestEndTurn() {
        // ... (此方法內容不變， repaint() 的行為已改變) ...
        System.out.println("[Debug] requestEndTurn called. isAnimating: " + isAnimating + ", currentPlayer: " + currentPlayer);
        if (isAnimating) {
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：請等待棋子移動完成。");
            return;
        }
        if (currentPlayer == Player.NONE || activePlayers == null || activePlayers.length == 0) {
             if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：遊戲尚未開始或已結束。");
             System.out.println("[Debug] requestEndTurn aborted: game not active or no players.");
            return;
        }

        if (selectedPiece != null) {
            selectedPiece.setSelected(false);
            selectedPiece = null;
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus(currentPlayer + " 取消選取。輪到 " + currentPlayer + " 移動。");
            repaint();
        } else {
             if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus(currentPlayer + " 選擇結束回合（未移動）。");
             switchPlayer();
        }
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
        // ... (此方法內容不變， repaint() 的行為已改變) ...
        System.out.println("[Debug] switchPlayer called. Current player: " + currentPlayer + ". Active players: " + Arrays.toString(activePlayers));

        if (selectedPiece != null) {
            selectedPiece.setSelected(false);
            selectedPiece = null;
        }

        if (activePlayers == null || activePlayers.length == 0) {
            System.out.println("[Debug] No active players or list is null. Setting currentPlayer to NONE.");
            currentPlayer = Player.NONE;
        } else {
            int currentIdx = -1;
            for (int i = 0; i < activePlayers.length; i++) {
                if (activePlayers[i] == currentPlayer) {
                    currentIdx = i;
                    System.out.println("[Debug] Found current player " + currentPlayer + " at index " + i);
                    break;
                }
            }

            if (currentIdx != -1) {
                int nextIdx = (currentIdx + 1) % activePlayers.length;
                System.out.println("[Debug] Next player index: " + nextIdx + ". Next player will be: " + activePlayers[nextIdx]);
                currentPlayer = activePlayers[nextIdx];
            } else if (activePlayers.length > 0) {
                mainFrame.getControlPanel().updateStatus("警告：目前玩家 ("+ currentPlayer +")不在活躍玩家列表！重設為第一位玩家。");
                System.err.println("[ErrorDebug] Current player " + currentPlayer + " not found in active players: " + Arrays.toString(activePlayers) + ". Resetting to first player.");
                currentPlayer = activePlayers[0];
                System.out.println("[Debug] Reset to first player: " + currentPlayer);
            } else {
                System.out.println("[Debug] No active players in else branch (should be caught earlier). Setting currentPlayer to NONE.");
                currentPlayer = Player.NONE;
            }
        }
        updatePlayerTurnInControlPanel();
        if (currentPlayer != Player.NONE && mainFrame.getControlPanel() != null) {
             mainFrame.getControlPanel().updateStatus(currentPlayer.toString() + " 的回合。");
        } else if (currentPlayer == Player.NONE && mainFrame.getControlPanel() != null) {
            mainFrame.getControlPanel().updateStatus("遊戲結束或等待開始。");
        }
        System.out.println("[Debug] Switched turn to (final): " + currentPlayer);
        repaint();
    }

    private void updatePlayerTurnInControlPanel() {
        if (mainFrame != null && mainFrame.getControlPanel() != null) {
            mainFrame.getControlPanel().updateCurrentPlayer(currentPlayer == Player.NONE ? "---" : currentPlayer.toString());
        }
    }

    // <<<< 修改：paintComponent 方法 >>>>
    // 現在 paintComponent 直接使用 BoardSpot 和 Piece 中已更新/快取的 screenX/Y
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        // 繪製棋盤點 (使用其已快取的 screenX, screenY)
        for (BoardSpot spot : boardSpots) {
            spot.draw(g2d);
        }

        // 繪製活躍的棋子
        for (Piece piece : activePiecesList) {
            if (piece != movingPiece) { // 如果不是正在移動的棋子
                // 確保靜止棋子的位置與其所在棋盤點同步 (setOccupyingPiece 應該已處理)
                // BoardSpot currentSpot = findSpotForPiece(piece);
                // if (currentSpot != null) {
                // piece.setScreenPos(currentSpot.screenX, currentSpot.screenY);
                // }
                if (piece == selectedPiece) {
                    piece.draw(g2d, currentPulseFactor);
                } else {
                    piece.draw(g2d);
                }
            }
        }

        // 繪製正在移動的棋子 (其 screenX/Y 由動畫更新)
        if (movingPiece != null) {
            movingPiece.draw(g2d);
        }

        // 繪製選中棋子的可移動提示 (使用已快取的棋盤點座標)
        if (selectedPiece != null && !isAnimating) {
            g2d.setColor(new Color(100, 200, 100, 70));
            BoardSpot selectedSpot = findSpotForPiece(selectedPiece);
            if (selectedSpot != null) {
                for (BoardSpot targetSpot : boardSpots) {
                    if (targetSpot.isActualBoardSpot && !targetSpot.isOccupied()) {
                        if(isValidMove(selectedPiece, selectedSpot, targetSpot)) {
                           g2d.fillOval(targetSpot.screenX - BoardSpot.DIAMETER / 2, targetSpot.screenY - BoardSpot.DIAMETER / 2, BoardSpot.DIAMETER, BoardSpot.DIAMETER);
                        }
                    }
                }
            }
        }
    }
    // <<<< 結束修改 >>>>
}