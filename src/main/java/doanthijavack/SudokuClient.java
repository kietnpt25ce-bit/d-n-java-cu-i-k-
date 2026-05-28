package doanthijavack;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.awt.*;
import java.io.*;
import java.net.*;

public class SudokuClient extends JFrame {
    
    private JTextField[][] cells = new JTextField[9][9];
    private String[][] solutionBoard = new String[9][9];
    private String[][] lastBoardState = new String[9][9]; 
    
    private String playerName; 
    private long startTime;   
    private boolean isOnline = false;
    private String selectedLevel;
    
    private DataOutputStream out;
    private DataInputStream in;
    private Socket socket; 
    
    private int mistakes = 0;
    private JLabel lblMistakes;
    private boolean isGameOver = false;

    public SudokuClient() {
        playerName = JOptionPane.showInputDialog(null, "Nhập tên của bạn:", "Người chơi mới", JOptionPane.PLAIN_MESSAGE);
        if (playerName == null || playerName.trim().isEmpty()) playerName = "Player_Unknown";
        
        Object[] options = {"Chơi 1 Mình (Offline)", "Thi Đấu Online (Wi-Fi)"};
        int choice = JOptionPane.showOptionDialog(null, 
                "Chào mừng đến với SUDOKU!\nVui lòng chọn chế độ chơi:", 
                "Menu Chính",
                JOptionPane.YES_NO_OPTION, 
                JOptionPane.QUESTION_MESSAGE, 
                null, options, options[0]);

        if (choice == JOptionPane.CLOSED_OPTION) System.exit(0);
        
        isOnline = (choice == 1);
        startTime = System.currentTimeMillis();

        setTitle(isOnline ? "Sudoku - Thi Đấu Online" : "Sudoku - Chơi 1 Mình");
        setSize(550, 650); 
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null); 
        
        setLayout(new BorderLayout());
        
        lblMistakes = new JLabel("Lỗi: 0/3", SwingConstants.CENTER);
        lblMistakes.setFont(new Font("Arial", Font.BOLD, 18));
        lblMistakes.setForeground(Color.RED);
        lblMistakes.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(lblMistakes, BorderLayout.NORTH);
        
        JPanel grid = new JPanel(new GridLayout(9, 9));
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                cells[r][c] = new JTextField();
                cells[r][c].setHorizontalAlignment(JTextField.CENTER);
                cells[r][c].setFont(new Font("Arial", Font.BOLD, 22));
                
                int top = (r % 3 == 0) ? 3 : 1;
                int left = (c % 3 == 0) ? 3 : 1;
                cells[r][c].setBorder(BorderFactory.createMatteBorder(top, left, 1, 1, Color.GRAY));
                
                cells[r][c].getDocument().addDocumentListener(new DocumentListener() {
                    public void insertUpdate(DocumentEvent e) { checkGame(); }
                    public void removeUpdate(DocumentEvent e) { checkGame(); }
                    public void changedUpdate(DocumentEvent e) { checkGame(); }
                });
                grid.add(cells[r][c]);
            }
        }
        add(grid, BorderLayout.CENTER);

        if (isOnline) {
            setupOnlineMode();
        } else {
            setupOfflineMode();
        }
    }

    private void setupOfflineMode() {
        String level = (String) JOptionPane.showInputDialog(this, "Chọn độ khó:", 
                "Chế độ 1 Mình", JOptionPane.QUESTION_MESSAGE, null, 
                new String[]{"easy", "medium", "hard"}, "easy");
        if (level == null) System.exit(0);
        this.selectedLevel = level; 
        setTitle("Sudoku - Offline: " + level.toUpperCase());

        try {
            File inputFile = new File("src/main/java/doanthijavack/board.xml");
            DocumentBuilder dBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            NodeList nList = doc.getElementsByTagName("level");

            for (int i = 0; i < nList.getLength(); i++) {
                Element el = (Element) nList.item(i);
                if (el.getAttribute("name").equalsIgnoreCase(level)) {
                    String initStr = el.getElementsByTagName("initial").item(0).getTextContent();
                    String solStr = el.getElementsByTagName("solution").item(0).getTextContent();
                    fillBoard(initStr, solStr);
                    break;
                }
            }
            setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc file board.xml! Kiểm tra lại đường dẫn.");
            System.exit(0);
        }
    }

    private void setupOnlineMode() {
        String ipAddress = JOptionPane.showInputDialog(this, 
                "Nhập IP máy chủ (VD: 192.168.1.15).\n(Nếu chạy cùng máy nhập 'localhost'):", 
                "Kết nối Wi-Fi", JOptionPane.QUESTION_MESSAGE);
        
        if (ipAddress == null || ipAddress.trim().isEmpty()) ipAddress = "localhost"; 
        
        String level = (String) JOptionPane.showInputDialog(this, "Chọn độ khó thi đấu:", 
                "Thi Đấu", JOptionPane.QUESTION_MESSAGE, null, 
                new String[]{"easy", "medium", "hard"}, "easy");
        if (level == null) System.exit(0);
        this.selectedLevel = level; 
        setTitle("Sudoku - Online: " + level.toUpperCase());

        String finalIp = ipAddress;
        new Thread(() -> connectServer(finalIp, level)).start();
    }

    private void fillBoard(String initData, String solData) {
        String[] initRows = initData.split(";");
        String[] solRows = solData.split(";");

        SwingUtilities.invokeLater(() -> {
            for (int r = 0; r < 9; r++) {
                String[] initVals = initRows[r].split(",");
                String[] solVals = solRows[r].split(",");
                for (int c = 0; c < 9; c++) {
                    solutionBoard[r][c] = solVals[c];
                    if (!initVals[c].equals("0")) {
                        cells[r][c].setText(initVals[c]);
                        cells[r][c].setEditable(false); 
                        cells[r][c].setBackground(new Color(230, 230, 230));
                        cells[r][c].setForeground(Color.BLACK); 
                    } else {
                        cells[r][c].setText("");
                    }
                    lastBoardState[r][c] = cells[r][c].getText().trim();
                }
            }
        });
    }

    private void checkGame() {
        if (isGameOver) return; 

        SwingUtilities.invokeLater(() -> {
            int correctCells = 0;
            for (int r = 0; r < 9; r++) {
                for (int c = 0; c < 9; c++) {
                    String val = cells[r][c].getText().trim();
                    String lastVal = lastBoardState[r][c];

                    if (!val.equals(lastVal)) {
                        if (!val.isEmpty()) {
                            if (!val.equals(solutionBoard[r][c])) {
                                
                                mistakes++;
                                lblMistakes.setText("Lỗi: " + mistakes + "/3");
                                
                                if (mistakes >= 3) {
                                    processLose("❌ Bạn đã nhập sai 3 lần! BẠN ĐÃ THUA.");
                                    return;
                                }
                            }
                        }
                        lastBoardState[r][c] = val; 
                    }

                    if (val.isEmpty()) {
                        cells[r][c].setForeground(Color.BLACK);
                    } else if (val.equals(solutionBoard[r][c])) {
                        correctCells++;
                        if (cells[r][c].isEditable()) cells[r][c].setForeground(new Color(0, 153, 0)); 
                    } else {
                        if (cells[r][c].isEditable()) cells[r][c].setForeground(Color.RED); 
                    }
                }
            }

            if (correctCells == 81) {
                isGameOver = true;
                if (isOnline) {
                    try { if (out != null) out.writeUTF("WIN"); } 
                    catch (IOException ex) { ex.printStackTrace(); }
                } else {
                    playWinEffect("🎉 CHÚC MỪNG BẠN ĐÃ CHIẾN THẮNG!");
                }
            }
        });
    }

    private void processLose(String message) {
        isGameOver = true;
        lockBoard();
        lblMistakes.setText("Lỗi: 3/3 (GAME OVER)");
        
        long endTime = System.currentTimeMillis();
        int timeSpent = (int) ((endTime - startTime) / 1000); 

        new Thread(() -> {
            DatabaseManager.saveResult(playerName, selectedLevel, timeSpent, "LOSE");
        }).start();

        if (isOnline) {
            try { if (out != null) out.writeUTF("LOSE"); } 
            catch (IOException ex) { ex.printStackTrace(); }
        }

        JOptionPane.showMessageDialog(this, message, "Game Over", JOptionPane.ERROR_MESSAGE);
    }

    private void connectServer(String ip, String level) {
        try {
            socket = new Socket(ip, 9999);
            out = new DataOutputStream(socket.getOutputStream());
            in = new DataInputStream(socket.getInputStream());
            
            out.writeUTF(playerName);
            String nameResponse = in.readUTF();
            if (nameResponse.equals("NAME_EXISTS")) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "⚠️ Tên '" + playerName + "' đang được sử dụng trong phòng! Vui lòng khởi động lại game và chọn tên khác.");
                    System.exit(0);
                });
                return;
            }
            
            SwingUtilities.invokeLater(() -> setVisible(true));

            out.writeUTF(level); 
            String encrypted = in.readUTF(); 
            String decrypted = SecurityUtils.decrypt(encrypted); 
            String[] parts = decrypted.split("\\|");
            
            fillBoard(parts[0], parts[1]); 

            while (true) {
                String result = in.readUTF();
                if (result.equals("YOU_WIN")) {
                    isGameOver = true;
                    playWinEffect("🎉 BẠN ĐÃ GIẢI XONG TRƯỚC VÀ CHIẾN THẮNG!");
                    break;
                } else if (result.equals("YOU_LOSE")) {
                    isGameOver = true;
                    lockBoard();
                    JOptionPane.showMessageDialog(this, "💀 ĐỐI THỦ ĐÃ GIẢI XONG TRƯỚC! BẠN ĐÃ THUA.", "Game Over", JOptionPane.ERROR_MESSAGE);
                    break;
                } else if (result.equals("OPPONENT_LOST")) {
                    isGameOver = true;
                    playWinEffect("🏆 ĐỐI THỦ ĐÃ MẮC 3 LỖI! BẠN CHIẾN THẮNG BẤT CHIẾN TỰ NHIÊN THÀNH!");
                    break;
                }
            }

        } catch (Exception e) {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, "Không thể kết nối tới IP: " + ip + "\nKiểm tra lại Server hoặc mạng.");
                System.exit(0);
            });
        }
    }

    private void playWinEffect(String message) {
        lockBoard();
        long endTime = System.currentTimeMillis();
        int timeSpent = (int) ((endTime - startTime) / 1000); 

        String currentLevel = this.selectedLevel;

        new Thread(() -> {
            DatabaseManager.saveResult(playerName, currentLevel, timeSpent, "WIN");
        }).start();

        Timer flashTimer = new Timer(150, new java.awt.event.ActionListener() {
            int blinkCount = 0;
            Color[] colors = {Color.YELLOW, Color.CYAN, Color.GREEN, Color.PINK};
            
            public void actionPerformed(java.awt.event.ActionEvent e) {
                Color c = colors[blinkCount % colors.length];
                for (int r = 0; r < 9; r++) {
                    for (int col = 0; col < 9; col++) {
                        cells[r][col].setBackground(c);
                    }
                }
                blinkCount++;
                if (blinkCount > 15) { 
                    ((Timer)e.getSource()).stop();
                    JOptionPane.showMessageDialog(SudokuClient.this, message, "Hoàn thành", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        });
        flashTimer.start();
    }

    private void lockBoard() {
        SwingUtilities.invokeLater(() -> {
            for (int r = 0; r < 9; r++) {
                for (int c = 0; c < 9; c++) {
                    cells[r][c].setEditable(false);
                }
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SudokuClient());
    }
}