package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.Rectangle;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.observer.LearningEventSource;

public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    public MainFrame(IBusinessFacade businessFacade, LearningEventSource events) {
        super("فارسی سیکھنے کی ایپ");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();

        ChapterUI chapterPanel = new ChapterUI(businessFacade, events);
        tabs.addTab("ابواب کا انتظام", chapterPanel);

        StructureUI structurePanel = new StructureUI(businessFacade, events);
        tabs.addTab("اجزاء کا انتظام", structurePanel);

        ContentUI contentPanel = new ContentUI(businessFacade, events);
        tabs.addTab("تعلیمی مواد کا انتظام", contentPanel);

        GlossaryUI glossaryPanel = new GlossaryUI(businessFacade);
        tabs.addTab("لغت", glossaryPanel);

        ExerciseConfigurationUI exercisePanel =
                new ExerciseConfigurationUI(businessFacade, events);
        tabs.addTab("مشقوں کا انتخاب", exercisePanel);

        UC6VocabularyMatchingUI vocabularyMatchingPanel =
                new UC6VocabularyMatchingUI(businessFacade);
        tabs.addTab("الفاظ کا ملاپ", vocabularyMatchingPanel);

        UC5MultipleChoiceUI mcqPanel = new UC5MultipleChoiceUI(businessFacade, events);
        JScrollPane mcqScrollPane = new JScrollPane(
                new MCQScrollContent(mcqPanel),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tabs.addTab("کثیر الانتخابی سوالات", mcqScrollPane);

        UC7SentenceCompletionUI sentenceCompletionPanel =
                new UC7SentenceCompletionUI(businessFacade, events);
        tabs.addTab("جملے مکمل کریں", sentenceCompletionPanel);

        UC8TranslationUI translationPanel = new UC8TranslationUI(businessFacade);
        events.addObserver(translationPanel);
        tabs.addTab("ترجمے کے سوالات", translationPanel);
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == translationPanel) {
                translationPanel.refreshChapters();
            }
        });

        setContentPane(tabs);
        AppStyle.apply(tabs);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        setSize(900, 600);
        setLocationRelativeTo(null);
    }

    private static class MCQScrollContent extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        MCQScrollContent(UC5MultipleChoiceUI mcqPanel) {
            super(new BorderLayout());
            add(mcqPanel, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            int size = orientation == SwingConstants.VERTICAL ? visible.height : visible.width;
            return Math.max(16, size - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getParent().getWidth() >= getPreferredSize().width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
        }
    }
}