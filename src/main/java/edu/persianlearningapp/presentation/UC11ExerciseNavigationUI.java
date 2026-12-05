package edu.persianlearningapp.presentation;

import java.awt.ComponentOrientation;
import java.awt.Cursor;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;

public class UC11ExerciseNavigationUI {

    private final JFrame owner;
    private final IClientBusinessFacade businessFacade;
    private final Consumer<UC12ResultsDTO> resultHandler;
    private boolean loading;

    public UC11ExerciseNavigationUI(JFrame owner,
            IClientBusinessFacade businessFacade,
            Consumer<UC12ResultsDTO> resultHandler) {

        this.owner = Objects.requireNonNull(owner);
        this.businessFacade = Objects.requireNonNull(businessFacade);
        this.resultHandler = Objects.requireNonNull(resultHandler);
    }

    public void openExercise(int chapterId) {
        openExercise(chapterId, false);
    }

    private void openExercise(int chapterId, boolean reconnectFirst) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> openExercise(chapterId, reconnectFirst));
            return;
        }
        if (loading) {
            return;
        }
        loading = true;
        owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        SwingWorker<ExercisePresentationDTO, Void> worker =
                new SwingWorker<ExercisePresentationDTO, Void>() {
            @Override
            protected ExercisePresentationDTO doInBackground() {
                if (reconnectFirst) {
                    businessFacade.reconnect();
                }
                return businessFacade.startExercise(chapterId);
            }

            @Override
            protected void done() {
                loading = false;
                owner.setCursor(Cursor.getDefaultCursor());
                if (!owner.isDisplayable()) {
                    return;
                }
                ExercisePresentationDTO presentation;
                try {
                    presentation = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showRetryableError(chapterId, "مشق لوڈ کرنے کا عمل منقطع ہو گیا۔");
                    return;
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String message = cause instanceof RemoteAccessException
                            ? cause.getMessage()
                            : "باب یا مشق کی معلومات لوڈ نہیں ہو سکیں۔";
                    showRetryableError(chapterId, message);
                    return;
                }
                showExerciseDialog(presentation);
            }
        };
        worker.execute();
    }

    private void showExerciseDialog(ExercisePresentationDTO presentation) {
        AtomicReference<UC12ResultsDTO> completedResult = new AtomicReference<>();
        JDialog dialog = new JDialog(owner, "باب کی مشق", true);
        UC11ExerciseAttemptUI exerciseUI = new UC11ExerciseAttemptUI(
                presentation,
                businessFacade,
                result -> {
                    completedResult.set(result);
                    dialog.dispose();
                });

        try {
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.setContentPane(exerciseUI);
            dialog.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            dialog.setSize(850, 550);
            dialog.setLocationRelativeTo(owner);
            dialog.setVisible(true);
        } finally {
            exerciseUI.markClosed();
            dialog.dispose();
        }

        if (completedResult.get() != null) {
            resultHandler.accept(completedResult.get());
        }
    }

    private void showRetryableError(int chapterId, String message) {
        Object[] options = { "دوبارہ کوشش کریں", "بند کریں" };
        int choice = JOptionPane.showOptionDialog(
                owner,
                message,
                "مشق",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.ERROR_MESSAGE,
                null,
                options,
                options[0]);
        if (choice == JOptionPane.YES_OPTION) {
            openExercise(chapterId, true);
        }
    }
}
