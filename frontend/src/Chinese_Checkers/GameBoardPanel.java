// GameBoardPanel.java
import java.awt.*;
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
    private List<Piece> piecesList; // 從檔案載入的所有潛在棋子
    private List<Piece> activePiecesList; // 當前遊戲中活躍的棋子
    private List<BoardSpot> boardSpots;
    private Piece selectedPiece = null;
    private Player currentPlayer = Player.NONE;
    private int playerCountSetting;
    private Player[] activePlayers;

    // --- 特效相關變數 ---
    private javax.swing.Timer pulseTimer;
    private double currentPulseFactor = 1.0;
    private boolean pulsingUp = true;
    private final int PULSE_DELAY = 80; // 毫秒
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
        // playerEnumMap.put("NONE", Player.NONE); // Player.NONE 不應該從檔案讀取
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
             if (screenX == 0 && screenY == 0 && (logicalX !=0 || logicalY !=0) ) {
                Point p = convertLogicalToScreen(logicalX, logicalY);
                this.screenX = p.x;
                this.screenY = p.y;
             }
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

        loadBoardDataFromFile("resources/座標資料.txt"); // Load all possible pieces and spots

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

    private Point convertLogicalToScreen(int logicalX, int logicalY) {
        final int HEX_SIZE = 23;
        final int PANEL_WIDTH = getWidth() > 0 ? getWidth() : PREFERRED_WIDTH;
        final int PANEL_HEIGHT = getHeight() > 0 ? getHeight() : PREFERRED_HEIGHT;
        final int OFFSET_X = PANEL_WIDTH / 2;
        final int OFFSET_Y = PANEL_HEIGHT / 2 + 20;

        int screenX = OFFSET_X + (int) (HEX_SIZE * (Math.sqrt(3) * logicalX + Math.sqrt(3) / 2 * logicalY));
        int screenY = OFFSET_Y - (int) (HEX_SIZE * (3.0 / 2.0 * logicalY));
        return new Point(screenX, screenY);
    }

    private void loadBoardDataFromFile(String resourcePath) {
        piecesList.clear(); // Clear list of all pieces from file
        boardSpots.clear(); // Clear list of all board spots
        // selectedPiece = null; // Not here, do this in initializeBoard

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
                        String colorString = parts[2].trim().replace("\"", ""); // "GREEN"
                        Point screenPos = convertLogicalToScreen(logicalX, logicalY);
                        BoardSpot spot = new BoardSpot(logicalX, logicalY, screenPos.x, screenPos.y, true);
                        boardSpots.add(spot);

                        Player owner = playerEnumMap.getOrDefault(colorString.toUpperCase(), Player.NONE);
                        Color pieceColor = colorNameMap.get(colorString.toUpperCase());

                        if (owner != Player.NONE && pieceColor != null) {
                            Piece piece = new Piece(logicalX, logicalY, pieceColor, owner);
                            // Do not set occupying piece here, this will be done in initializeBoard
                            piecesList.add(piece); // Add to the master list of all possible pieces
                        }
                    } catch (NumberFormatException e) { System.err.println("Skipping malformed coordinate data: " + line + " -> " + e.getMessage()); }
                } else { System.err.println("Skipping line due to incorrect number of parts: " + line); }
            }
        } catch (IOException | NullPointerException e) {
            System.err.println("Error reading board data from resource: " + resourcePath); e.printStackTrace();
            if (mainFrame != null && mainFrame.getControlPanel() != null) { mainFrame.getControlPanel().updateStatus("錯誤：讀取棋盤資料失敗！");}
        }
    }
    
    @Override
    public void repaint() {
        if (boardSpots != null) {
            for (BoardSpot spot : boardSpots) {
                Point p = convertLogicalToScreen(spot.logicalX, spot.logicalY);
                spot.screenX = p.x;
                spot.screenY = p.y;
                if (spot.occupyingPiece != null) {
                    if (spot.occupyingPiece != movingPiece) {
                         spot.occupyingPiece.setScreenPos(spot.screenX, spot.screenY);
                    }
                }
            }
        }
        super.repaint();
    }

    /**
     * Initializes the game board for the given number of players and pieces per player.
     * The numberOfPiecesPerPlayer argument determines how many pieces each active player gets.
     * The active player colors/corners are chosen based on playerCount.
     */
    public void initializeBoard(int playerCount, int numberOfPiecesPerPlayer) {
        // piecesList and boardSpots should have been loaded by loadBoardDataFromFile() in constructor
        this.playerCountSetting = playerCount;
        System.out.println("GameBoardPanel: Initializing for " + playerCountSetting + " players, each with " + numberOfPiecesPerPlayer + " pieces.");

        // Reset game state
        activePiecesList.clear(); // Clear list of pieces currently in play
        selectedPiece = null;
        isAnimating = false;
        if (animationTimer != null && animationTimer.isRunning()) animationTimer.stop();
        movingPiece = null;

        // Clear all pieces from board spots
        for (BoardSpot spot : boardSpots) {
            spot.setOccupyingPiece(null);
        }

        List<Player> currentActivePlayersList = new ArrayList<>();
        // Determine active player colors/corners based on player count
        switch (playerCountSetting) {
            case 2: // Opposing corners
                currentActivePlayersList.add(Player.GREEN);  // Bottom
                currentActivePlayersList.add(Player.PURPLE); // Top
                break;
            case 3: // Equidistant corners (skip one corner in between)
                currentActivePlayersList.add(Player.YELLOW);  // Bottom
                currentActivePlayersList.add(Player.BLUE);   // Top-Right
                currentActivePlayersList.add(Player.PURPLE); // Top-Left
                break;
            case 4: // Two pairs of opposing corners, leaving Top (PURPLE) and Bottom (GREEN) empty
                currentActivePlayersList.add(Player.BLUE);   // Top-Right
                currentActivePlayersList.add(Player.RED);    // Bottom-Left (Opposite BLUE)
                currentActivePlayersList.add(Player.YELLOW); // Bottom-Right
                currentActivePlayersList.add(Player.ORANGE); // Top-Left (Opposite YELLOW)
                break;
            case 6: // All corners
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
                super.repaint(); // Use super.repaint() as custom repaint might rely on initialized state
                return;
        }
        activePlayers = currentActivePlayersList.toArray(new Player[0]);

        // Place pieces for active players
        Map<Player, Integer> piecesAddedCountMap = new HashMap<>();
        for(Player p : activePlayers) {
            piecesAddedCountMap.put(p, 0);
        }

        // Iterate through the master list of all possible pieces (from file)
        for (Piece piece : piecesList) {
            Player pieceOwner = piece.getOwner();
            // Check if this piece's owner is one of the active players for this game
            boolean isOwnerActivePlayer = false;
            for (Player activeP : activePlayers) {
                if (pieceOwner == activeP) {
                    isOwnerActivePlayer = true;
                    break;
                }
            }

            if (isOwnerActivePlayer) {
                // If this player still needs more pieces (up to numberOfPiecesPerPlayer)
                if (piecesAddedCountMap.get(pieceOwner) < numberOfPiecesPerPlayer) {
                    activePiecesList.add(piece); // Add to list of pieces in play

                    // Find the corresponding BoardSpot and set the piece
                    for (BoardSpot spot : boardSpots) {
                        if (spot.logicalX == piece.getLogicalX() && spot.logicalY == piece.getLogicalY()) {
                            spot.setOccupyingPiece(piece); // This also updates piece's screen coordinates
                            break;
                        }
                    }
                    piecesAddedCountMap.put(pieceOwner, piecesAddedCountMap.get(pieceOwner) + 1);
                }
            }
        }

        // Set the first player
        if (activePlayers.length > 0) {
            currentPlayer = activePlayers[0];
        } else {
            currentPlayer = Player.NONE;
        }

        if (mainFrame != null) {
            mainFrame.setGameInProgress(true);
            if (mainFrame.getControlPanel() != null) {
                mainFrame.getControlPanel().enableEndTurnButton(true);
            }
        }
        updatePlayerTurnInControlPanel();
        repaint(); // Use custom repaint to draw the board
    }

    private void startPieceMoveAnimation(Piece pieceToMove, BoardSpot fromSpot, BoardSpot targetSpotToAnimateTo) {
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

        fromSpot.setOccupyingPiece(null); // Logically remove from starting spot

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
        if (isAnimating) return;

        if (currentPlayer == Player.NONE || activePlayers == null || activePlayers.length == 0) {
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：請先開始新遊戲。");
            return;
        }

        for (Piece piece : activePiecesList) { // Iterate only active pieces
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
                } else if (piece.getOwner() != Player.NONE) { // Clicked on opponent's or non-active piece
                    if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("提示：現在是 " + currentPlayer + " 的回合，不能移動 " + piece.getOwner() + " 的棋子。");
                    if (selectedPiece != null) { selectedPiece.setSelected(false); selectedPiece = null; }
                }
                repaint();
                return;
            }
        }

        if (selectedPiece != null) {
            for (BoardSpot targetSpot : boardSpots) {
                if (targetSpot.isClicked(x, y) && targetSpot.isActualBoardSpot) {
                    if (!targetSpot.isOccupied()) {
                        // TODO: Implement real Chinese Checkers move validation logic here
                        BoardSpot oldSpot = findSpotForPiece(selectedPiece);
                        if (oldSpot != null && oldSpot != targetSpot) {
                            selectedPiece.setSelected(false);
                            startPieceMoveAnimation(selectedPiece, oldSpot, targetSpot);
                            // selectedPiece is handled inside startPieceMoveAnimation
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
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus(currentPlayer + " 選取了棋子。請點擊一個有效的目標位置。");
        }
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
        if (selectedPiece != null) {
            selectedPiece.setSelected(false);
            selectedPiece = null;
            if (mainFrame.getControlPanel() != null) mainFrame.getControlPanel().updateStatus("已取消選取棋子。");
            repaint();
        }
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
        // TODO: Implement full win condition logic based on all player's pieces being in the target triangle
        // This requires knowing the target coordinates for each player.
        // For example, if player GREEN started at bottom, their target is PURPLE's starting area (top).
        return false;
    }

    private void switchPlayer() {
        if (activePlayers == null || activePlayers.length == 0) { currentPlayer = Player.NONE; }
        else {
            int currentIdx = -1;
            for (int i = 0; i < activePlayers.length; i++) { if (activePlayers[i] == currentPlayer) { currentIdx = i; break; } }
            if (currentIdx != -1) { currentPlayer = activePlayers[(currentIdx + 1) % activePlayers.length]; }
            else if (activePlayers.length > 0) { currentPlayer = activePlayers[0]; } // Should not happen if currentPlayer was valid
            else { currentPlayer = Player.NONE; }
        }
        updatePlayerTurnInControlPanel();
        if (currentPlayer != Player.NONE && mainFrame.getControlPanel() != null) {
             mainFrame.getControlPanel().updateStatus(currentPlayer.toString() + " 的回合。");
        }
        System.out.println("Switched turn to: " + currentPlayer);
    }

    private void updatePlayerTurnInControlPanel() {
        if (mainFrame != null && mainFrame.getControlPanel() != null) {
            mainFrame.getControlPanel().updateCurrentPlayer(currentPlayer == Player.NONE ? "---" : currentPlayer.toString());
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

        for (Piece piece : activePiecesList) { // Draw only active pieces
            if (piece != movingPiece) {
                 BoardSpot currentSpot = findSpotForPiece(piece);
                 if (currentSpot != null && currentSpot.getOccupyingPiece() == piece) {
                    // piece.setScreenPos(currentSpot.screenX, currentSpot.screenY); // Already done by repaint() calling convertLogicalToScreen for spots
                    if (piece == selectedPiece) {
                        piece.draw(g2d, currentPulseFactor);
                    } else {
                        piece.draw(g2d);
                    }
                 } else if (piece == selectedPiece) { // Selected piece might be "lifted" but not yet moving
                     piece.draw(g2d, currentPulseFactor);
                 }
                 // else: piece is in activePiecesList but not on a spot and not selected (should not happen unless mid-logic)
            }
        }

        if (movingPiece != null) {
            movingPiece.draw(g2d);
        }
        
        if (selectedPiece != null && !isAnimating) {
            g2d.setColor(new Color(100, 200, 100, 70));
            for (BoardSpot spot : boardSpots) {
                if (spot.isActualBoardSpot && !spot.isOccupied()) {
                    // TODO: Highlight only VALID move spots here
                    g2d.fillOval(spot.screenX - BoardSpot.DIAMETER / 2, spot.screenY - BoardSpot.DIAMETER / 2, BoardSpot.DIAMETER, BoardSpot.DIAMETER);
                }
            }
        }
    }
}