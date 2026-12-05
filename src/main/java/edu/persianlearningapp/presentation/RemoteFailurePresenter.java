package edu.persianlearningapp.presentation;

import java.awt.Component;

import javax.swing.JOptionPane;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;

public final class RemoteFailurePresenter {

    public interface DialogPrompter {
        void showMessage(Component parent, String message, String title, int messageType);
        int showOption(Component parent, String message, String title, int messageType, Object[] options);
    }

    private static final DialogPrompter DEFAULT_PROMPTER = new DialogPrompter() {
        @Override
        public void showMessage(Component parent, String message, String title, int messageType) {
            JOptionPane.showMessageDialog(parent, message, title, messageType);
        }

        @Override
        public int showOption(Component parent, String message, String title, int messageType, Object[] options) {
            return JOptionPane.showOptionDialog(
                    parent, message, title, JOptionPane.YES_NO_OPTION, messageType, null, options, options[0]);
        }
    };

    private static final String TITLE_ERROR = "خرابی";
    private static final String TITLE_CONFLICT = "مواد پرانا ہو چکا ہے";
    private static final String TITLE_TRANSPORT = "رابطے میں خرابی";
    private static final String TITLE_UNKNOWN = "غیر یقینی نتیجہ";

    private static final String BTN_RECONNECT = "دوبارہ جڑیں";
    private static final String BTN_RELOAD = "دوبارہ لوڈ کریں";
    private static final String BTN_CLOSE = "بند کریں";

    private RemoteFailurePresenter() {
    }

    public static void handle(Component parent, RemoteAccessException ex,
            IClientBusinessFacade facade, Runnable onReload) {
        handle(parent, ex, () -> reconnectAsync(parent, facade, onReload), onReload, DEFAULT_PROMPTER);
    }

    public static void handle(Component parent, RemoteAccessException ex,
            Runnable onReconnect, Runnable onReload) {
        handle(parent, ex, onReconnect, onReload, DEFAULT_PROMPTER);
    }

    public static void handle(Component parent, RemoteAccessException ex,
            Runnable onReconnect, Runnable onReload, DialogPrompter prompter) {
        if (ex == null) {
            return;
        }
        Category category = ex.getCategory();
        String safeMessage = ex.getMessage() != null && !ex.getMessage().trim().isEmpty()
                ? ex.getMessage()
                : "کارروائی مکمل نہیں ہو سکی۔";

        switch (category) {
        case TRANSPORT:
            Object[] transportOptions = { BTN_RECONNECT, BTN_CLOSE };
            int transportChoice = prompter.showOption(
                    parent,
                    safeMessage,
                    TITLE_TRANSPORT,
                    JOptionPane.ERROR_MESSAGE,
                    transportOptions);
            if (transportChoice == JOptionPane.YES_OPTION && onReconnect != null) {
                onReconnect.run();
            }
            break;

        case CONFLICT:
            Object[] conflictOptions = { BTN_RELOAD, BTN_CLOSE };
            int conflictChoice = prompter.showOption(
                    parent,
                    "مواد پرانا ہو چکا ہے یا تبدیل ہو گیا ہے۔ براہِ کرم تازہ معلومات لوڈ کریں۔\n" + safeMessage,
                    TITLE_CONFLICT,
                    JOptionPane.WARNING_MESSAGE,
                    conflictOptions);
            if (conflictChoice == JOptionPane.YES_OPTION && onReload != null) {
                onReload.run();
            }
            break;

        case SERVER:
        case UNKNOWN_OUTCOME:
            Object[] unknownOptions = { BTN_RELOAD, BTN_CLOSE };
            int unknownChoice = prompter.showOption(
                    parent,
                    "کارروائی کا حتمی نتیجہ معلوم نہیں ہو سکا۔ ممکن ہے تبدیلی محفوظ ہوئی ہو یا نہ ہوئی ہو۔\n" + safeMessage,
                    TITLE_UNKNOWN,
                    JOptionPane.WARNING_MESSAGE,
                    unknownOptions);
            if (unknownChoice == JOptionPane.YES_OPTION && onReload != null) {
                onReload.run();
            }
            break;

        case VALIDATION:
        case BUSINESS:
        default:
            prompter.showMessage(parent, safeMessage, TITLE_ERROR, JOptionPane.ERROR_MESSAGE);
            break;
        }
    }

    private static void reconnectAsync(Component parent, IClientBusinessFacade facade, Runnable onAfterReconnect) {
        if (facade == null) {
            return;
        }
        RemoteTask.run(
                parent,
                null,
                () -> {
                    facade.reconnect();
                    return null;
                },
                ignored -> {
                    if (onAfterReconnect != null) {
                        onAfterReconnect.run();
                    }
                },
                err -> DEFAULT_PROMPTER.showMessage(parent, err.getMessage(), TITLE_ERROR, JOptionPane.ERROR_MESSAGE));
    }
}
