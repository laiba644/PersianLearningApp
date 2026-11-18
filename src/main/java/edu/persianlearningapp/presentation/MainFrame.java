package edu.persianlearningapp.presentation;

import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.ComponentOrientation;

import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.ChapterBO;
import edu.persianlearningapp.business.GlossaryBO;
import edu.persianlearningapp.business.StructureBO;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.business.ContentBO;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public MainFrame(IBusinessFacade businessFacade, ChapterBO chapterBO, StructureBO structurebo,
            ContentBO contentBO, GlossaryBO glossaryBO,
            LearningEventSource events)  {
        super("فارسی سیکھنے کی ایپ");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Main navigation tabs
        JTabbedPane tabs = new JTabbedPane();

        // Existing chapter management screen
        ChapterUI chapterPanel =
                new ChapterUI(businessFacade, events);

        tabs.addTab("ابواب کا انتظام", chapterPanel);

        // Chapter components management screen
        StructureUI structurePanel =
                new StructureUI(structurebo, chapterBO, events);

        tabs.addTab("اجزاء کا انتظام", structurePanel);
        
     //UC3
        ContentUI contentPanel =
        		new ContentUI(contentBO, chapterBO, events);

        tabs.addTab("تعلیمی مواد کا انتظام", contentPanel);

        // Glossary management screen (UC-04)
        GlossaryUI glossaryPanel =
                new GlossaryUI(glossaryBO);

        tabs.addTab("لغت", glossaryPanel);

        setContentPane(tabs);

        setFontRecursively(
                getContentPane(),
                new Font("Arial", Font.PLAIN, 30)
        );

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