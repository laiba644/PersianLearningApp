package edu.persianlearningapp.presentation;

import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.Font;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.UC7SentenceCompletionBO;
import edu.persianlearningapp.observer.LearningEventSource;

public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public MainFrame(IBusinessFacade businessFacade,LearningEventSource events , UC7SentenceCompletionBO sentenceCompletionBO)  {
        super("فارسی سیکھنے کی ایپ");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Main navigation tabs
        JTabbedPane tabs = new JTabbedPane();

        // Existing chapter management screen
        ChapterUI chapterPanel =new ChapterUI(businessFacade, events);

        tabs.addTab("ابواب کا انتظام", chapterPanel);

        // Chapter components management screen
        StructureUI structurePanel = new StructureUI(businessFacade, events);

        tabs.addTab("اجزاء کا انتظام", structurePanel);
        
     //UC3
        ContentUI contentPanel =new ContentUI(businessFacade, events);

        tabs.addTab("تعلیمی مواد کا انتظام", contentPanel);

        // Glossary management screen (UC-04)
        GlossaryUI glossaryPanel = new GlossaryUI(businessFacade);

        
        tabs.addTab("لغت", glossaryPanel);

        ExerciseConfigurationUI exercisePanel = new ExerciseConfigurationUI(businessFacade, events);
        tabs.addTab("مشقوں کا انتخاب", exercisePanel);
     // UC-07 Sentence Completion Management
        UC7SentenceCompletionUI sentenceCompletionPanel =
                new UC7SentenceCompletionUI(
                        businessFacade,
                        sentenceCompletionBO
                );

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

        applyComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT
        );

        setSize(900, 600);
        setLocationRelativeTo(null);
    }

    private void setFontRecursively(Component component, Font font) {

        component.setFont(font);

        if (component instanceof Container) {
            Component[] children =
                    ((Container) component).getComponents();

            for (Component child : children) {
                setFontRecursively(child, font);
            }
        }
    }
}
