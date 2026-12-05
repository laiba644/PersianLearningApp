package edu.persianlearningapp.presentation;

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
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;

public class UC11ExerciseAttemptUI extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String UNKNOWN_SUBMISSION_STATUS = "پچھلی کوشش کا نتیجہ معلوم نہیں ہو سکا۔";

    interface DialogPrompter {
        int confirm(Component parent, String message, String title, int optionType, int messageType);
        void showMessage(Component parent, String message, String title, int messageType);
        int showOption(Component parent, String message, String title, int messageType, Object[] options);
    }

    private static final DialogPrompter DEFAULT_PROMPTER = new DialogPrompter() {
        @Override
        public int confirm(Component parent, String message, String title, int optionType, int messageType) {
            return JOptionPane.showConfirmDialog(parent, message, title, optionType, messageType);
        }

        @Override
        public void showMessage(Component parent, String message, String title, int messageType) {
            JOptionPane.showMessageDialog(parent, message, title, messageType);
        }

        @Override
        public int showOption(Component parent, String message, String title, int messageType, Object[] options) {
            return JOptionPane.showOptionDialog(parent, message, title,
                    JOptionPane.YES_NO_OPTION, messageType, null, options, options[0]);
        }
    };

    private final UC11ExerciseSession session;
    private final IClientBusinessFacade businessFacade;
    private final Consumer<UC12ResultsDTO> resultHandler;
    private final DialogPrompter prompter;

    private final JLabel positionLabel = new JLabel("", JLabel.CENTER);
    private final JLabel unansweredLabel = new JLabel("", JLabel.RIGHT);
    private final JLabel statusLabel = new JLabel(" ", JLabel.CENTER);
    private final JPanel questionPanel = new JPanel(new BorderLayout(8, 8));
    private final JButton previousButton = new JButton("پچھلا سوال");
    private final JButton nextButton = new JButton("اگلا سوال");
    private final JButton submitButton = new JButton("مشق جمع کریں");

    private final Map<Integer, List<ExerciseChoiceDTO>> matchingChoices = new HashMap<>();

    private Supplier<Runnable> responseSaver;
    private boolean submitting;
    private boolean submissionOutcomeUnknown;
    private boolean closed;

    public UC11ExerciseAttemptUI(ExercisePresentationDTO presentation,
            IClientBusinessFacade businessFacade,
            Consumer<UC12ResultsDTO> resultHandler) {
        this(new UC11ExerciseSession(presentation), businessFacade, resultHandler);
    }

    UC11ExerciseAttemptUI(UC11ExerciseSession session,
            IClientBusinessFacade businessFacade,
            Consumer<UC12ResultsDTO> resultHandler) {
        this(session, businessFacade, resultHandler, DEFAULT_PROMPTER);
    }

    UC11ExerciseAttemptUI(UC11ExerciseSession session,
            IClientBusinessFacade businessFacade,
            Consumer<UC12ResultsDTO> resultHandler,
            DialogPrompter prompter) {

        this.session = Objects.requireNonNull(session, "session");
        this.businessFacade = Objects.requireNonNull(businessFacade, "businessFacade");
        this.resultHandler = Objects.requireNonNull(resultHandler, "resultHandler");
        this.prompter = Objects.requireNonNull(prompter, "prompter");

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel heading = new JLabel(session.getChapterTitle(), JLabel.CENTER);
        AppStyle.heading(heading);

        JPanel header = new JPanel(new GridLayout(4, 1, 0, 5));
        header.add(heading);
        header.add(positionLabel);
        header.add(unansweredLabel);
        header.add(statusLabel);
        add(header, BorderLayout.NORTH);

        add(new JScrollPane(questionPanel), BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.add(previousButton);
        buttons.add(nextButton);
        buttons.add(submitButton);
        add(buttons, BorderLayout.SOUTH);

        previousButton.addActionListener(e -> navigate(-1));
        nextButton.addActionListener(e -> navigate(1));
        submitButton.addActionListener(e -> submitExercise());

        renderQuestion();
    }

    public void markClosed() {
        this.closed = true;
    }

    private void renderQuestion() {
        questionPanel.removeAll();

        ExerciseQuestionPresentationDTO question = session.getCurrentQuestion();
        ExerciseQuestionSubmissionDTO response = session.getResponse(question.getQuestionId());

        JTextArea prompt = new JTextArea(question.getPrompt(), 3, 25);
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
            renderMultipleChoice(question, response);
            break;
        case VOCABULARY_MATCHING:
            renderMatching(question, response);
            break;
        case SENTENCE_COMPLETION:
        case TRANSLATION:
        case PERSIAN_TYPING:
            renderTypedAnswer(question, response);
            break;
        default:
            throw new IllegalArgumentException("سوال کی قسم درست نہیں ہے۔");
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
            throw new IllegalArgumentException("سوال کی قسم درست نہیں ہے۔");
        }
    }

    private void renderMultipleChoice(
            ExerciseQuestionPresentationDTO question,
            ExerciseQuestionSubmissionDTO response) {

        JPanel optionsPanel = new JPanel();
        optionsPanel.setLayout(new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));

        ButtonGroup group = new ButtonGroup();
        Map<Integer, JRadioButton> buttons = new LinkedHashMap<>();

        List<ExerciseChoiceDTO> options = new ArrayList<>(question.getOptions());
        options.sort(Comparator.comparingInt(ExerciseChoiceDTO::getChoiceId));

        for (ExerciseChoiceDTO option : options) {
            JRadioButton button = new JRadioButton(option.getText());
            int id = option.getChoiceId();
            buttons.put(id, button);
            group.add(button);
            optionsPanel.add(button);

            if (Integer.valueOf(id).equals(response.getSelectedOptionId())) {
                button.setSelected(true);
            }
            button.addActionListener(e -> responseChanged());
        }

        JRadioButton unanswered = new JRadioButton("کوئی جواب منتخب نہیں");
        group.add(unanswered);
        optionsPanel.add(unanswered);
        unanswered.setSelected(group.getSelection() == null);
        unanswered.addActionListener(e -> responseChanged());

        int questionId = question.getQuestionId();
        responseSaver = () -> () -> {
            for (Map.Entry<Integer, JRadioButton> entry : buttons.entrySet()) {
                if (entry.getValue().isSelected()) {
                    session.saveMultipleChoiceResponse(questionId, entry.getKey());
                    return;
                }
            }
            session.clearResponse(questionId);
        };

        questionPanel.add(optionsPanel, BorderLayout.CENTER);
    }

    private void renderMatching(
            ExerciseQuestionPresentationDTO question,
            ExerciseQuestionSubmissionDTO response) {

        List<ExerciseChoiceDTO> leftChoices = question.getLeftChoices();
        List<ExerciseChoiceDTO> choices = matchingChoices.get(question.getQuestionId());
        if (choices == null) {
            choices = new ArrayList<>(question.getRightChoices());
            Collections.shuffle(choices);
            matchingChoices.put(question.getQuestionId(), choices);
        }

        Map<Integer, Integer> savedPairs = new HashMap<>();
        for (ExerciseQuestionSubmissionDTO.MatchingPair pair : response.getMatchingPairs()) {
            savedPairs.put(pair.getLeftChoiceId(), pair.getRightChoiceId());
        }

        JPanel rows = new JPanel(new GridLayout(0, 2, 8, 8));
        Map<Integer, JComboBox<ExerciseChoiceDTO>> selectors = new LinkedHashMap<>();

        rows.add(new JLabel("فارسی لفظ"));
        rows.add(new JLabel("اردو معنی"));

        for (ExerciseChoiceDTO left : leftChoices) {
            JComboBox<ExerciseChoiceDTO> selector = new JComboBox<>();
            selector.setRenderer(new DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;

                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value,
                        int index, boolean isSelected, boolean cellHasFocus) {
                    String text = value instanceof ExerciseChoiceDTO
                            ? ((ExerciseChoiceDTO) value).getText()
                            : "";
                    return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
                }
            });
            selector.addItem(null);

            Integer savedRightId = savedPairs.get(left.getChoiceId());
            ExerciseChoiceDTO selectedChoice = null;
            for (ExerciseChoiceDTO choice : choices) {
                selector.addItem(choice);
                if (savedRightId != null && savedRightId == choice.getChoiceId()) {
                    selectedChoice = choice;
                }
            }
            selector.setSelectedItem(selectedChoice);
            selectors.put(left.getChoiceId(), selector);

            rows.add(new JLabel(left.getText()));
            rows.add(selector);
            selector.addActionListener(e -> responseChanged());
        }

        int questionId = question.getQuestionId();
        responseSaver = () -> () -> {
            List<ExerciseQuestionSubmissionDTO.MatchingPair> selected = new ArrayList<>();
            for (Map.Entry<Integer, JComboBox<ExerciseChoiceDTO>> entry : selectors.entrySet()) {
                ExerciseChoiceDTO right = (ExerciseChoiceDTO) entry.getValue().getSelectedItem();
                if (right != null) {
                    selected.add(new ExerciseQuestionSubmissionDTO.MatchingPair(
                            entry.getKey(), right.getChoiceId()));
                }
            }
            session.saveMatchingResponse(questionId, selected);
        };

        JPanel matchingPanel = new JPanel(new BorderLayout());
        matchingPanel.add(rows, BorderLayout.NORTH);
        questionPanel.add(matchingPanel, BorderLayout.CENTER);
    }

    private void renderTypedAnswer(
            ExerciseQuestionPresentationDTO question,
            ExerciseQuestionSubmissionDTO response) {

        JTextArea answer = new JTextArea(5, 25);
        answer.setLineWrap(true);
        answer.setWrapStyleWord(true);
        answer.setText(response.getTypedAnswer() == null ? "" : response.getTypedAnswer());

        JLabel languageLabel = new JLabel(
                "جواب فارسی یا اردو رسم الخط میں لکھیں۔",
                JLabel.RIGHT);

        ((AbstractDocument) answer.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb,
                    int offset, String text, AttributeSet attrs)
                    throws BadLocationException {
                replace(fb, offset, 0, text, attrs);
            }

            @Override
            public void replace(FilterBypass fb,
                    int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (!isAllowedTypedAnswer(text)) {
                    languageLabel.setText(
                            "انگریزی یا دیگر غیر متعلقہ حروف کی اجازت نہیں ہے۔");
                    return;
                }
                languageLabel.setText("جواب فارسی یا اردو رسم الخط میں لکھیں۔");
                fb.replace(offset, length, text, attrs);
            }

            @Override
            public void remove(FilterBypass fb, int offset, int length)
                    throws BadLocationException {
                languageLabel.setText("جواب فارسی یا اردو رسم الخط میں لکھیں۔");
                fb.remove(offset, length);
            }
        });

        int questionId = question.getQuestionId();
        responseSaver = () -> () -> session.saveTypedResponse(questionId, answer.getText());

        answer.getDocument().addDocumentListener(new DocumentListener() {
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

        JPanel answerPanel = new JPanel(new BorderLayout(0, 5));
        answerPanel.add(languageLabel, BorderLayout.NORTH);
        answerPanel.add(new JScrollPane(answer), BorderLayout.CENTER);
        questionPanel.add(answerPanel, BorderLayout.CENTER);
    }

    private void saveCurrentResponse() {
        if (responseSaver != null) {
            responseSaver.get().run();
        }
    }

    private void responseChanged() {
        if (submitting || session.isSubmitted() || session.isConfirmingSubmission()) {
            return;
        }
        try {
            saveCurrentResponse();
            refreshNavigation();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void refreshNavigation() {
        int index = session.getCurrentQuestionIndex();
        int count = session.getQuestionCount();
        boolean active = !submitting
                && !session.isSubmitted()
                && !session.isConfirmingSubmission();

        positionLabel.setText("سوال " + (index + 1) + " / " + count);
        unansweredLabel.setText(
                "بغیر جواب سوالات: " + session.getUnansweredQuestionIds().size());
        String idleStatus = submissionOutcomeUnknown ? UNKNOWN_SUBMISSION_STATUS : " ";
        statusLabel.setText(submitting ? "مشق جمع کرائی جا رہی ہے..." : idleStatus);

        previousButton.setEnabled(active && index > 0);
        nextButton.setEnabled(active && index < count - 1);
        submitButton.setEnabled(active);
    }

    private void navigate(int direction) {
        if (submitting) {
            return;
        }
        try {
            saveCurrentResponse();
            session.goToQuestion(session.getCurrentQuestionIndex() + direction);
            renderQuestion();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void submitExercise() {
        if (submitting) {
            return;
        }

        ExerciseSubmissionDTO submission;
        try {
            saveCurrentResponse();
            List<Integer> unanswered = session.requestSubmission();
            String message = submissionOutcomeUnknown
                    ? UNKNOWN_SUBMISSION_STATUS + " کیا آپ مشق دوبارہ جمع کرنا چاہتے ہیں؟"
                    : "کیا آپ مشق جمع کرنا چاہتے ہیں؟";

            if (!unanswered.isEmpty()) {
                List<Integer> positions = new ArrayList<>();
                List<ExerciseQuestionPresentationDTO> questions = session.getQuestions();
                for (int i = 0; i < questions.size(); i++) {
                    if (unanswered.contains(questions.get(i).getQuestionId())) {
                        positions.add(i + 1);
                    }
                }
                message += "\nبغیر جواب سوالات: "
                        + positions
                        + "\nان سوالات کے صفر نمبر ہوں گے۔";
            }

            int choice = prompter.confirm(
                    this,
                    message,
                    "مشق جمع کرنے کی تصدیق",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (choice != JOptionPane.YES_OPTION) {
                session.cancelSubmission();
                refreshNavigation();
                return;
            }

            submission = session.buildSubmission();
        } catch (RuntimeException e) {
            session.reopenAfterFailedSubmit();
            refreshNavigation();
            showError(e.getMessage());
            return;
        }

        setSubmittingState(true);

        SwingWorker<UC12ResultsDTO, Void> worker = new SwingWorker<UC12ResultsDTO, Void>() {
            @Override
            protected UC12ResultsDTO doInBackground() {
                return businessFacade.submitExercise(submission);
            }

            @Override
            protected void done() {
                if (closed) {
                    return;
                }
                try {
                    UC12ResultsDTO result = get();
                    submitting = false;
                    submissionOutcomeUnknown = false;
                    disableEditor(questionPanel);
                    refreshNavigation();
                    resultHandler.accept(result);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    handleSubmitFailure(new RemoteAccessException(
                            Category.UNKNOWN_OUTCOME,
                            "مشق جمع کرانے کا عمل منقطع ہو گیا۔"));
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof RemoteAccessException) {
                        handleSubmitFailure((RemoteAccessException) cause);
                    } else {
                        handleSubmitFailure(new RemoteAccessException(
                                Category.SERVER,
                                "مشق جمع نہیں کرائی جا سکی۔"));
                    }
                }
            }
        };
        worker.execute();
    }

    private void handleSubmitFailure(RemoteAccessException ex) {
        boolean unknown = ex.getCategory() == Category.UNKNOWN_OUTCOME;
        submissionOutcomeUnknown = submissionOutcomeUnknown || unknown;
        session.reopenAfterFailedSubmit();
        setSubmittingState(false);

        String message = unknown
                ? UNKNOWN_SUBMISSION_STATUS + " دوبارہ جڑنے کے بعد خود فیصلہ کریں کہ مشق دوبارہ جمع کرانی ہے یا نہیں۔"
                : ex.getMessage();
        Object[] options = { "دوبارہ جڑیں", "بند کریں" };
        int choice = prompter.showOption(
                this,
                message + "\nآپ کے تمام جوابات محفوظ ہیں۔",
                unknown ? "غیر یقینی نتیجہ" : "خرابی",
                unknown ? JOptionPane.WARNING_MESSAGE : JOptionPane.ERROR_MESSAGE,
                options);
        if (choice == JOptionPane.YES_OPTION) {
            reconnectGateway();
        }
    }

    private void reconnectGateway() {
        setSubmittingState(true);
        statusLabel.setText("سرور سے دوبارہ رابطہ کیا جا رہا ہے...");
        SwingWorker<Void, Void> reconnectWorker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                businessFacade.reconnect();
                return null;
            }

            @Override
            protected void done() {
                if (closed) {
                    return;
                }
                setSubmittingState(false);
                try {
                    get();
                    statusLabel.setText("رابطہ بحال ہو گیا۔ " + (submissionOutcomeUnknown
                            ? UNKNOWN_SUBMISSION_STATUS : "اب آپ دوبارہ مشق جمع کرا سکتے ہیں۔"));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("رابطہ بحال نہیں ہو سکا۔");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String msg = cause instanceof RemoteAccessException
                            ? cause.getMessage()
                            : "سرور سے دوبارہ رابطہ نہیں ہو سکا۔";
                    showError(msg);
                }
            }
        };
        reconnectWorker.execute();
    }

    private void setSubmittingState(boolean busy) {
        this.submitting = busy;
        setEditorEnabled(questionPanel, !busy);
        refreshNavigation();
    }

    private void setEditorEnabled(Component component, boolean enabled) {
        component.setEnabled(enabled);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                setEditorEnabled(child, enabled);
            }
        }
    }

    private void disableEditor(Component component) {
        setEditorEnabled(component, false);
    }

    private void showError(String message) {
        prompter.showMessage(
                this,
                message,
                "خرابی",
                JOptionPane.ERROR_MESSAGE);
    }

    static boolean isAllowedTypedAnswer(String text) {
        return text == null || text.codePoints().allMatch(cp -> {
            int category = Character.getType(cp);
            Character.UnicodeScript script = Character.UnicodeScript.of(cp);
            if (Character.isLetter(cp)) {
                return script == Character.UnicodeScript.ARABIC;
            }
            if (category == Character.NON_SPACING_MARK
                    || category == Character.COMBINING_SPACING_MARK
                    || category == Character.ENCLOSING_MARK) {
                return script == Character.UnicodeScript.ARABIC
                        || script == Character.UnicodeScript.INHERITED;
            }
            return Character.isDigit(cp)
                    || Character.isWhitespace(cp)
                    || Character.isSpaceChar(cp)
                    || cp == 0x200C || cp == 0x200D
                    || category == Character.CONNECTOR_PUNCTUATION
                    || category == Character.DASH_PUNCTUATION
                    || category == Character.START_PUNCTUATION
                    || category == Character.END_PUNCTUATION
                    || category == Character.INITIAL_QUOTE_PUNCTUATION
                    || category == Character.FINAL_QUOTE_PUNCTUATION
                    || category == Character.OTHER_PUNCTUATION;
        });
    }
}
