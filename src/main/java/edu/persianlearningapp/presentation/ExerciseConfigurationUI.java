package edu.persianlearningapp.presentation;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class ExerciseConfigurationUI extends JPanel implements Observer {

    private static final long serialVersionUID = 1L;

    private final IClientBusinessFacade businessFacade;
    private final LearningEventSource events;

    private final JComboBox<UC1ChapterDTO> chapterBox = new JComboBox<UC1ChapterDTO>();
    private final Map<ExerciseTypeEnum, JCheckBox> choices = new EnumMap<ExerciseTypeEnum, JCheckBox>(ExerciseTypeEnum.class);
    private final JButton saveButton = new JButton("محفوظ کریں");

    private boolean loadingChapters;
    private boolean observing;

    public ExerciseConfigurationUI(IClientBusinessFacade businessFacade, LearningEventSource events) {
        this.businessFacade = businessFacade;
        this.events = events;

        setLayout(new BorderLayout(10, 20));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel topPanel = new JPanel(new BorderLayout(10, 15));

        JLabel heading = new JLabel("مشقوں کا انتخاب", JLabel.CENTER);
        AppStyle.heading(heading);
        topPanel.add(heading, BorderLayout.NORTH);

        JPanel chapterPanel = new JPanel(new BorderLayout(10, 0));

        JLabel chapterLabel = new JLabel("باب منتخب کریں:");
        chapterPanel.add(chapterLabel, BorderLayout.EAST);
        chapterPanel.add(chapterBox, BorderLayout.CENTER);

        JButton refreshButton = new JButton("فہرست تازہ کریں");
        chapterPanel.add(refreshButton, BorderLayout.WEST);

        topPanel.add(chapterPanel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        chapterBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);

                if (value instanceof UC1ChapterDTO) {
                    UC1ChapterDTO chapter = (UC1ChapterDTO) value;
                    label.setText(chapter.getId() + " | " + chapter.getTitle());
                }

                label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                return label;
            }
        });

        JPanel optionsPanel = new JPanel(new GridLayout(5, 1, 0, 12));

        addChoice(optionsPanel, ExerciseTypeEnum.MULTIPLE_CHOICE, "کثیر الانتخابی سوالات");
        addChoice(optionsPanel, ExerciseTypeEnum.VOCABULARY_MATCHING, "الفاظ کا ملاپ");
        addChoice(optionsPanel, ExerciseTypeEnum.SENTENCE_COMPLETION, "جملے مکمل کریں");
        addChoice(optionsPanel, ExerciseTypeEnum.TRANSLATION, "ترجمہ");
        addChoice(optionsPanel, ExerciseTypeEnum.PERSIAN_TYPING, "فارسی ٹائپنگ");

        JPanel optionsContainer = new JPanel(new BorderLayout());
        optionsContainer.add(optionsPanel, BorderLayout.NORTH);
        add(optionsContainer, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 12));

        JLabel instructionLabel = new JLabel("باب بدلنے یا فہرست تازہ کرنے سے پہلے انتخاب محفوظ کریں۔", JLabel.CENTER);
        bottomPanel.add(instructionLabel, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonPanel.add(saveButton);

        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        chapterBox.addActionListener(event -> {
            if (!loadingChapters) {
                loadConfiguration();
            }
        });

        refreshButton.addActionListener(event -> loadChapters(false));
        saveButton.addActionListener(event -> saveConfiguration());

        AppStyle.apply(this);
        loadChapters(false);
    }

    private void addChoice(JPanel panel, ExerciseTypeEnum type, String label) {
        JCheckBox checkBox = new JCheckBox(label);
        choices.put(type, checkBox);
        panel.add(checkBox);
    }

    private void setChoicesEnabled(boolean enabled) {
        for (JCheckBox checkBox : choices.values()) {
            checkBox.setEnabled(enabled);
        }

        saveButton.setEnabled(enabled);
    }

    private void clearChoices() {
        for (JCheckBox checkBox : choices.values()) {
            checkBox.setSelected(false);
        }
    }

    private void loadChapters(boolean preserveSelection) {
        final UC1ChapterDTO previous = (UC1ChapterDTO) chapterBox.getSelectedItem();
        final boolean configurationLoaded = saveButton.isEnabled();

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, saveButton),
                () -> businessFacade.listChapters(),
                chapters -> {
                    loadingChapters = true;
                    try {
                        chapterBox.removeAllItems();
                        for (UC1ChapterDTO chapter : chapters) {
                            chapterBox.addItem(chapter);
                        }
                        if (previous != null) {
                            for (UC1ChapterDTO chapter : chapters) {
                                if (chapter.getId() == previous.getId()) {
                                    chapterBox.setSelectedItem(chapter);
                                    break;
                                }
                            }
                        }
                    } finally {
                        loadingChapters = false;
                    }
                    UC1ChapterDTO selected = (UC1ChapterDTO) chapterBox.getSelectedItem();
                    boolean sameChapter = previous != null && selected != null && previous.getId() == selected.getId();
                    if (!preserveSelection || !sameChapter || !configurationLoaded) {
                        loadConfiguration();
                    }
                },
                e -> {
                    setChoicesEnabled(false);
                    RemoteFailurePresenter.handle(this, e, businessFacade, () -> loadChapters(preserveSelection));
                });
    }

    private void loadConfiguration() {
        setChoicesEnabled(false);
        clearChoices();

        UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
        if (chapter == null) {
            return;
        }

        final int chapterId = chapter.getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, saveButton),
                () -> businessFacade.getExerciseConfiguration(chapterId),
                configuration -> {
                    if (configuration == null) {
                        showError("مشقوں کا انتخاب لوڈ نہیں ہو سکا۔");
                        return;
                    }
                    for (Map.Entry<ExerciseTypeEnum, JCheckBox> choice : choices.entrySet()) {
                        choice.getValue().setSelected(configuration.hasExerciseType(choice.getKey()));
                    }
                    setChoicesEnabled(true);
                },
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadConfiguration));
    }

    private void saveConfiguration() {
        UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();

        if (chapter == null) {
            showError("پہلے ایک باب منتخب کریں۔");
            return;
        }

        ExerciseConfigurationDTO configuration = new ExerciseConfigurationDTO(chapter.getId());

        for (Map.Entry<ExerciseTypeEnum, JCheckBox> choice : choices.entrySet()) {
            if (choice.getValue().isSelected()) {
                configuration.addExerciseType(choice.getKey());
            }
        }

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, saveButton),
                () -> {
                    businessFacade.saveExerciseConfiguration(configuration);
                    return null;
                },
                ignored -> {
                    JOptionPane.showMessageDialog(this, "مشقوں کا انتخاب محفوظ ہو گیا۔", "محفوظ", JOptionPane.INFORMATION_MESSAGE);
                    loadConfiguration();
                },
                e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadConfiguration));
    }

    @Override
    public void addNotify() {
        super.addNotify();

        if (!observing) {
            events.addObserver(this);
            observing = true;

            SwingUtilities.invokeLater(() -> {
                if (observing) {
                    loadChapters(true);
                }
            });
        }
    }

    @Override
    public void removeNotify() {
        if (observing) {
            events.removeObserver(this);
            observing = false;
        }

        super.removeNotify();
    }

    @Override
    public void update(Observable subject) {
        if (subject != events) {
            return;
        }

        SwingUtilities.invokeLater(() -> {
            if (observing) {
                loadChapters(true);
            }
        });
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "خرابی", JOptionPane.ERROR_MESSAGE);
    }
}
