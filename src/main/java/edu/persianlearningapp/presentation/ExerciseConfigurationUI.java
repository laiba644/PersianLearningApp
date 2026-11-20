package edu.persianlearningapp.presentation;
import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.dao.DataAccessException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.GridLayout;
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
import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import javax.swing.SwingUtilities;
import java.awt.FlowLayout;

public class ExerciseConfigurationUI extends JPanel implements Observer {
    private static final long serialVersionUID = 1L;
    private final IBusinessFacade businessFacade;
    private final JComboBox<ChapterDTO> chapterBox = new JComboBox<ChapterDTO>();
    private final Map<ExerciseTypeEnum, JCheckBox> choices = new EnumMap<ExerciseTypeEnum, JCheckBox>(ExerciseTypeEnum.class);
    private final JButton saveButton = new JButton("محفوظ کریں");
    private boolean loadingChapters;
    private final LearningEventSource events;
    private boolean observing;
    public ExerciseConfigurationUI(IBusinessFacade businessFacade, LearningEventSource events) {
        this.businessFacade = businessFacade;
        this.events = events;
        setLayout(new BorderLayout(10, 15));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JPanel chapterPanel = new JPanel(new BorderLayout(10, 0));
        chapterPanel.add(new JLabel("باب منتخب کریں:"), BorderLayout.EAST);
        chapterPanel.add(chapterBox, BorderLayout.CENTER);
        JButton refreshButton = new JButton("فہرست تازہ کریں");
        chapterPanel.add(refreshButton, BorderLayout.WEST);
        add(chapterPanel, BorderLayout.NORTH);
        chapterBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof ChapterDTO) {
                    ChapterDTO chapter = (ChapterDTO) value;
                    label.setText(chapter.getId() + " | " + chapter.getTitle());
                }
                label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                return label;
            }
        });
        JPanel optionsPanel = new JPanel(new GridLayout(4, 1, 0, 10));
        addChoice(optionsPanel, ExerciseTypeEnum.MULTIPLE_CHOICE, "کثیر الانتخابی سوالات");
        addChoice(optionsPanel, ExerciseTypeEnum.VOCABULARY_MATCHING, "الفاظ کا ملاپ");
        addChoice(optionsPanel, ExerciseTypeEnum.SENTENCE_COMPLETION, "جملے مکمل کریں");
        addChoice(optionsPanel, ExerciseTypeEnum.TRANSLATION, "ترجمہ");
        add(optionsPanel, BorderLayout.CENTER);
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 10));
        bottomPanel.add(new JLabel("باب بدلنے یا فہرست تازہ کرنے سے پہلے انتخاب محفوظ کریں۔", JLabel.CENTER), BorderLayout.NORTH);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonPanel.add(saveButton);
        bottomPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);
        chapterBox.addActionListener(event -> {
            if (!loadingChapters) {
                loadConfiguration();
            }
        });
        refreshButton.addActionListener(event -> loadChapters());
        saveButton.addActionListener(event -> saveConfiguration());
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        loadChapters();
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

    private void loadChapters() {
        loadChapters(false);
    }

    private void loadChapters(boolean preserveSelection) {
        ChapterDTO previous = (ChapterDTO) chapterBox.getSelectedItem();
        boolean hadLoadedConfiguration = saveButton.isEnabled();
        try {
            List<ChapterDTO> chapters = businessFacade.listChapters();
            loadingChapters = true;
            try {
                chapterBox.removeAllItems();
                for (ChapterDTO chapter : chapters) {
                    chapterBox.addItem(chapter);
                }
                if (previous != null) {
                    for (ChapterDTO chapter : chapters) {
                        if (chapter.getId() == previous.getId()) {
                            chapterBox.setSelectedItem(chapter);
                            break;
                        }
                    }
                }
            } finally {
                loadingChapters = false;
            }
            ChapterDTO selected = (ChapterDTO) chapterBox.getSelectedItem();
            boolean sameChapter = previous != null && selected != null && previous.getId() == selected.getId();
            if (!preserveSelection || !sameChapter || !hadLoadedConfiguration) {
                loadConfiguration();
            }
        } catch (DataAccessException e) {
            setChoicesEnabled(false);
            showError("ابواب لوڈ نہیں ہو سکے۔ ڈیٹا بیس کا کنکشن چیک کریں۔");
        }
    }

    private void loadConfiguration() {
        setChoicesEnabled(false);
        for (JCheckBox checkBox : choices.values()) {
            checkBox.setSelected(false);
        }
        ChapterDTO chapter = (ChapterDTO) chapterBox.getSelectedItem();
        if (chapter == null) {
            return;
        }
        try {
            ExerciseConfigurationDTO configuration = businessFacade.getExerciseConfiguration(chapter.getId());
            for (ExerciseTypeEnum type : choices.keySet()) {
                choices.get(type).setSelected(configuration.hasExerciseType(type));
            }
            setChoicesEnabled(true);
        } catch (BusinessException e) {
            showError(e.getMessage());
        } catch (DataAccessException e) {
            showError("مشقوں کا انتخاب لوڈ نہیں ہو سکا۔ ڈیٹا بیس چیک کریں۔");
        }
    }

    private void saveConfiguration() {
        ChapterDTO chapter = (ChapterDTO) chapterBox.getSelectedItem();
        if (chapter == null) {
            showError("پہلے ایک باب منتخب کریں۔");
            return;
        }
        ExerciseConfigurationDTO configuration = new ExerciseConfigurationDTO(chapter.getId());
        for (ExerciseTypeEnum type : choices.keySet()) {
            if (choices.get(type).isSelected()) {
                configuration.addExerciseType(type);
            }
        }
        try {
            businessFacade.saveExerciseConfiguration(configuration);
            JOptionPane.showMessageDialog(this, "مشقوں کا انتخاب محفوظ ہو گیا۔", "محفوظ", JOptionPane.INFORMATION_MESSAGE);
        } catch (BusinessException e) {
            showError(e.getMessage());
        } catch (DataAccessException e) {
            showError("انتخاب محفوظ نہیں ہو سکا۔ ڈیٹا بیس چیک کریں۔");
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "خرابی", JOptionPane.ERROR_MESSAGE);
    }
    @Override
    public void addNotify() {
        super.addNotify();
        if (!observing) {
            events.addObserver(this);
            observing = true;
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
        LearningEventDTO event = events.getLatestEvent();
        if (event == null) {
            return;
        }
        String type = event.getType();
        if (!"CHAPTER_CREATED".equals(type) && !"CHAPTER_UPDATED".equals(type) && !"CHAPTER_DELETED".equals(type)) {
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (observing) {
                    loadChapters(true);
                }
            }
        });
    }
}