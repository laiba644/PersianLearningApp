package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;

class UC12ResultsUITest {

    @Test
    void rendersSummaryTogglesQuestionDetailsAndInvokesReturnCallback() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicBoolean returned = new AtomicBoolean(false);
            UC12ResultsUI ui = new UC12ResultsUI(sampleResult(), () -> returned.set(true));

            List<String> summaryLabels = labelTexts(ui);
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("مشق کے نتائج")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("62.50%")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("بغیر جواب (1)")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("غلط (1)")));
            assertTrue(summaryLabels.stream().anyMatch(text -> text.contains("درست (1)")));

            List<String> summaryTextAreas = textAreaTexts(ui);
            assertTrue(summaryTextAreas.stream().anyMatch(text -> text.contains("سوال ایک")));
            assertTrue(summaryTextAreas.stream().anyMatch(text -> text.contains("درست جواب")));
            assertTrue(summaryTextAreas.stream().anyMatch(text -> text.contains("BLEU")));
            assertTrue(summaryTextAreas.stream().anyMatch(text -> text.contains("Levenshtein")));

            button(ui, "تفصیل دیکھیں").doClick(0);
            List<String> detailLabels = labelTexts(ui);
            assertTrue(detailLabels.stream().anyMatch(text -> text.contains("سوال 1 کی تفصیل")));
            assertTrue(hasButton(ui, "مجموعی نتائج پر واپس"));

            ui.toggleQuestionDetails(4);
            List<String> fourthDetailLabels = labelTexts(ui);
            assertTrue(fourthDetailLabels.stream().anyMatch(text -> text.contains("سوال 4 کی تفصیل")));
            assertTrue(textAreaTexts(ui).stream().anyMatch(text -> text.contains("Levenshtein")));

            button(ui, "مجموعی نتائج پر واپس").doClick(0);
            assertTrue(labelTexts(ui).stream().anyMatch(text -> text.contains("مشق کے نتائج")));
            assertFalse(returned.get());

            button(ui, "باب / فہرست پر واپس جائیں").doClick(0);
            assertTrue(returned.get());
        });
    }

    @Test
    void entersErrorStateWhenResultIsNullAndStillSupportsReturn() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicBoolean returned = new AtomicBoolean(false);
            UC12ResultsUI ui = new UC12ResultsUI(null, () -> returned.set(true));

            assertTrue(labelTexts(ui).stream()
                    .anyMatch(text -> text.contains("نتائج ظاہر نہیں کیے جا سکے")));
            assertFalse(hasButton(ui, "تفصیل دیکھیں"));

            button(ui, "باب / فہرست پر واپس جائیں").doClick(0);
            assertTrue(returned.get());
        });
    }

    private UC12ResultsDTO sampleResult() {
        UC12QuestionFeedbackDTO q1 = UC12QuestionFeedbackDTO.builder()
                .questionId(1)
                .exerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE)
                .prompt("سوال ایک")
                .learnerAnswer("غلط جواب")
                .modelAnswer("درست جواب")
                .score(0.0)
                .status(QuestionResultStatusEnum.INCORRECT)
                .similarityType(UC12SimilarityTypeEnum.NONE)
                .similarityLabel("")
                .build();
        UC12QuestionFeedbackDTO q2 = UC12QuestionFeedbackDTO.builder()
                .questionId(2)
                .exerciseType(ExerciseTypeEnum.SENTENCE_COMPLETION)
                .prompt("سوال دو")
                .learnerAnswer("")
                .modelAnswer("مکمل جواب")
                .score(0.0)
                .status(QuestionResultStatusEnum.UNANSWERED)
                .similarityType(UC12SimilarityTypeEnum.NONE)
                .similarityLabel("")
                .build();
        UC12QuestionFeedbackDTO q3 = UC12QuestionFeedbackDTO.builder()
                .questionId(3)
                .exerciseType(ExerciseTypeEnum.TRANSLATION)
                .prompt("سوال تین")
                .learnerAnswer("ترجمہ")
                .modelAnswer("نمونہ ترجمہ")
                .score(70.0)
                .status(QuestionResultStatusEnum.SIMILARITY)
                .similarityType(UC12SimilarityTypeEnum.BLEU)
                .similarityLabel("مشابہت پر مبنی اسکور (BLEU — متنی مشابہت)")
                .build();
        UC12QuestionFeedbackDTO q4 = UC12QuestionFeedbackDTO.builder()
                .questionId(4)
                .exerciseType(ExerciseTypeEnum.PERSIAN_TYPING)
                .prompt("سوال چار")
                .learnerAnswer("فارسی")
                .modelAnswer("فارسی")
                .score(100.0)
                .status(QuestionResultStatusEnum.CORRECT)
                .similarityType(UC12SimilarityTypeEnum.LEVENSHTEIN)
                .similarityLabel("مشابہت پر مبنی اسکور (Levenshtein — حرفی مشابہت)")
                .build();

        return UC12ResultsDTO.builder()
                .chapterId(2)
                .overallScore(62.50)
                .questionFeedbacks(Arrays.asList(q1, q2, q3, q4))
                .correctCount(1)
                .incorrectCount(1)
                .unansweredCount(1)
                .build();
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
