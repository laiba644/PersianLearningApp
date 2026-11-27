package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;

public class UC10ChapterReadingUI extends JPanel implements Observer {
    private static final long serialVersionUID = 1L;
    private final IBusinessFacade businessFacade;
    private final LearningEventSource events;
    private final DefaultListModel<UC1ChapterDTO> chapterModel = new DefaultListModel<>();
    private final JList<UC1ChapterDTO> chapterList = new JList<>(chapterModel);
    private final JLabel statusLabel = new JLabel(" ", JLabel.RIGHT);

    public UC10ChapterReadingUI(IBusinessFacade businessFacade, LearningEventSource events) {
        this.businessFacade = businessFacade;
        this.events = events;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel heading = new JLabel("ابواب پڑھیں", JLabel.CENTER);
        AppStyle.heading(heading);
        add(heading, BorderLayout.NORTH);

        chapterList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        chapterList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, selected, focused);
                if (value instanceof UC1ChapterDTO) {
                    label.setText(((UC1ChapterDTO) value).getTitle());
                }
                label.setHorizontalAlignment(JLabel.RIGHT);
                return label;
            }
        });
        add(new JScrollPane(chapterList), BorderLayout.CENTER);

        JButton refreshButton = new JButton("فہرست تازہ کریں");
        refreshButton.addActionListener(event -> loadChapters());
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(refreshButton, BorderLayout.LINE_END);
        add(footer, BorderLayout.SOUTH);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        events.addObserver(this);
        loadChapters();
    }

    @Override
    public void removeNotify() {
        events.removeObserver(this);
        super.removeNotify();
    }

    @Override
    public void update(Observable subject) {
        SwingUtilities.invokeLater(() -> {
            if (isDisplayable()) {
                loadChapters();
            }
        });
    }

    private void loadChapters() {
        UC1ChapterDTO selected = chapterList.getSelectedValue();
        try {
            List<UC1ChapterDTO> chapters = businessFacade.listChapters();
            chapterModel.clear();
            for (UC1ChapterDTO chapter : chapters) {
                chapterModel.addElement(chapter);
                if (selected != null && selected.getId() == chapter.getId()) {
                    chapterList.setSelectedIndex(chapterModel.getSize() - 1);
                }
            }
            statusLabel.setText(chapters.isEmpty() ? "ابھی کوئی باب موجود نہیں ہے۔" : " ");
        } catch (DataAccessException e) {
            statusLabel.setText("ابواب کی فہرست لوڈ نہیں ہو سکی۔");
        }
    }
}