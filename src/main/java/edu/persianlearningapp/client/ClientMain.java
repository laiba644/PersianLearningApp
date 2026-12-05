package edu.persianlearningapp.client;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.presentation.MainFrame;

public class ClientMain {

    private static final String DEFAULT_CONFIG_PATH = "client.properties";

    public static void main(String[] args) {
        String configPath = (args != null && args.length > 0 && !args[0].trim().isEmpty())
                ? args[0].trim()
                : DEFAULT_CONFIG_PATH;

        RmiEndpointConfig config;
        try {
            config = loadConfig(configPath);
        } catch (IllegalArgumentException e) {
            showStartupError("کلائنٹ کنفیگریشن درست نہیں ہے: " + e.getMessage());
            return;
        }

        SwingUtilities.invokeLater(() -> connectAndLaunch(config));
    }

    private static void connectAndLaunch(RmiEndpointConfig config) {
        LearningEventSource events = new LearningEventSource();

        JOptionPane connectingMessage = new JOptionPane(
                "سرور سے رابطہ ہو رہا ہے…",
                JOptionPane.INFORMATION_MESSAGE,
                JOptionPane.DEFAULT_OPTION,
                null,
                new Object[0]);

        JDialog connecting = connectingMessage.createDialog(null, "سرور سے رابطہ");
        connecting.setModal(false);
        connecting.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        connecting.setVisible(true);

        SwingWorker<IClientBusinessFacade, Void> worker =
                new SwingWorker<IClientBusinessFacade, Void>() {
            @Override
            protected IClientBusinessFacade doInBackground() {
                BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(
                        config.host, config.registryPort, config.serviceName, events);
                client.reconnect();
                return client;
            }

            @Override
            protected void done() {
                connecting.dispose();

                try {
                    IClientBusinessFacade clientFacade = get();
                    launchPresentation(clientFacade, events);
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    int choice = JOptionPane.showConfirmDialog(
                            null,
                            cause.getMessage() + "\nکیا آپ دوبارہ رابطہ کرنے کی کوشش کرنا چاہتے ہیں؟",
                            "سرور سے رابطہ",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.ERROR_MESSAGE);

                    if (choice == JOptionPane.YES_OPTION) {
                        connectAndLaunch(config);
                    }
                }
            }
        };

        worker.execute();
    }

    private static void launchPresentation(IClientBusinessFacade clientFacade,
            LearningEventSource events) {
        SwingUtilities.invokeLater(() -> {
            if (UIManager.getFont("Label.font") != null) {
                UIManager.put("OptionPane.messageFont",
                        UIManager.getFont("Label.font").deriveFont(22f));
            }

            MainFrame frame = new MainFrame(clientFacade, events);
            frame.setVisible(true);
        });
    }

    private static void showStartupError(String message) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                null,
                message,
                "آغاز میں خرابی",
                JOptionPane.ERROR_MESSAGE));
    }

    static RmiEndpointConfig loadConfig(String path) {
        Properties props = new Properties();

        try (InputStream in = new FileInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalArgumentException("کنفیگریشن فائل پڑھی نہیں جا سکی: " + path, e);
        }

        String host = requireNonBlank(props.getProperty("rmi.host"), "rmi.host");
        String portRaw = requireNonBlank(props.getProperty("rmi.registryPort"), "rmi.registryPort");
        String serviceName = requireNonBlank(props.getProperty("rmi.serviceName"), "rmi.serviceName");

        int port;
        try {
            port = Integer.parseInt(portRaw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("rmi.registryPort ایک درست عدد ہونا چاہیے۔");
        }

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("rmi.registryPort کی حد 1 سے 65535 ہونی چاہیے۔");
        }

        return new RmiEndpointConfig(host, port, serviceName);
    }

    private static String requireNonBlank(String value, String key) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(key + " موجود نہیں ہے۔");
        }
        return value.trim();
    }

    static final class RmiEndpointConfig {
        final String host;
        final int registryPort;
        final String serviceName;

        RmiEndpointConfig(String host, int registryPort, String serviceName) {
            this.host = host;
            this.registryPort = registryPort;
            this.serviceName = serviceName;
        }
    }
}