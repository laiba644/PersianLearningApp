package edu.persianlearningapp;

import edu.persianlearningapp.client.ClientMain;

// Kept for backward compatibility; the client now starts via ClientMain.
public class App {
    public static void main(String[] args) {
        java.awt.Font base = javax.swing.UIManager.getFont("Label.font");
        if (base != null) {
            javax.swing.UIManager.put("OptionPane.messageFont", base.deriveFont(22f));
        }
        ClientMain.main(args);
    }
}