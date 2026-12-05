package edu.persianlearningapp;

import edu.persianlearningapp.client.ClientMain;

// Kept for backward compatibility; the client now starts via ClientMain.
public class App {
    public static void main(String[] args) {
        javax.swing.UIManager.put("OptionPane.messageFont",
                javax.swing.UIManager.getFont("Label.font").deriveFont(22f));
        ClientMain.main(args);
    }
}