
package edu.persianlearningapp.presentation;

import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import edu.persianlearningapp.business.UC11ExerciseAttemptBO;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.business.UC11ExerciseAttemptBO.Phase;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

public class UC11ExerciseAttemptUI extends JPanel {

    private static final long serialVersionUID = 1L;

    private final IUC11ExerciseAttemptBO attemptBO;
    private final Consumer<ExerciseResultDTO> resultHandler;

    private final JLabel positionLabel =
            new JLabel("", JLabel.CENTER);

    private final JLabel unansweredLabel =
            new JLabel("", JLabel.RIGHT);

    private final JPanel questionPanel =
            new JPanel(new BorderLayout(8, 8));

    private final JButton previousButton =
            new JButton("پچھلا سوال");

    private final JButton nextButton =
            new JButton("اگلا سوال");

    private final JButton submitButton =
            new JButton("مشق جمع کریں");

    private final Map<Integer, List<String>> matchingChoices =
            new HashMap<>();

    private Supplier<ExerciseResponseDTO> responseReader;

    public UC11ExerciseAttemptUI(String chapterTitle,
            IUC11ExerciseAttemptBO attemptBO,
            Consumer<ExerciseResultDTO> resultHandler) {

        this.attemptBO = attemptBO;
        this.resultHandler = resultHandler;

        setLayout(new BorderLayout(10, 10));

        setBorder(BorderFactory.createEmptyBorder(
                15, 15, 15, 15));

        JLabel heading = new JLabel(
                chapterTitle, JLabel.CENTER);

        AppStyle.heading(heading);

        JPanel header = new JPanel(
                new GridLayout(3, 1, 0, 5));

        header.add(heading);
        header.add(positionLabel);
        header.add(unansweredLabel);

        add(header, BorderLayout.NORTH);

        add(new JScrollPane(questionPanel),
                BorderLayout.CENTER);

        JPanel buttons = new JPanel();

        buttons.add(previousButton);
        buttons.add(nextButton);
        buttons.add(submitButton);

        add(buttons, BorderLayout.SOUTH);

        previousButton.addActionListener(
                e -> navigate(-1));

        nextButton.addActionListener(
                e -> navigate(1));

        submitButton.addActionListener(
                e -> submitExercise());

        renderQuestion();
    }

    private void renderQuestion() {

        questionPanel.removeAll();

        ExerciseQuestionDTO question =
                attemptBO.getCurrentQuestion();

        ExerciseResponseDTO response =
                attemptBO.getResponse(question.getQuestionId());

        JTextArea prompt = new JTextArea(
                question.getPrompt(), 3, 25);

        prompt.setEditable(false);
        prompt.setLineWrap(true);
        prompt.setWrapStyleWord(true);

        JLabel instructionLabel = new JLabel(
                getQuestionInstruction(question.getExerciseType()),
                JLabel.RIGHT);

        JPanel promptPanel = new JPanel(new BorderLayout(0, 8));

        promptPanel.add(instructionLabel, BorderLayout.NORTH);
        promptPanel.add(prompt, BorderLayout.CENTER);

        questionPanel.add(promptPanel, BorderLayout.NORTH);

        switch (question.getExerciseType()) {

        case MULTIPLE_CHOICE:

            renderMultipleChoice(
                    (UC5MultipleChoiceQuestionDTO) question,
                    response);

            break;

        case VOCABULARY_MATCHING:

            renderMatching(
                    (UC6VocabularyMatchingQuestionDTO) question,
                    response);

            break;

        case SENTENCE_COMPLETION:
        case TRANSLATION:
        case PERSIAN_TYPING:

            renderTypedAnswer(response);

            break;

        default:

            throw new BusinessException(
                    "سوال کی قسم درست نہیں ہے۔");
        }

        AppStyle.apply(this);

        refreshNavigation();

        questionPanel.revalidate();
        questionPanel.repaint();
    }
    

private String getQuestionInstruction(ExerciseTypeEnum type) {

    switch (type) {

    case MULTIPLE_CHOICE:
        return "درست جواب منتخب کریں۔";

    case VOCABULARY_MATCHING:
        return "ہر لفظ کو اس کے درست معنی سے ملائیں۔";

    case SENTENCE_COMPLETION:
        return "خالی جگہ پُر کرکے جملہ مکمل کریں۔";

    case TRANSLATION:
        return "دیے گئے متن کا ترجمہ لکھیں۔";

    case PERSIAN_TYPING:
        return "سوال کے مطابق فارسی میں جواب لکھیں۔";

    default:
        throw new BusinessException(
                "سوال کی قسم درست نہیں ہے۔");
    }
}


    private void renderMultipleChoice(
            UC5MultipleChoiceQuestionDTO question,
            ExerciseResponseDTO response) {

        JPanel optionsPanel = new JPanel();

        optionsPanel.setLayout(
                new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));

        ButtonGroup group = new ButtonGroup();

        Map<Integer, JRadioButton> buttons =
                new LinkedHashMap<>();

        List<UC5AnswerOptionDTO> options =
                new ArrayList<>(question.getOptions());

        options.sort(Comparator.comparingInt(
                UC5AnswerOptionDTO::getDisplayOrder));

        for (UC5AnswerOptionDTO option : options) {

            JRadioButton button =
                    new JRadioButton(option.getOptionText());

            int id = option.getOptionId();

            buttons.put(id, button);

            group.add(button);
            optionsPanel.add(button);

            if (Integer.valueOf(id).equals(
                    response.getSelectedOptionId())) {

                button.setSelected(true);
            }

            button.addActionListener(
                    e -> responseChanged());
        }

        JRadioButton unanswered =
                new JRadioButton("کوئی جواب منتخب نہیں");

        group.add(unanswered);
        optionsPanel.add(unanswered);

        unanswered.setSelected(
                group.getSelection() == null);

        unanswered.addActionListener(
                e -> responseChanged());

        responseReader = () -> {

            for (Map.Entry<Integer, JRadioButton> entry
                    : buttons.entrySet()) {

                if (entry.getValue().isSelected()) {

                    return ExerciseResponseDTO
                            .forMultipleChoice(entry.getKey());
                }
            }

            return ExerciseResponseDTO.unanswered();
        };

        questionPanel.add(
                optionsPanel, BorderLayout.CENTER);
    }

    private void renderMatching(
            UC6VocabularyMatchingQuestionDTO question,
            ExerciseResponseDTO response) {

        List<UC6MatchingPairDTO> pairs =
                new ArrayList<>(question.getPairs());

        pairs.sort(Comparator.comparingInt(
                UC6MatchingPairDTO::getDisplayOrder));

        List<String> choices =
                matchingChoices.get(question.getQuestionId());

        if (choices == null) {

            choices = new ArrayList<>();

            for (UC6MatchingPairDTO pair : pairs) {

                choices.add(pair.getRightText());
            }

            Collections.shuffle(choices);

            matchingChoices.put(
                    question.getQuestionId(), choices);
        }

        Map<String, String> savedPairs = new HashMap<>();

        for (ExerciseResponseDTO.MatchingPair pair
                : response.getMatchingPairs()) {

            savedPairs.put(
                    pair.getLeftText(),
                    pair.getRightText());
        }

        JPanel rows = new JPanel(
                new GridLayout(0, 2, 8, 8));

        Map<String, JComboBox<String>> selectors =
                new LinkedHashMap<>();

        rows.add(new JLabel("فارسی لفظ"));
        rows.add(new JLabel("اردو معنی"));

        for (UC6MatchingPairDTO pair : pairs) {

            String left = pair.getLeftText();

            JComboBox<String> selector =
                    new JComboBox<>();

            selector.addItem(null);

            for (String choice : choices) {

                selector.addItem(choice);
            }

            selector.setSelectedItem(
                    savedPairs.get(left));

            selectors.put(left, selector);

            rows.add(new JLabel(left));
            rows.add(selector);

            selector.addActionListener(
                    e -> responseChanged());
        }

        responseReader = () -> {

            List<ExerciseResponseDTO.MatchingPair> selected =
                    new ArrayList<>();

            for (Map.Entry<String, JComboBox<String>> entry
                    : selectors.entrySet()) {

                String right = (String) entry.getValue()
                        .getSelectedItem();

                if (right != null) {

                    selected.add(
                            new ExerciseResponseDTO.MatchingPair(
                                    entry.getKey(), right));
                }
            }

            return ExerciseResponseDTO.forMatching(selected);
        };

        JPanel matchingPanel =
                new JPanel(new BorderLayout());

        matchingPanel.add(rows, BorderLayout.NORTH);

        questionPanel.add(
                matchingPanel, BorderLayout.CENTER);
    }


private void renderTypedAnswer(
        ExerciseResponseDTO response) {

    JTextArea answer = new JTextArea(5, 25);

    answer.setLineWrap(true);
    answer.setWrapStyleWord(true);

    answer.setText(response.getTypedAnswer() == null
            ? "" : response.getTypedAnswer());

    JLabel languageLabel = new JLabel(
            "جواب فارسی یا اردو رسم الخط میں لکھیں۔",
            JLabel.RIGHT);

    ((AbstractDocument) answer.getDocument())
            .setDocumentFilter(new DocumentFilter() {

        @Override
        public void insertString(FilterBypass fb,
                int offset, String text, AttributeSet attrs)
                throws BadLocationException {

            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb,
                int offset, int length, String text,
                AttributeSet attrs)
                throws BadLocationException {

            if (!UC11ExerciseAttemptBO
                    .isAllowedTypedAnswer(text)) {

                languageLabel.setText(
                        "انگریزی یا دیگر غیر متعلقہ حروف کی اجازت نہیں ہے۔");

                return;
            }

            languageLabel.setText(
                    "جواب فارسی یا اردو رسم الخط میں لکھیں۔");

            fb.replace(offset, length, text, attrs);
        }

        @Override
        public void remove(FilterBypass fb,
                int offset, int length)
                throws BadLocationException {

            languageLabel.setText(
                    "جواب فارسی یا اردو رسم الخط میں لکھیں۔");

            fb.remove(offset, length);
        }
    });

    responseReader = () ->
            ExerciseResponseDTO.forTypedAnswer(
                    answer.getText());

    answer.getDocument().addDocumentListener(
            new DocumentListener() {

        @Override
        public void insertUpdate(DocumentEvent e) {
            responseChanged();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            responseChanged();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            responseChanged();
        }
    });

    JPanel answerPanel =
            new JPanel(new BorderLayout(0, 5));

    answerPanel.add(languageLabel, BorderLayout.NORTH);

    answerPanel.add(
            new JScrollPane(answer), BorderLayout.CENTER);

    questionPanel.add(answerPanel, BorderLayout.CENTER);
}


    private void saveCurrentResponse() {

        attemptBO.saveResponse(
                attemptBO.getCurrentQuestion().getQuestionId(),
                responseReader.get());
    }

    private void responseChanged() {

        try {

            saveCurrentResponse();

            refreshNavigation();

        } catch (BusinessException e) {

            showError(e.getMessage());
        }
    }

    private void refreshNavigation() {

        int index =
                attemptBO.getCurrentQuestionIndex();

        int count =
                attemptBO.getQuestions().size();

        boolean active =
                attemptBO.getPhase() == Phase.IN_PROGRESS;

        positionLabel.setText(
                "سوال " + (index + 1) + " / " + count);

        unansweredLabel.setText(
                "بغیر جواب سوالات: "
                + attemptBO.getUnansweredQuestionIds().size());

        previousButton.setEnabled(
                active && index > 0);

        nextButton.setEnabled(
                active && index < count - 1);

        submitButton.setEnabled(active);
    }

    private void navigate(int direction) {

        try {

            saveCurrentResponse();

            attemptBO.goToQuestion(
                    attemptBO.getCurrentQuestionIndex()
                    + direction);

            renderQuestion();

        } catch (BusinessException e) {

            showError(e.getMessage());
        }
    }

    private void submitExercise() {

        ExerciseResultDTO result;

        try {

            saveCurrentResponse();

            List<Integer> unanswered =
                    attemptBO.requestSubmission();

            String message =
                    "کیا آپ مشق جمع کرنا چاہتے ہیں؟";

            if (!unanswered.isEmpty()) {

                List<Integer> positions =
                        new ArrayList<>();

                List<ExerciseQuestionDTO> questions =
                        attemptBO.getQuestions();

                for (int i = 0; i < questions.size(); i++) {

                    if (unanswered.contains(
                            questions.get(i).getQuestionId())) {

                        positions.add(i + 1);
                    }
                }

                message += "\nبغیر جواب سوالات: "
                        + positions
                        + "\nان سوالات کے صفر نمبر ہوں گے۔";
            }

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    message,
                    "مشق جمع کرنے کی تصدیق",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (choice != JOptionPane.YES_OPTION) {

                attemptBO.cancelSubmission();

                refreshNavigation();

                return;
            }

            result = attemptBO.confirmSubmission();

        } catch (BusinessException e) {

            refreshNavigation();

            showError(e.getMessage());

            return;
        }

        disableEditor(questionPanel);

        refreshNavigation();

        resultHandler.accept(result);
    }

    private void disableEditor(Component component) {

        component.setEnabled(false);

        if (component instanceof Container) {

            for (Component child
                    : ((Container) component).getComponents()) {

                disableEditor(child);
            }
        }
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "خرابی",
                JOptionPane.ERROR_MESSAGE);
    }
}
