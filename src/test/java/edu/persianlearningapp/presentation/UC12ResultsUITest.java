package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;

class UC12ResultsUITest {

    @Test
    void rendersSummaryTogglesQuestionDetailsAndInvokesReturnCallback() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicBoolean returned = new AtomicBoolean(false);
            UC12ResultsUI ui = new UC12ResultsUI(sampleResult(), () -> returned.set(true));

            List<String> summaryLabels = labelTexts(ui);
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("مشق کے نتائج")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("62.50%")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("بغیر جواب")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("غلط")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("BLEU")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("Levenshtein")));

            List<String> summaryTextAreas = textAreaTexts(ui);
            assertTrue(summaryTextAreas.stream().anyMatch(text -> text.contains("سوال ایک")));
            assertTrue(summaryTextAreas.stream().anyMatch(text -> text.contains("درست جواب")));

            button(ui, "تفصیل دیکھیں").doClick(0);
            List<String> detailLabels = labelTexts(ui);
            assertTrue(detailLabels.stream().anyMatch(text -> text.contains("سوال 1 کی تفصیل")));
            assertTrue(hasButton(ui, "مجموعی نتائج پر واپس"));

            ui.toggleQuestionDetails(4);
            List<String> fourthDetailLabels = labelTexts(ui);
            assertTrue(fourthDetailLabels.stream().anyMatch(text -> text.contains("سوال 4 کی تفصیل")));
            assertTrue(fourthDetailLabels.stream().anyMatch(text -> text.contains("Levenshtein")));

            button(ui, "مجموعی نتائج پر واپس").doClick(0);
            assertTrue(labelTexts(ui).stream().anyMatch(text -> text.contains("مشق کے نتائج")));
            assertFalse(returned.get());

            button(ui, "باب / فہرست پر واپس جائیں").doClick(0);
            assertTrue(returned.get());
        });
    }

    @Test
    void entersErrorStateWhenResultIsInvalidAndStillSupportsReturn() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicBoolean returned = new AtomicBoolean(false);
            ExerciseResultDTO emptyResult = new ExerciseResultDTO(1, 0.0, Collections.emptyList());
            UC12ResultsUI ui = new UC12ResultsUI(emptyResult, () -> returned.set(true));

            assertTrue(labelTexts(ui).stream()
                    .anyMatch(text -> text.contains("نتائج ظاہر نہیں کیے جا سکے")));
            assertFalse(hasButton(ui, "تفصیل دیکھیں"));

            button(ui, "باب / فہرست پر واپس جائیں").doClick(0);
            assertTrue(returned.get());
        });
    }

    private ExerciseResultDTO sampleResult() {
        QuestionResultDTO q1 = new QuestionResultDTO(
                1, ExerciseTypeEnum.MULTIPLE_CHOICE,
                "سوال ایک", "غلط جواب", "درست جواب",
                0.0, QuestionResultStatusEnum.INCORRECT);
        QuestionResultDTO q2 = new QuestionResultDTO(
                2, ExerciseTypeEnum.SENTENCE_COMPLETION,
                "سوال دو", "", "مکمل جواب",
                0.0, QuestionResultStatusEnum.UNANSWERED);
        QuestionResultDTO q3 = new QuestionResultDTO(
                3, ExerciseTypeEnum.TRANSLATION,
                "سوال تین", "ترجمہ", "نمونہ ترجمہ",
                70.0, QuestionResultStatusEnum.SIMILARITY);
        QuestionResultDTO q4 = new QuestionResultDTO(
                4, ExerciseTypeEnum.PERSIAN_TYPING,
                "سوال چار", "فارسی", "فارسی",
                100.0, QuestionResultStatusEnum.SIMILARITY);

        return new ExerciseResultDTO(2, 62.50, Arrays.asList(q1, q2, q3, q4));
    }

    private List<String> labelTexts(Container root) {
        List<String> texts = new ArrayList<>();
        for (JLabel label : components(root, JLabel.class)) {
            if (label.getText() != null) {
                texts.add(label.getText());
            }
        }
        return texts;
    }

    private List<String> textAreaTexts(Container root) {
        List<String> texts = new ArrayList<>();
        for (JTextArea area : components(root, JTextArea.class)) {
            if (area.getText() != null) {
                texts.add(area.getText());
            }
        }
        return texts;
    }

    private boolean hasButton(Container root, String text) {
        return components(root, JButton.class).stream()
                .anyMatch(button -> text.equals(button.getText()));
    }

    private JButton button(Container root, String text) {
        return components(root, JButton.class).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Button not found: " + text));
    }

    private <T extends Component> List<T> components(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container) {
                found.addAll(components((Container) child, type));
            }
        }
        return found;
    }
}
