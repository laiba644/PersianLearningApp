
package edu.persianlearningapp.presentation;

import java.awt.ComponentOrientation;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.business.IUC11ExerciseLoadingBO;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public class UC11ExerciseNavigationUI {

    private final JFrame owner;

    private final IBusinessFacade businessFacade;

    private final IUC11ExerciseLoadingBO exerciseLoadingBO;

    private final Consumer<ExerciseResultDTO> resultHandler;

    public UC11ExerciseNavigationUI(JFrame owner,
            IBusinessFacade businessFacade,
            IUC11ExerciseLoadingBO exerciseLoadingBO,
            Consumer<ExerciseResultDTO> resultHandler) {

        this.owner = Objects.requireNonNull(owner);

        this.businessFacade =
                Objects.requireNonNull(businessFacade);

        this.exerciseLoadingBO =
                Objects.requireNonNull(exerciseLoadingBO);

        this.resultHandler =
                Objects.requireNonNull(resultHandler);
    }

    public void openExercise(int chapterId) {

        if (!SwingUtilities.isEventDispatchThread()) {

            SwingUtilities.invokeLater(
                    () -> openExercise(chapterId));

            return;
        }

        IUC11ExerciseAttemptBO attempt;

        UC1ChapterDTO chapter;

        try {

            attempt = exerciseLoadingBO.startExercise(chapterId);

            chapter = businessFacade.getChapter(chapterId);

        } catch (BusinessException e) {

            showError(e.getMessage());

            return;

        } catch (DataAccessException e) {

            showError(
                    "باب یا مشق کی معلومات لوڈ نہیں ہو سکیں۔");

            return;
        }

        AtomicReference<ExerciseResultDTO> completedResult =
                new AtomicReference<>();

        JDialog dialog = new JDialog(
                owner, "باب کی مشق", true);

        try {

            UC11ExerciseAttemptUI exerciseUI =
                    new UC11ExerciseAttemptUI(
                            chapter.getTitle(),
                            attempt,
                            result -> {

                                completedResult.set(result);

                                dialog.dispose();
                            });

            dialog.setDefaultCloseOperation(
                    JDialog.DISPOSE_ON_CLOSE);

            dialog.setContentPane(exerciseUI);

            dialog.applyComponentOrientation(
                    ComponentOrientation.RIGHT_TO_LEFT);

            dialog.setSize(850, 550);

            dialog.setLocationRelativeTo(owner);

            dialog.setVisible(true);

        } finally {

            dialog.dispose();
        }

        if (completedResult.get() != null) {

            resultHandler.accept(completedResult.get());
        }
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                owner,
                message,
                "مشق",
                JOptionPane.ERROR_MESSAGE);
    }
}
