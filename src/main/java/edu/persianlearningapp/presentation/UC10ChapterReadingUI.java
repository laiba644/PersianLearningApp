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

import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.dao.DataAccessException;

public class UC10ChapterReadingUI extends JPanel {
    private static final long serialVersionUID = 1L;
    private final IBusinessFacade businessFacade;
    private final DefaultListModel<UC1ChapterDTO> chapterModel = new DefaultListModel<>();
    private final JList<UC1ChapterDTO> chapterList = new JList<>(chapterModel);
    private final JLabel statusLabel = new JLabel(" ", JLabel.RIGHT);

    public UC10ChapterReadingUI(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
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
        loadChapters();
    }

    private void loadChapters() {
        try {
            List<UC1ChapterDTO> chapters = businessFacade.listChapters();
            chapterModel.clear();
            for (UC1ChapterDTO chapter : chapters) {
                chapterModel.addElement(chapter);
            }
            statusLabel.setText(chapters.isEmpty() ? "ابھی کوئی باب موجود نہیں ہے۔" : " ");
        } catch (DataAccessException e) {
            statusLabel.setText("ابواب کی فہرست لوڈ نہیں ہو سکی۔");
        }
    }
}