package edu.persianlearningapp.presentation;
import javax.swing.ListSelectionModel;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import java.awt.Color;
import java.awt.Insets;
import javax.swing.BorderFactory;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.util.Arrays;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
public class UC1ChapterUI extends JPanel implements Observer {

    private final IClientBusinessFacade businessFacade;
    private final DefaultListModel<UC1ChapterDTO> chapterModel = new DefaultListModel<UC1ChapterDTO>();
    private final JList<UC1ChapterDTO> chapterList = new JList<UC1ChapterDTO>(chapterModel);
    private final JButton viewButton = new JButton("باب دیکھیں");
    private final JButton renameButton = new JButton("عنوان تبدیل کریں");
    private final JButton deleteButton = new JButton("حذف کریں");
    public UC1ChapterUI(IClientBusinessFacade businessFacade, LearningEventSource eventSource) {
        this.businessFacade = businessFacade;
        setLayout(new BorderLayout(16, 16));
        setBackground(new Color(245, 247, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        JLabel heading = new JLabel("ابواب کا انتظام", JLabel.RIGHT);
        heading.setForeground(new Color(24, 83, 86));
        JLabel instruction = new JLabel(
                "نیا باب شامل کریں یا فہرست سے ایک باب منتخب کریں۔",
                JLabel.RIGHT);
        instruction.setForeground(new Color(85, 96, 110));
        header.add(heading, BorderLayout.NORTH);
        header.add(instruction, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
        chapterList.setBackground(Color.WHITE);
        chapterList.setForeground(new Color(35, 45, 55));
        chapterList.setSelectionBackground(new Color(218, 239, 236));
        chapterList.setSelectionForeground(new Color(20, 75, 70));

        chapterList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, selected, focused);

                UC1ChapterDTO chapter = (UC1ChapterDTO) value;
                label.setText(chapter.getId() + "  |  " + chapter.getTitle());
                label.setHorizontalAlignment(JLabel.RIGHT);
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(
                                0, 0, 1, 0, new Color(232, 237, 241)),
                        BorderFactory.createEmptyBorder(12, 16, 12, 16)));
                label.setComponentOrientation(
                        ComponentOrientation.RIGHT_TO_LEFT);
                return label;
            }
        });

        JScrollPane scrollPane = new JScrollPane(chapterList);
        scrollPane.setBorder(BorderFactory.createLineBorder(
                new Color(218, 226, 232)));
        scrollPane.getViewport().setBackground(Color.WHITE);

        add(scrollPane, BorderLayout.CENTER);
        
        add(createButtons(), BorderLayout.SOUTH);

        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        chapterList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        chapterList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                UC1ChapterDTO selected = chapterList.getSelectedValue();
                updateActionButtons();
                if (selected != null) {
                    RemoteTask.run(
                            this,
                            Arrays.asList(viewButton, renameButton, deleteButton),
                            () -> businessFacade.getChapter(selected.getId()),
                            ignored -> updateActionButtons(),
                            e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters));
                }
            }
        });

        updateActionButtons();

        eventSource.addObserver(this);
        loadChapters();
    }
    private void updateActionButtons() {
        boolean hasSelection = chapterList.getSelectedValue() != null;

        viewButton.setEnabled(hasSelection);
        renameButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
    }
    private JPanel createButtons() {
    	
    	    JPanel buttons = new JPanel( new FlowLayout(FlowLayout.CENTER, 12, 8));
    	    buttons.setOpaque(false);

        JButton createButton = new JButton("نیا باب");
        JButton refreshButton = new JButton("فہرست تازہ کریں");

        createButton.addActionListener(event -> createChapter());
        viewButton.addActionListener(event -> viewChapter());
        renameButton.addActionListener(event -> renameChapter());
        deleteButton.addActionListener(event -> deleteChapter());
        refreshButton.addActionListener(event -> loadChapters());

        buttons.add(createButton);
        buttons.add(viewButton);
        buttons.add(renameButton);
        buttons.add(deleteButton);
        buttons.add(refreshButton);
        for (Component component : buttons.getComponents()) {
            JButton button = (JButton) component;
            button.setMargin(new Insets(8, 14, 8, 14));
            button.setOpaque(true);
            button.setBackground(Color.WHITE);
            button.setForeground(new Color(35, 45, 55));
        }


        createButton.setBackground(new Color(24, 103, 98));
        createButton.setForeground(Color.WHITE);

        refreshButton.setBackground(new Color(225, 237, 250));
        refreshButton.setForeground(new Color(30, 70, 115));

        deleteButton.setBackground(new Color(255, 237, 213));
        deleteButton.setForeground(new Color(135, 65, 15));
        return buttons;
    }

    private void createChapter() {
        String title = JOptionPane.showInputDialog(this, "باب کا فارسی عنوان درج کریں:", "نیا باب", JOptionPane.PLAIN_MESSAGE);

        if (title == null) {
            return;
        }

        RemoteTask.run(
                this,
                Arrays.asList(chapterList, viewButton, renameButton, deleteButton),
                () -> businessFacade.createChapter(title),
                chapterId -> {
                    showMessage("باب محفوظ ہوگیا۔ شناخت: " + chapterId);
                    loadChapters();
                },
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters));
    }

    private void viewChapter() {
        UC1ChapterDTO selected = selectedChapter();
        if (selected == null) {
            return;
        }

        RemoteTask.run(
                this,
                Arrays.asList(chapterList, viewButton, renameButton, deleteButton),
                () -> businessFacade.getChapter(selected.getId()),
                chapter -> showMessage("باب نمبر: " + chapter.getId()
                        + "\nعنوان: " + chapter.getTitle()
                        + "\nتخلیق کی تاریخ: " + chapter.getCreatedAt()
                        + "\nآخری ترمیم: " + chapter.getUpdatedAt()),
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters));
    }

    private void renameChapter() {
        UC1ChapterDTO selected = selectedChapter();
        if (selected == null) {
            return;
        }

        String title = JOptionPane.showInputDialog(
                this, "نیا فارسی عنوان درج کریں:", selected.getTitle());

        if (title == null) {
            return;
        }

        final int chapterId = selected.getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterList, viewButton, renameButton, deleteButton),
                () -> {
                    businessFacade.renameChapter(chapterId, title);
                    return null;
                },
                ignored -> {
                    showMessage("باب کا عنوان تبدیل ہوگیا۔");
                    refreshChapterToken(chapterId);
                },
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, () -> refreshChapterToken(chapterId)));
    }

    private void refreshChapterToken(int chapterId) {
        RemoteTask.run(
                this,
                Arrays.asList(viewButton, renameButton, deleteButton),
                () -> businessFacade.getChapter(chapterId),
                ignored -> loadChapters(),
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters));
    }

    private void deleteChapter() {
        UC1ChapterDTO selected = selectedChapter();
        if (selected == null) {
            return;
        }
        Object[] options = {"حذف کریں", "منسوخ کریں"};
        int choice = JOptionPane.showOptionDialog(this, "کیا آپ یہ باب حذف کرنا چاہتے ہیں؟ اس کے اجزاء اور لغت بھی حذف ہوں گے۔","باب حذف کریں",JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE,null,options,options[1]);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        final int chapterId = selected.getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterList, viewButton, renameButton, deleteButton),
                () -> {
                    businessFacade.deleteChapter(chapterId, true);
                    return null;
                },
                ignored -> {
                    showMessage("باب حذف ہوگیا۔");
                    loadChapters();
                },
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters));
    }
    private UC1ChapterDTO selectedChapter() {
        UC1ChapterDTO selected = chapterList.getSelectedValue();
        if (selected == null) {
            showError("پہلے فہرست سے ایک باب منتخب کریں۔");
        }
        return selected;
    }

    private void loadChapters() {
        RemoteTask.run(
                this,
                Arrays.asList(chapterList, viewButton, renameButton, deleteButton),
                () -> businessFacade.listChapters(),
                chapters -> {
                    chapterModel.clear();
                    for (UC1ChapterDTO chapter : chapters) {
                        chapterModel.addElement(chapter);
                    }
                    updateActionButtons();
                },
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters));
    }

    @Override
    public void update(Observable subject) {
        if (SwingUtilities.isEventDispatchThread()) {
            loadChapters();
        } else {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    loadChapters();
                }
            });
        }
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(
                this, message, "فارسی سیکھنے کی ایپ",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "خرابی",
                JOptionPane.ERROR_MESSAGE);
    }
}