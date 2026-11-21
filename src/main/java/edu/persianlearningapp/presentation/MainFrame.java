package edu.persianlearningapp.presentation;

import java.awt.ComponentOrientation;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.UC7SentenceCompletionBO;
import edu.persianlearningapp.observer.LearningEventSource;

public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public MainFrame(IBusinessFacade businessFacade, LearningEventSource events,
            UC7SentenceCompletionBO sentenceCompletionBO) {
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

        UC5MultipleChoiceUI mcqPanel = new UC5MultipleChoiceUI(businessFacade, events);
        tabs.addTab("کثیر الانتخابی سوالات", mcqPanel);

        UC7SentenceCompletionUI sentenceCompletionPanel =
                new UC7SentenceCompletionUI(businessFacade, sentenceCompletionBO, events);
        tabs.addTab("جملے مکمل کریں", sentenceCompletionPanel);

        setContentPane(tabs);
        AppStyle.apply(tabs);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        setSize(900, 600);
        setLocationRelativeTo(null);
    }
}