package client;

import java.io.*;
import java.net.Socket;

public class ChatClient {
    private String server;
    private int port;
    private String username;
    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private MessageListener listener;

    public interface MessageListener { void onMessage(String msg); }

    public ChatClient(String server, int port, String username) {
        this.server = server;
        this.port = port;
        this.username = username;
    }

   public boolean connect() {
    try {
        socket = new Socket(server, port);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new PrintWriter(socket.getOutputStream(), true);

        // --- THE FIX ---
        // Sending the username immediately tells the server who is connecting.
        writer.println(this.username); 

        new Thread(() -> {
            String msg;
            try {
                while ((msg = reader.readLine()) != null) {
                    if (listener != null) listener.onMessage(msg);
                }
            } catch (IOException e) { 
                System.out.println("Connection closed."); 
            }
        }).start();
        
        return true;
    } catch (IOException e) {
        e.printStackTrace();
        return false;
    }
}          

    public void sendMessage(String msg) {
        if (writer != null) writer.println(msg);
    }

    public void disconnect() {
        try { if (socket != null) socket.close(); } catch (IOException e) { e.printStackTrace(); }
    }

    public void setMessageListener(MessageListener listener) {
        this.listener = listener;
    }
}