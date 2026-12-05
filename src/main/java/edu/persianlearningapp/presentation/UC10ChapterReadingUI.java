package edu.persianlearningapp.presentation;
import java.awt.BorderLayout;
import javax.swing.JDialog;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
public class UC10ChapterReadingUI extends JPanel implements Observer {
    private static final long serialVersionUID = 1L;
    private final IClientBusinessFacade businessFacade;
    private final LearningEventSource events;
    private final IntConsumer exerciseStarter;
    private final DefaultListModel<UC1ChapterDTO> chapterModel = new DefaultListModel<>();
    private final JList<UC1ChapterDTO> chapterList = new JList<>(chapterModel);
    private final JLabel statusLabel = new JLabel(" ", JLabel.RIGHT);
    private final JButton openButton = new JButton("باب کھولیں");
    private ChapterSelectionState selectionState = new NoChapterSelectedState();
    public UC10ChapterReadingUI(IClientBusinessFacade businessFacade, LearningEventSource events) {
        this(businessFacade, events, null);
    }
    public UC10ChapterReadingUI(IClientBusinessFacade businessFacade, LearningEventSource events,
            IntConsumer exerciseStarter) {
        this.businessFacade = businessFacade;
        this.events = events;
        this.exerciseStarter = exerciseStarter;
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
        chapterList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateSelectionState();
            }
        });
        add(new JScrollPane(chapterList), BorderLayout.CENTER);
        JButton refreshButton = new JButton("فہرست تازہ کریں");
        refreshButton.addActionListener(event -> loadChapters());
        openButton.addActionListener(event -> selectionState.openChapter(this));
        JPanel buttons = new JPanel();
        buttons.add(openButton);
        buttons.add(refreshButton);
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.LINE_END);
        add(footer, BorderLayout.SOUTH);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        updateSelectionState();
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
        final UC1ChapterDTO selected = chapterList.getSelectedValue();
        RemoteTask.run(
                this,
                Arrays.asList(chapterList, openButton),
                statusLabel,
                "ابواب لوڈ ہو رہے ہیں...",
                () -> businessFacade.listChapters(),
                chapters -> {
                    chapterModel.clear();
                    for (UC1ChapterDTO chapter : chapters) {
                        chapterModel.addElement(chapter);
                        if (selected != null && selected.getId() == chapter.getId()) {
                            chapterList.setSelectedIndex(chapterModel.getSize() - 1);
                        }
                    }
                    statusLabel.setText(chapters.isEmpty() ? "ابھی کوئی باب موجود نہیں ہے۔" : " ");
                    updateSelectionState();
                },
                e -> {
                    statusLabel.setText("ابواب کی فہرست لوڈ نہیں ہو سکی۔");
                    RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters);
                });
    }
    private void updateSelectionState() {
        UC1ChapterDTO selected = chapterList.getSelectedValue();
        selectionState = selected == null
                ? new NoChapterSelectedState()
                : new ChapterSelectedState(selected.getId());
        openButton.setEnabled(selectionState.canOpenChapter());
    }
    private void showChapter(int chapterId) {
        RemoteTask.run(
                this,
                Arrays.asList(chapterList, openButton),
                statusLabel,
                "باب لوڈ ہو رہا ہے...",
                () -> businessFacade.readChapter(chapterId),
                reading -> {
                    UC10ChapterContentUI content = new UC10ChapterContentUI(reading);
                    Object[] buttons = exerciseStarter == null
                            ? new Object[] {"بند کریں"}
                            : new Object[] {"مشق شروع کریں", "بند کریں"};
                    JOptionPane pane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE,
                            JOptionPane.DEFAULT_OPTION, null, buttons, buttons[buttons.length - 1]);
                    JDialog dialog = pane.createDialog(this, "باب پڑھیں");
                    try {
                        AppStyle.apply(dialog.getContentPane());
                        pane.setBackground(content.getBackground());
                        dialog.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                        dialog.pack();
                        dialog.setLocationRelativeTo(this);
                        dialog.setVisible(true);
                    } finally {
                        dialog.dispose();
                    }
                    if (exerciseStarter != null && buttons[0].equals(pane.getValue())) {
                        handleReadingDialogChoice(0, reading, exerciseStarter);
                    }
                },
                e -> {
                    statusLabel.setText(e.getMessage());
                    RemoteFailurePresenter.handle(this, e, businessFacade, () -> showChapter(chapterId));
                });
    }
    static void handleReadingDialogChoice(int choice, UC10ChapterReadingDTO reading,
            IntConsumer exerciseStarter) {
        if (choice == 0) {
            exerciseStarter.accept(reading.getChapter().getId());
        }
    }
    private interface ChapterSelectionState {
        boolean canOpenChapter();
        void openChapter(UC10ChapterReadingUI screen);
    }
    private static class NoChapterSelectedState implements ChapterSelectionState {
        @Override
        public boolean canOpenChapter() {
            return false;
        }
        @Override
        public void openChapter(UC10ChapterReadingUI screen) {
        }
    }
    private static class ChapterSelectedState implements ChapterSelectionState {
        private final int chapterId;
        ChapterSelectedState(int chapterId) {
            this.chapterId = chapterId;
        }
        @Override
        public boolean canOpenChapter() {
            return true;
        }
        @Override
        public void openChapter(UC10ChapterReadingUI screen) {
            screen.showChapter(chapterId);
        }
    }
}