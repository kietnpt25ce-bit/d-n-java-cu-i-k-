package doanthijavack;

import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.io.*;
import java.net.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class SudokuServer {
    private static CopyOnWriteArrayList<DataOutputStream> clientWriters = new CopyOnWriteArrayList<>();
    
    private static Set<String> activePlayers = ConcurrentHashMap.newKeySet();

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(9999)) {
            System.out.println("🚀 Máy chủ Sudoku THI ĐẤU đã khởi động thành công");
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("➕ Người chơi mới gia nhập phòng từ địa chỉ: " + clientSocket.getInetAddress());
                
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) { 
            e.printStackTrace(); 
        }
    }

    private static void handleClient(Socket socket) {
        DataInputStream in = null;
        DataOutputStream out = null;
        String playerName = null;
        
        try {
            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());
            
            playerName = in.readUTF();
            if (activePlayers.contains(playerName)) {
                out.writeUTF("NAME_EXISTS");
                return; 
            } else {
                out.writeUTF("NAME_OK");
                activePlayers.add(playerName); 
            }
            
            clientWriters.add(out);

            String levelRequested = in.readUTF(); 
            String data = getDataFromXML(levelRequested);
            String encrypted = SecurityUtils.encrypt(data);
            out.writeUTF(encrypted);
            
            while (true) {
                String message = in.readUTF(); 
                
                if (message.equals("WIN")) {
                    System.out.println("🏆 ĐÃ CÓ NGƯỜI CHIẾN THẮNG TRẬN ĐẤU!");
                    for (DataOutputStream writer : clientWriters) {
                        try {
                            if (writer == out) writer.writeUTF("YOU_WIN");
                            else writer.writeUTF("YOU_LOSE");
                        } catch (Exception ex) {}
                    }
                    clientWriters.clear();
                    break; 
                } else if (message.equals("LOSE")) {
                    System.out.println("💀 Người chơi " + playerName + " đã mắc 3 lỗi và thua cuộc!");
                    for (DataOutputStream writer : clientWriters) {
                        try {
                            if (writer != out) writer.writeUTF("OPPONENT_LOST");
                        } catch (Exception ex) {}
                    }
                    clientWriters.clear();
                    break;
                }
            }
            
        } catch (Exception e) { 
            System.err.println("🔌 Một người chơi mất kết nối hoặc thoát khỏi trận đấu."); 
        } finally {
            if (out != null) clientWriters.remove(out);
            if (playerName != null) activePlayers.remove(playerName);
            try { socket.close(); } catch (IOException e) {}
        }
    }

    private static String getDataFromXML(String levelName) throws Exception {
        File inputFile = new File("src/main/java/doanthijavack/board.xml");
        DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
        DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
        Document doc = dBuilder.parse(inputFile);
        NodeList nList = doc.getElementsByTagName("level");

        for (int i = 0; i < nList.getLength(); i++) {
            Element element = (Element) nList.item(i);
            if (element.getAttribute("name").equalsIgnoreCase(levelName)) {
                String initial = element.getElementsByTagName("initial").item(0).getTextContent();
                String solution = element.getElementsByTagName("solution").item(0).getTextContent();
                return initial + "|" + solution;
            }
        }
        return "";
    }
}