package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.business.IUC12ResultsBO;
import edu.persianlearningapp.business.UC12ResultsBO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;

public class UC12ResultsUI extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int DEFAULT_WINDOW_WIDTH = 1200;
    private static final int DEFAULT_WINDOW_HEIGHT = 750;
    private static final double SCREEN_FIT_RATIO = 0.9;
    private static final int MAX_CONTENT_WIDTH = 1120;
    private static final int CARD_GAP = 16;
    private static final int BOX_GAP = 10;
    private static final int SECTION_LABEL_INSET = 10;
    private static final float CARD_HEADING_FONT_SIZE = 26f;
    private static final float BOX_HEADER_FONT_SIZE = 22f;
    private static final float EMPTY_BOX_FONT_SIZE = 18f;

    private static final Color CARD_BORDER_COLOR = new Color(204, 182, 158);
    private static final Color DIVIDER_COLOR = new Color(216, 198, 178);
    private static final Color CORRECT_BG = new Color(220, 245, 224);
    private static final Color CORRECT_FG = new Color(27, 94, 32);
    private static final Color CORRECT_BORDER = new Color(129, 199, 132);
    private static final Color INCORRECT_BG = new Color(253, 232, 232);
    private static final Color INCORRECT_FG = new Color(183, 28, 28);
    private static final Color INCORRECT_BORDER = new Color(229, 115, 115);
    private static final Color UNANSWERED_BG = new Color(240, 240, 240);
    private static final Color UNANSWERED_FG = new Color(85, 85, 85);
    private static final Color UNANSWERED_BORDER = new Color(189, 189, 189);
    private static final Color EMPTY_TEXT_COLOR = new Color(130, 130, 130);

    private static final Map<QuestionResultStatusEnum, Color[]> BADGE_COLORS =
            new EnumMap<>(QuestionResultStatusEnum.class);
    private static final Map<QuestionResultStatusEnum, String> STATUS_LABELS =
            new EnumMap<>(QuestionResultStatusEnum.class);
    private static final Map<ExerciseTypeEnum, String> TYPE_LABELS =
            new EnumMap<>(ExerciseTypeEnum.class);

    static {
        BADGE_COLORS.put(QuestionResultStatusEnum.CORRECT,
                new Color[] { CORRECT_BG, CORRECT_FG, CORRECT_BORDER });
        BADGE_COLORS.put(QuestionResultStatusEnum.INCORRECT,
                new Color[] { INCORRECT_BG, INCORRECT_FG, INCORRECT_BORDER });
        BADGE_COLORS.put(QuestionResultStatusEnum.UNANSWERED,
                new Color[] { new Color(242, 236, 222), new Color(109, 76, 65), new Color(161, 136, 127) });
        BADGE_COLORS.put(QuestionResultStatusEnum.SIMILARITY,
                new Color[] { new Color(225, 240, 252), new Color(13, 71, 161), new Color(100, 181, 246) });

        STATUS_LABELS.put(QuestionResultStatusEnum.CORRECT, "درست");
        STATUS_LABELS.put(QuestionResultStatusEnum.INCORRECT, "غلط");
        STATUS_LABELS.put(QuestionResultStatusEnum.UNANSWERED, "بغیر جواب");
        STATUS_LABELS.put(QuestionResultStatusEnum.SIMILARITY, "مشابہت پر مبنی");

        TYPE_LABELS.put(ExerciseTypeEnum.MULTIPLE_CHOICE, "کثیر الانتخابی");
        TYPE_LABELS.put(ExerciseTypeEnum.VOCABULARY_MATCHING, "الفاظ کا ملاپ");
        TYPE_LABELS.put(ExerciseTypeEnum.SENTENCE_COMPLETION, "جملے مکمل کریں");
        TYPE_LABELS.put(ExerciseTypeEnum.TRANSLATION, "ترجمہ");
        TYPE_LABELS.put(ExerciseTypeEnum.PERSIAN_TYPING, "فارسی ٹائپنگ");
    }

    private final IUC12ResultsBO resultsBO;
    private final ExerciseResultDTO rawResult;
    private final Runnable onReturn;

    private UC12ResultsDTO preparedResults;
    private UC12ViewState currentState;

    public UC12ResultsUI(ExerciseResultDTO rawResult, Runnable onReturn) {
        this(new UC12ResultsBO(), rawResult, onReturn);
    }

    public UC12ResultsUI(IUC12ResultsBO resultsBO, ExerciseResultDTO rawResult, Runnable onReturn) {
        this.resultsBO = resultsBO;
        this.rawResult = rawResult;
        this.onReturn = onReturn;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        setState(new LoadingState());
    }

    public static void show(Component parent, ExerciseResultDTO result, Runnable onReturn) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> show(parent, result, onReturn));
            return;
        }

        Window owner = parent instanceof Window
                ? (Window) parent
                : (parent == null ? null : SwingUtilities.getWindowAncestor(parent));

        JFrame frame = new JFrame("مشق کے نتائج");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setResizable(true);
        if (owner != null && !owner.getIconImages().isEmpty()) {
            frame.setIconImages(owner.getIconImages());
        }

        Runnable returnAction = () -> {
            frame.dispose();
            if (onReturn != null) {
                onReturn.run();
            }
        };

        UC12ResultsUI resultsUI = new UC12ResultsUI(result, returnAction);
        frame.setContentPane(resultsUI);
        frame.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int width = Math.min(DEFAULT_WINDOW_WIDTH, (int) (screen.width * SCREEN_FIT_RATIO));
        int height = Math.min(DEFAULT_WINDOW_HEIGHT, (int) (screen.height * SCREEN_FIT_RATIO));
        frame.setSize(width, height);
        frame.setLocationRelativeTo(parent);
        frame.setVisible(true);
    }

    public void toggleQuestionDetails(int questionId) {
        currentState.onToggleDetails(questionId);
    }

    public void returnToChapter() {
        currentState.onReturn();
    }

    private void setState(UC12ViewState nextState) {
        if (currentState != null) {
            currentState.exit();
        }
        currentState = nextState;
        currentState.enter();
        if (currentState == nextState) {
            currentState.render();
        }
    }

    private void showView(JComponent view, Runnable postStyleHook) {
        removeAll();
        add(view, BorderLayout.CENTER);
        AppStyle.apply(this);
        if (postStyleHook != null) {
            postStyleHook.run();
        }
        revalidate();
        repaint();
    }

    private String formatScore(double score) {
        return String.format(Locale.ROOT, "%.2f%%", score);
    }

    private String formatTypeLabel(ExerciseTypeEnum type) {
        return TYPE_LABELS.getOrDefault(type, "");
    }

    private String formatStatusLabel(QuestionResultStatusEnum status) {
        return STATUS_LABELS.getOrDefault(status, "");
    }

    private String displayLearnerAnswer(UC12QuestionFeedbackDTO feedback) {
        if (feedback.getStatus() == QuestionResultStatusEnum.UNANSWERED
                || feedback.getLearnerAnswer().trim().isEmpty()) {
            return "جواب نہیں دیا گیا";
        }
        return feedback.getLearnerAnswer();
    }

    private void styleStatusBadge(JLabel badge, QuestionResultStatusEnum status) {
        Color[] palette = BADGE_COLORS.get(status);
        if (palette == null) {
            return;
        }
        badge.setOpaque(true);
        badge.setBackground(palette[0]);
        badge.setForeground(palette[1]);
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(palette[2], 2),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        badge.setFont(badge.getFont().deriveFont(20f));
    }

    private JLabel createRtlLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.RIGHT);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        label.setAlignmentX(Component.RIGHT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, SECTION_LABEL_INSET));
        return label;
    }

    private JTextArea createReadOnlyArea(String text) {
        JTextArea area = new JTextArea(text, 0, 1);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setAlignmentX(Component.RIGHT_ALIGNMENT);
        area.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        AppStyle.styleReadingText(area);
        return area;
    }

    private JScrollPane createVerticalScrollPane(ScrollablePanel content) {
        JScrollPane scrollPane = new JScrollPane(
                content,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private AnswerBreakdown categorizeAnswers(UC12QuestionFeedbackDTO feedback) {
        List<String> correctItems = new ArrayList<>();
        List<String> incorrectItems = new ArrayList<>();
        List<String> unansweredItems = new ArrayList<>();

        Map<String, String> modelPairs = parsePairs(feedback.getModelAnswer());
        boolean canSplitPairs = !modelPairs.isEmpty()
                && (feedback.getExerciseType() == ExerciseTypeEnum.VOCABULARY_MATCHING
                        || hasOnlyPairLinesOrEmpty(feedback.getLearnerAnswer()));

        if (canSplitPairs) {
            Map<String, String> learnerPairs = parsePairs(feedback.getLearnerAnswer());
            for (Map.Entry<String, String> entry : modelPairs.entrySet()) {
                String left = entry.getKey();
                String expectedRight = entry.getValue();
                if (!learnerPairs.containsKey(left)) {
                    unansweredItems.add(left + " — " + expectedRight);
                } else {
                    String actualRight = learnerPairs.get(left);
                    if (actualRight.equals(expectedRight)) {
                        correctItems.add(left + " — " + actualRight);
                    } else {
                        incorrectItems.add(left + " — " + actualRight + "  ←  صحیح: " + left + " — " + expectedRight);
                    }
                }
            }
            return new AnswerBreakdown(correctItems, incorrectItems, unansweredItems);
        }

        String learnerText = feedback.getLearnerAnswer() == null ? "" : feedback.getLearnerAnswer().trim();
        String modelText = feedback.getModelAnswer() == null ? "" : feedback.getModelAnswer().trim();
        QuestionResultStatusEnum status = feedback.getStatus();

        if (status == QuestionResultStatusEnum.CORRECT) {
            if (!learnerText.isEmpty()) {
                correctItems.add(learnerText);
            }
        } else if (status == QuestionResultStatusEnum.INCORRECT) {
            String wrongLine = learnerText.isEmpty()
                    ? "صحیح: " + modelText
                    : learnerText + "  ←  صحیح: " + modelText;
            incorrectItems.add(wrongLine);
        } else if (status == QuestionResultStatusEnum.UNANSWERED) {
            if (!modelText.isEmpty()) {
                unansweredItems.add("صحیح: " + modelText);
            }
        } else if (status == QuestionResultStatusEnum.SIMILARITY) {
            if (feedback.getScore() >= 100.0) {
                if (!learnerText.isEmpty()) {
                    correctItems.add(learnerText);
                }
            } else {
                String simWrongLine = learnerText.isEmpty()
                        ? "صحیح: " + modelText
                        : learnerText + "  ←  صحیح: " + modelText;
                incorrectItems.add(simWrongLine);
            }
        }

        return new AnswerBreakdown(correctItems, incorrectItems, unansweredItems);
    }

    private Map<String, String> parsePairs(String text) {
        Map<String, String> pairs = new LinkedHashMap<>();
        if (text == null || text.trim().isEmpty()) {
            return pairs;
        }
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = splitPairLine(trimmed);
            if (parts != null) {
                pairs.put(parts[0], parts[1]);
            }
        }
        return pairs;
    }

    private boolean hasOnlyPairLinesOrEmpty(String text) {
        if (text == null || text.trim().isEmpty()) {
            return true;
        }
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && splitPairLine(trimmed) == null) {
                return false;
            }
        }
        return true;
    }

    private String[] splitPairLine(String line) {
        int idx = line.indexOf(" — ");
        if (idx <= 0 || idx + 3 >= line.length()) {
            return null;
        }
        String left = line.substring(0, idx).trim();
        String right = line.substring(idx + 3).trim();
        if (left.isEmpty() || right.isEmpty()) {
            return null;
        }
        return new String[] { left, right };
    }

    private static class AnswerBreakdown {
        final List<String> correctItems;
        final List<String> incorrectItems;
        final List<String> unansweredItems;

        AnswerBreakdown(List<String> correctItems, List<String> incorrectItems, List<String> unansweredItems) {
            this.correctItems = correctItems;
            this.incorrectItems = incorrectItems;
            this.unansweredItems = unansweredItems;
        }
    }

    private static class ScrollablePanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        ScrollablePanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            int size = orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
            return Math.max(16, size - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private interface UC12ViewState {
        void enter();
        void exit();
        void render();
        void onToggleDetails(int questionId);
        void onReturn();
    }

    private class LoadingState implements UC12ViewState {
        @Override
        public void enter() {
            try {
                preparedResults = resultsBO.prepareResults(rawResult);
                setState(new SummaryState());
            } catch (RuntimeException e) {
                String message = e.getMessage() == null || e.getMessage().trim().isEmpty()
                        ? "نتائج لوڈ کرنے میں خرابی پیش آئی۔"
                        : e.getMessage();
                setState(new ErrorState(message));
            }
        }

        @Override
        public void exit() {
        }

        @Override
        public void render() {
            JPanel panel = new JPanel(new BorderLayout());
            JLabel loadingLabel = new JLabel("نتائج لوڈ ہو رہے ہیں...", JLabel.CENTER);
            AppStyle.heading(loadingLabel);
            panel.add(loadingLabel, BorderLayout.CENTER);
            showView(panel, null);
        }

        @Override
        public void onToggleDetails(int questionId) {
        }

        @Override
        public void onReturn() {
            setState(new ReturningState());
        }
    }

    private class SummaryState implements UC12ViewState {
        @Override
        public void enter() {
        }

        @Override
        public void exit() {
        }

        @Override
        public void render() {
            JPanel root = new JPanel(new BorderLayout(10, 12));

            JPanel header = new JPanel(new GridLayout(3, 1, 0, 6));
            JLabel heading = new JLabel("مشق کے نتائج اور اصلاحی رہنمائی", JLabel.CENTER);
            AppStyle.heading(heading);
            header.add(heading);

            JLabel overallLabel = new JLabel(
                    "مجموعی اسکور: " + formatScore(preparedResults.getOverallScore()),
                    JLabel.CENTER);
            header.add(overallLabel);

            String countsText = String.format(
                    "کل سوالات: %d  |  درست: %d  |  غلط: %d  |  بغیر جواب: %d",
                    preparedResults.getQuestionFeedbacks().size(),
                    preparedResults.getCorrectCount(),
                    preparedResults.getIncorrectCount(),
                    preparedResults.getUnansweredCount());
            JLabel countsLabel = new JLabel(countsText, JLabel.CENTER);
            header.add(countsLabel);
            root.add(header, BorderLayout.NORTH);

            ScrollablePanel viewportContent = new ScrollablePanel();
            JPanel centeredColumn = new JPanel();
            centeredColumn.setLayout(new BoxLayout(centeredColumn, BoxLayout.Y_AXIS));
            centeredColumn.setAlignmentX(Component.CENTER_ALIGNMENT);
            centeredColumn.setMaximumSize(new Dimension(MAX_CONTENT_WIDTH, Integer.MAX_VALUE));
            centeredColumn.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

            List<Runnable> postStyleHooks = new ArrayList<>();
            List<UC12QuestionFeedbackDTO> feedbacks = preparedResults.getQuestionFeedbacks();
            for (int i = 0; i < feedbacks.size(); i++) {
                UC12QuestionFeedbackDTO feedback = feedbacks.get(i);
                JPanel card = createQuestionCard(i + 1, feedback, postStyleHooks);
                centeredColumn.add(card);
                if (i < feedbacks.size() - 1) {
                    centeredColumn.add(Box.createVerticalStrut(CARD_GAP));
                }
            }
            viewportContent.add(centeredColumn);

            root.add(createVerticalScrollPane(viewportContent), BorderLayout.CENTER);

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
            JButton returnButton = new JButton("باب / فہرست پر واپس جائیں");
            returnButton.addActionListener(e -> returnToChapter());
            footer.add(returnButton);
            root.add(footer, BorderLayout.SOUTH);

            showView(root, () -> {
                for (Runnable hook : postStyleHooks) {
                    hook.run();
                }
            });
        }

        private JPanel createQuestionCard(int position,
                UC12QuestionFeedbackDTO feedback, List<Runnable> postStyleHooks) {
            JPanel card = new JPanel(new BorderLayout(8, 10)) {
                private static final long serialVersionUID = 1L;

                @Override
                public Dimension getMaximumSize() {
                    Dimension pref = getPreferredSize();
                    return new Dimension(Integer.MAX_VALUE, pref.height);
                }
            };
            card.setAlignmentX(Component.RIGHT_ALIGNMENT);
            card.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(CARD_BORDER_COLOR, 1),
                    BorderFactory.createEmptyBorder(12, 14, 12, 14)));

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            header.setAlignmentX(Component.RIGHT_ALIGNMENT);
            header.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            header.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER_COLOR),
                    BorderFactory.createEmptyBorder(0, 0, 8, 0)));

            JLabel statusBadge = new JLabel(formatStatusLabel(feedback.getStatus()), SwingConstants.RIGHT);
            statusBadge.setHorizontalAlignment(SwingConstants.RIGHT);
            JLabel scoreLabel = new JLabel("اسکور: " + formatScore(feedback.getScore()), SwingConstants.RIGHT);
            scoreLabel.setHorizontalAlignment(SwingConstants.RIGHT);

            JPanel badgeAndScore = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
            badgeAndScore.setOpaque(false);
            badgeAndScore.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            badgeAndScore.add(statusBadge);
            badgeAndScore.add(scoreLabel);

            JLabel titleLabel = new JLabel(
                    "سوال " + position + " — " + formatTypeLabel(feedback.getExerciseType()),
                    SwingConstants.CENTER);
            titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

            JPanel spacer = new JPanel();
            spacer.setOpaque(false);

            postStyleHooks.add(() -> {
                titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, CARD_HEADING_FONT_SIZE));
                styleStatusBadge(statusBadge, feedback.getStatus());
                header.setOpaque(false);
                badgeAndScore.setOpaque(false);
                spacer.setOpaque(false);
                spacer.setPreferredSize(badgeAndScore.getPreferredSize());
            });

            header.add(badgeAndScore, BorderLayout.LINE_START);
            header.add(titleLabel, BorderLayout.CENTER);
            header.add(spacer, BorderLayout.LINE_END);
            card.add(header, BorderLayout.NORTH);

            JPanel body = new JPanel();
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.setAlignmentX(Component.RIGHT_ALIGNMENT);
            body.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

            body.add(createRtlLabel("سوال:"));
            body.add(createReadOnlyArea(feedback.getPrompt()));
            body.add(Box.createVerticalStrut(10));

            AnswerBreakdown breakdown = categorizeAnswers(feedback);
            JPanel boxesRow = new JPanel(new GridLayout(1, 3, BOX_GAP, BOX_GAP));
            boxesRow.setAlignmentX(Component.RIGHT_ALIGNMENT);
            boxesRow.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

            boxesRow.add(createBreakdownBox("درست", breakdown.correctItems,
                    CORRECT_BG, CORRECT_FG, CORRECT_BORDER, postStyleHooks));
            boxesRow.add(createBreakdownBox("غلط", breakdown.incorrectItems,
                    INCORRECT_BG, INCORRECT_FG, INCORRECT_BORDER, postStyleHooks));
            boxesRow.add(createBreakdownBox("بغیر جواب", breakdown.unansweredItems,
                    UNANSWERED_BG, UNANSWERED_FG, UNANSWERED_BORDER, postStyleHooks));

            body.add(boxesRow);
            body.add(Box.createVerticalStrut(10));

            if (!feedback.getSimilarityLabel().isEmpty()) {
                body.add(createReadOnlyArea(feedback.getSimilarityLabel()));
                body.add(Box.createVerticalStrut(6));
            }

            body.add(createRtlLabel("درست / نمونہ جواب:"));
            body.add(createReadOnlyArea(feedback.getModelAnswer()));

            card.add(body, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            actions.setAlignmentX(Component.RIGHT_ALIGNMENT);
            actions.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            JButton detailButton = new JButton("تفصیل دیکھیں");
            detailButton.addActionListener(e -> toggleQuestionDetails(feedback.getQuestionId()));
            actions.add(detailButton);
            card.add(actions, BorderLayout.SOUTH);

            return card;
        }

        private JPanel createBreakdownBox(String title, List<String> items,
                Color headerBg, Color headerFg, Color borderColor, List<Runnable> postStyleHooks) {
            JPanel box = new JPanel(new BorderLayout(4, 6));
            box.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            box.setBorder(BorderFactory.createLineBorder(borderColor, 1));

            JPanel headerStrip = new JPanel(new BorderLayout());
            headerStrip.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            headerStrip.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            JLabel headerLabel = new JLabel(title + " (" + items.size() + ")", SwingConstants.RIGHT);
            headerLabel.setHorizontalAlignment(SwingConstants.RIGHT);
            headerStrip.add(headerLabel, BorderLayout.CENTER);
            box.add(headerStrip, BorderLayout.NORTH);

            JPanel itemsPanel = new JPanel();
            itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS));
            itemsPanel.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            itemsPanel.setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));

            if (items.isEmpty()) {
                JLabel emptyLabel = new JLabel("کوئی نہیں", SwingConstants.CENTER);
                emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
                emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                itemsPanel.add(emptyLabel);
                postStyleHooks.add(() -> {
                    emptyLabel.setForeground(EMPTY_TEXT_COLOR);
                    emptyLabel.setFont(emptyLabel.getFont().deriveFont(EMPTY_BOX_FONT_SIZE));
                });
            } else {
                for (int i = 0; i < items.size(); i++) {
                    itemsPanel.add(createReadOnlyArea(items.get(i)));
                    if (i < items.size() - 1) {
                        itemsPanel.add(Box.createVerticalStrut(4));
                    }
                }
            }

            postStyleHooks.add(() -> {
                headerStrip.setOpaque(true);
                headerStrip.setBackground(headerBg);
                headerLabel.setForeground(headerFg);
                headerLabel.setFont(headerLabel.getFont().deriveFont(Font.BOLD, BOX_HEADER_FONT_SIZE));
            });

            box.add(itemsPanel, BorderLayout.CENTER);
            return box;
        }

        @Override
        public void onToggleDetails(int questionId) {
            setState(new DetailState(questionId));
        }

        @Override
        public void onReturn() {
            setState(new ReturningState());
        }
    }

    private class DetailState implements UC12ViewState {
        private final int questionId;

        DetailState(int questionId) {
            this.questionId = questionId;
        }

        @Override
        public void enter() {
        }

        @Override
        public void exit() {
        }

        @Override
        public void render() {
            UC12QuestionFeedbackDTO target = null;
            int position = 0;
            for (int i = 0; i < preparedResults.getQuestionFeedbacks().size(); i++) {
                UC12QuestionFeedbackDTO item = preparedResults.getQuestionFeedbacks().get(i);
                if (item.getQuestionId() == questionId) {
                    target = item;
                    position = i + 1;
                    break;
                }
            }

            if (target == null) {
                setState(new ErrorState("منتخب سوال کا نتیجہ دستیاب نہیں ہے۔"));
                return;
            }

            final UC12QuestionFeedbackDTO feedback = target;
            JPanel root = new JPanel(new BorderLayout(10, 12));

            JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
            JLabel heading = new JLabel(
                    "سوال " + position + " کی تفصیل — " + formatTypeLabel(feedback.getExerciseType()),
                    JLabel.CENTER);
            AppStyle.heading(heading);
            header.add(heading);

            JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
            JLabel scoreLabel = new JLabel("اسکور: " + formatScore(feedback.getScore()));
            JLabel statusBadge = new JLabel(formatStatusLabel(feedback.getStatus()));
            statusRow.add(scoreLabel);
            statusRow.add(statusBadge);
            header.add(statusRow);
            root.add(header, BorderLayout.NORTH);

            ScrollablePanel viewportContent = new ScrollablePanel();
            JPanel centeredColumn = new JPanel();
            centeredColumn.setLayout(new BoxLayout(centeredColumn, BoxLayout.Y_AXIS));
            centeredColumn.setAlignmentX(Component.CENTER_ALIGNMENT);
            centeredColumn.setMaximumSize(new Dimension(MAX_CONTENT_WIDTH, Integer.MAX_VALUE));
            centeredColumn.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

            if (!feedback.getSimilarityLabel().isEmpty()) {
                centeredColumn.add(createReadOnlyArea(feedback.getSimilarityLabel()));
                String note = feedback.getSimilarityType() == UC12SimilarityTypeEnum.BLEU
                        ? "یہ متنی مشابہت کا اسکور ہے، حتمی معنوی درستگی کا فیصلہ نہیں۔"
                        : "یہ حرفی مشابہت (Levenshtein) کی بنیاد پر حساب کیا گیا اسکور ہے۔";
                centeredColumn.add(createReadOnlyArea(note));
                centeredColumn.add(Box.createVerticalStrut(10));
            }

            centeredColumn.add(createRtlLabel("سوال:"));
            centeredColumn.add(createReadOnlyArea(feedback.getPrompt()));
            centeredColumn.add(Box.createVerticalStrut(10));

            centeredColumn.add(createRtlLabel("آپ کا جواب:"));
            JTextArea learnerArea = createReadOnlyArea(displayLearnerAnswer(feedback));
            centeredColumn.add(learnerArea);
            centeredColumn.add(Box.createVerticalStrut(10));

            centeredColumn.add(createRtlLabel("درست / نمونہ جواب:"));
            centeredColumn.add(createReadOnlyArea(feedback.getModelAnswer()));

            viewportContent.add(centeredColumn);
            root.add(createVerticalScrollPane(viewportContent), BorderLayout.CENTER);

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
            JButton backToSummaryButton = new JButton("مجموعی نتائج پر واپس");
            backToSummaryButton.addActionListener(e -> toggleQuestionDetails(questionId));
            JButton returnButton = new JButton("باب / فہرست پر واپس جائیں");
            returnButton.addActionListener(e -> returnToChapter());
            footer.add(backToSummaryButton);
            footer.add(returnButton);
            root.add(footer, BorderLayout.SOUTH);

            showView(root, () -> {
                styleStatusBadge(statusBadge, feedback.getStatus());
                if (feedback.getStatus() == QuestionResultStatusEnum.UNANSWERED) {
                    learnerArea.setForeground(new Color(121, 85, 72));
                }
            });
        }

        @Override
        public void onToggleDetails(int targetQuestionId) {
            if (targetQuestionId == this.questionId) {
                setState(new SummaryState());
            } else {
                setState(new DetailState(targetQuestionId));
            }
        }

        @Override
        public void onReturn() {
            setState(new ReturningState());
        }
    }

    private class ErrorState implements UC12ViewState {
        private final String errorMessage;

        ErrorState(String errorMessage) {
            this.errorMessage = errorMessage == null ? "نتائج ظاہر نہیں کیے جا سکے۔" : errorMessage;
        }

        @Override
        public void enter() {
        }

        @Override
        public void exit() {
        }

        @Override
        public void render() {
            JPanel root = new JPanel(new BorderLayout(10, 12));

            JLabel heading = new JLabel("نتائج ظاہر نہیں کیے جا سکے", JLabel.CENTER);
            AppStyle.heading(heading);
            root.add(heading, BorderLayout.NORTH);

            JLabel messageLabel = new JLabel(errorMessage, JLabel.CENTER);
            root.add(messageLabel, BorderLayout.CENTER);

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
            JButton returnButton = new JButton("باب / فہرست پر واپس جائیں");
            returnButton.addActionListener(e -> returnToChapter());
            footer.add(returnButton);
            root.add(footer, BorderLayout.SOUTH);

            showView(root, null);
        }

        @Override
        public void onToggleDetails(int questionId) {
        }

        @Override
        public void onReturn() {
            setState(new ReturningState());
        }
    }

    private class ReturningState implements UC12ViewState {
        @Override
        public void enter() {
            if (onReturn != null) {
                onReturn.run();
            }
        }

        @Override
        public void exit() {
        }

        @Override
        public void render() {
        }

        @Override
        public void onToggleDetails(int questionId) {
        }

        @Override
        public void onReturn() {
        }
    }
}
