package edu.persianlearningapp.presentation;

import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.ComponentType;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public class UC2StructureUI extends JPanel implements Observer {
	private final LearningEventSource eventSource;
    private static final long serialVersionUID = 1L;
    // business layer say existing structure ko access krnay k liye or new add krnay k liye
    private final IClientBusinessFacade businessFacade;
    // swing 
    private final JComboBox<String> chapterComboBox =
            new JComboBox<String>();

    private final JComboBox<ComponentType> componentTypeComboBox =
            new JComboBox<ComponentType>(ComponentType.values());

    private final JTextField displayOrderField = new JTextField(10);

    private final DefaultListModel<UC2ChapterComponentDTO> componentModel =
            new DefaultListModel<UC2ChapterComponentDTO>();

    private final JList<UC2ChapterComponentDTO> componentList =
            new JList<UC2ChapterComponentDTO>(componentModel);
    // buttons ki list
    private final JButton addButton = new JButton("جزو شامل کریں");
    private final JButton deleteButton = new JButton("جزو حذف کریں");
    private final JButton saveButton = new JButton("ساخت محفوظ کریں");
    private final JButton refreshButton = new JButton("تازہ کریں");
    private final JButton clearButton = new JButton("خانے صاف کریں");
    private final JButton updateButton = new JButton("جزو اپڈیٹ کریں");
    // data base say chapters k load honay tak k time ko mange krnay k liye
    private boolean loadingChapters;
    // observer pattern + jo start say MainFrame say objects aa rhay hain (Singleton pattern)
    public UC2StructureUI(
            IClientBusinessFacade businessFacade,
            LearningEventSource eventSource) {

        this.businessFacade = businessFacade;
        this.eventSource = eventSource;
        componentTypeComboBox.removeItem(ComponentType.EXERCISES);
        setLayout(new BorderLayout(10, 10));

        JLabel heading = new JLabel(
                "ابواب کے اجزاء کا انتظام", JLabel.CENTER);
        add(heading, BorderLayout.NORTH);

        configureRenderers();

        componentList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        
        loadChapters();

        chapterComboBox.addActionListener(event -> {
            if (!loadingChapters) {
                loadSelectedStructure();
                updateActionButtons();
            }
        });

        componentList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActionButtons();
            }
        });

        componentList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateActionButtons();

                UC2ChapterComponentDTO selected = componentList.getSelectedValue();

                if (selected != null) {
                    componentTypeComboBox.setSelectedItem(
                            ComponentType.valueOf(selected.getComponentType()));

                    displayOrderField.setText(
                            String.valueOf(selected.getDisplayOrder()));
                }
            }
        });
        
        add(createMainPanel(), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);

        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        loadSelectedStructure();
        updateActionButtons();

        // observer pattern - observer ko add kr rhay hain
        eventSource.addObserver(this);
    }

   // update button states matlab content load honay par buttons ko active krna
    private void updateActionButtons() {
        boolean hasChapter = chapterComboBox.getSelectedIndex() > 0;
        boolean hasComponent = componentList.getSelectedValue() != null;

        addButton.setEnabled(hasChapter);
        updateButton.setEnabled(hasChapter && hasComponent);
        saveButton.setEnabled(hasChapter);
        refreshButton.setEnabled(hasChapter);
        deleteButton.setEnabled(hasChapter && hasComponent);

        clearButton.setEnabled(true);
        componentTypeComboBox.setEnabled(hasChapter);
        displayOrderField.setEnabled(hasChapter);
    }
    
    private void updateComponent() {
        int selectedIndex = componentList.getSelectedIndex();

        if (selectedIndex < 0) {
            showError("اپڈیٹ کرنے کے لیے پہلے ایک جزو منتخب کریں۔");
            return;
        }

        try {
            int chapterId = getSelectedChapterId();

            UC2ChapterComponentDTO existing = componentModel.get(selectedIndex);

            ComponentType selectedType =
                    (ComponentType) componentTypeComboBox.getSelectedItem();

            if (selectedType == null) {
                showError("باب کا جزو منتخب کریں۔");
                return;
            }

            int newOrder;

            try {
                newOrder = Integer.parseInt(
                        displayOrderField.getText().trim());
            } catch (NumberFormatException e) {
                showError("ترتیبِ نمائش میں درست عدد درج کریں۔");
                return;
            }

            if (newOrder <= 0) {
                showError("ترتیبِ نمائش مثبت عدد ہونی چاہیے۔");
                return;
            }

            for (int i = 0; i < componentModel.size(); i++) {
                if (i == selectedIndex) {
                    continue;
                }

                UC2ChapterComponentDTO other = componentModel.get(i);

                if (other.getComponentType().equals(selectedType.name())) {
                    showError("یہ جزو پہلے ہی شامل ہے۔");
                    return;
                }

                if (other.getDisplayOrder() == newOrder) {
                    showError("یہ ترتیب پہلے ہی استعمال ہو رہی ہے۔");
                    return;
                }
            }

            UC2ChapterComponentDTO updated = new UC2ChapterComponentDTO(
                    existing.getId(),
                    chapterId,
                    selectedType.name(),
                    newOrder);

            componentModel.set(selectedIndex, updated);

            sortComponents();
            clearFields();

            JOptionPane.showMessageDialog(
                    this,
                    "جزو کی تفصیلات تبدیل ہوگئی ہیں۔ اب ساخت محفوظ کریں۔",
                    "کامیابی",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (RuntimeException e) {
            showError("جزو اپڈیٹ نہیں ہو سکا: " + e.getMessage());
        } finally {
            updateActionButtons();
        }
    }

    private void configureRenderers() {
        componentTypeComboBox.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {

                JLabel label = (JLabel)super.getListCellRendererComponent(list, value, index, selected, focused);

                if (value instanceof ComponentType) {
                    label.setText(
                            typeLabel((ComponentType) value));
                }

                label.setComponentOrientation(
                        ComponentOrientation.RIGHT_TO_LEFT);

                return label;
            }
        });

        componentList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focused) {

                JLabel label = (JLabel)
                        super.getListCellRendererComponent(
                                list, value, index, selected, focused);

                if (value instanceof UC2ChapterComponentDTO) {
                    UC2ChapterComponentDTO item = (UC2ChapterComponentDTO) value;

                    ComponentType type = ComponentType.valueOf(
                            item.getComponentType());

                    label.setText(
                            item.getDisplayOrder() + "  |  "
                            + typeLabel(type));
                }

                label.setComponentOrientation(
                        ComponentOrientation.RIGHT_TO_LEFT);

                return label;
            }
        });
    }

    private String typeLabel(ComponentType typename) {
        switch (typename) {
            case LEARNING_OBJECTIVES:
                return "سیکھنے کے مقاصد";
            case PERSIAN_DIALOGUE:
                return "فارسی مکالمہ";
            case PERSIAN_READING_PASSAGE:
                return "فارسی عبارت";
            case URDU_TRANSLATION_OR_EXPLANATION:
                return "اردو ترجمہ یا وضاحت";
            case GRAMMAR_OR_LANGUAGE_NOTE:
                return "گرامر یا زبان کا نوٹ";
            case EXAMPLES:
                return "مثالیں";
            case LESSON_TEXT:
            	return "سبق کا متن";
            case EXERCISES:
            	return "مشق";
            default:
                return typename.name();
        }
    }

    /**
     * Reloads the chapter dropdown while preserving the selected
     * chapter by ID. This method does not reload the component list
     * when the selected chapter still exists.
     */
    
    // chapters reload krna or load krnay k liye
    private void loadChapters() {
        int selectedChapterId = -1;
        
        if (chapterComboBox.getSelectedIndex() > 0) {
            try {
                selectedChapterId = getSelectedChapterId();
            } catch (IllegalArgumentException e) {
                selectedChapterId = -1;
            }
        }

        final int prevChapterId = selectedChapterId;
        RemoteTask.run(
                this,
                Arrays.asList(chapterComboBox, addButton, deleteButton, saveButton, refreshButton, updateButton),
                () -> businessFacade.listChapters(),
                chapters -> {
                    loadingChapters = true;
                    try {
                        chapterComboBox.removeAllItems();
                        chapterComboBox.addItem("باب منتخب کریں");
                        int selectedIndex = 0;
                        for (UC1ChapterDTO chapter : chapters) {
                            chapterComboBox.addItem(chapter.getTitle() + "  |  " + chapter.getId());
                            if (chapter.getId() == prevChapterId) {
                                selectedIndex = chapterComboBox.getItemCount() - 1;
                            }
                        }
                        chapterComboBox.setSelectedIndex(selectedIndex);
                        if (prevChapterId > 0 && selectedIndex == 0) {
                            componentModel.clear();
                            componentList.clearSelection();
                            clearFields();
                        }
                    } finally {
                        loadingChapters = false;
                        updateActionButtons();
                    }
                },
                e -> {
                    loadingChapters = false;
                    updateActionButtons();
                    RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters);
                });
    }

    /**
     * Receives notifications from the shared LearningEventSource.
     */
    // oberveable view ko notify/update krnay k liye
    @Override
    public void update(Observable subject) {
        if (!(subject instanceof LearningEventSource)) {
            return;
        }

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

    private JPanel createMainPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 15));
        mainPanel.setComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT);

        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT);

        inputPanel.setBorder(BorderFactory.createTitledBorder(
                "نئے جزو کی تفصیلات"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);

        // Label on the right, input on its left.
        addInput(inputPanel, gbc, 0,
                "باب منتخب کریں:", chapterComboBox);

        addInput(inputPanel, gbc, 1,
                "باب کا جزو:", componentTypeComboBox);

        addInput(inputPanel, gbc, 2,
                "ترتیبِ نمائش:", displayOrderField);

        mainPanel.add(inputPanel, BorderLayout.NORTH);

        JPanel listPanel = new JPanel(new BorderLayout(5, 5));
        listPanel.setComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT);

        listPanel.setBorder(BorderFactory.createTitledBorder(
                "باب کے اجزاء کی فہرست"));

        JLabel listHeading = new JLabel(
                "شامل کیے گئے اجزاء", JLabel.CENTER);
        listHeading.setComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT);

        listPanel.add(listHeading, BorderLayout.NORTH);
        listPanel.add(new JScrollPane(componentList), BorderLayout.CENTER);

        mainPanel.add(listPanel, BorderLayout.CENTER);

        return mainPanel;
    }

    /**
     * NOTE: The panel is RIGHT_TO_LEFT, so GridBagLayout mirrors the
     * columns: gridx = 0 is the RIGHT-most column and gridx = 1 is to
     * its left. Hence label -> gridx 0 (right), input -> gridx 1 (left).
     */
    private void addInput(
            JPanel panel,
            GridBagConstraints gbc,
            int row,
            String labelText,
            Component input) {

        JLabel label = new JLabel(labelText, JLabel.RIGHT);
        label.setHorizontalAlignment(JLabel.RIGHT);
        label.setComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT);

        input.setComponentOrientation(
                ComponentOrientation.RIGHT_TO_LEFT);

        gbc.gridy = row;
        gbc.weighty = 0;

        // Right column: label (fixed-ish width).
        gbc.gridx = 0;
        gbc.weightx = 0.30;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        panel.add(label, gbc);

        // Left column: dropdown or input field (takes remaining width).
        gbc.gridx = 1;
        gbc.weightx = 0.70;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_END;
        panel.add(input, gbc);
    }

    private JPanel createButtons() {
        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.CENTER));

        addButton.addActionListener(event -> addComponent());
        deleteButton.addActionListener(event -> deleteComponent());
        saveButton.addActionListener(event -> saveStructure());
        refreshButton.addActionListener(event -> loadSelectedStructure());
        clearButton.addActionListener(event -> clearFields());
        updateButton.addActionListener(event -> updateComponent());

        buttons.add(updateButton);
        buttons.add(addButton);
        buttons.add(deleteButton);
        buttons.add(saveButton);
        buttons.add(refreshButton);
        buttons.add(clearButton);

        return buttons;
    }

    private int getSelectedChapterId() {
        if (chapterComboBox.getSelectedIndex() <= 0) {
            throw new IllegalArgumentException(
                    "پہلے ایک باب منتخب کریں۔");
        }

        String selected =
                (String) chapterComboBox.getSelectedItem();

        int separator = selected.lastIndexOf('|');

        if (separator < 0) {
            throw new IllegalArgumentException(
                    "منتخب باب درست نہیں ہے۔");
        }

        return Integer.parseInt(
                selected.substring(separator + 1).trim());
    }

    private void loadSelectedStructure() {
        componentModel.clear();

        if (chapterComboBox.getSelectedIndex() <= 0) {
            updateActionButtons();
            return;
        }

        final int chapterId = getSelectedChapterId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterComboBox, addButton, deleteButton, saveButton, refreshButton, updateButton),
                () -> businessFacade.getStructure(chapterId),
                components -> {
                    for (UC2ChapterComponentDTO component : components) {
                        componentModel.addElement(component);
                    }
                    updateActionButtons();
                },
                e -> {
                    updateActionButtons();
                    RemoteFailurePresenter.handle(this, e, businessFacade, this::loadSelectedStructure);
                });
    }

    private void addComponent() {
        try {
            int chapterId = getSelectedChapterId();

            ComponentType type =
                    (ComponentType) componentTypeComboBox.getSelectedItem();

            if (type == null) {
                showError("باب کا جزو منتخب کریں۔");
                return;
            }

            int order;

            try {
                order = Integer.parseInt(
                        displayOrderField.getText().trim());
            } catch (NumberFormatException e) {
                showError("ترتیبِ نمائش میں درست عدد درج کریں۔");
                return;
            }

            if (order <= 0) {
                showError(
                        "ترتیبِ نمائش مثبت عدد ہونی چاہیے۔");
                return;
            }

            for (int i = 0; i < componentModel.size(); i++) {
                UC2ChapterComponentDTO current = componentModel.get(i);

                if (current.getComponentType().equals(type.name())) {
                    showError("یہ جزو پہلے ہی شامل ہے۔");
                    return;
                }

                if (current.getDisplayOrder() == order) {
                    showError("یہ ترتیب پہلے ہی استعمال ہو رہی ہے۔");
                    return;
                }
            }

            componentModel.addElement(new UC2ChapterComponentDTO(
                    0, chapterId, type.name(), order));

            sortComponents();
            clearFields();

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } finally {
            updateActionButtons();
        }
    }

    private void deleteComponent() {
        int selectedIndex = componentList.getSelectedIndex();

        if (selectedIndex < 0) {
            updateActionButtons();
            return;
        }

        componentModel.remove(selectedIndex);
        sortComponents();
        updateActionButtons();
    }

    private void sortComponents() {
        List<UC2ChapterComponentDTO> sorted =
                new ArrayList<UC2ChapterComponentDTO>();

        for (int i = 0; i < componentModel.size(); i++) {
            sorted.add(componentModel.get(i));
        }

        sorted.sort(Comparator.comparingInt(
                UC2ChapterComponentDTO::getDisplayOrder));

        componentModel.clear();

        for (UC2ChapterComponentDTO component : sorted) {
            componentModel.addElement(component);
        }

        updateActionButtons();
    }

    private void saveStructure() {
        final int chapterId;
        try {
            chapterId = getSelectedChapterId();
        } catch (RuntimeException e) {
            showError("ساخت محفوظ نہیں ہو سکی: " + e.getMessage());
            return;
        }

        final List<UC2ChapterComponentDTO> components = new ArrayList<UC2ChapterComponentDTO>();
        for (int i = 0; i < componentModel.size(); i++) {
            components.add(componentModel.get(i));
        }

        RemoteTask.run(
                this,
                Arrays.asList(chapterComboBox, addButton, deleteButton, saveButton, refreshButton, updateButton),
                () -> {
                    businessFacade.saveStructure(chapterId, components);
                    return null;
                },
                ignored -> {
                    eventSource.publish(new LearningEventDTO("STRUCTURE_UPDATED", chapterId));
                    JOptionPane.showMessageDialog(
                            this,
                            "باب کی ساخت کامیابی سے محفوظ ہو گئی۔",
                            "کامیابی",
                            JOptionPane.INFORMATION_MESSAGE);
                    loadSelectedStructure();
                },
                e -> {
                    updateActionButtons();
                    RemoteFailurePresenter.handle(this, e, businessFacade, this::loadSelectedStructure);
                });
    }

    private void clearFields() {
        displayOrderField.setText("");
        componentTypeComboBox.setSelectedIndex(0);
        displayOrderField.requestFocusInWindow();

        updateActionButtons();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "خرابی",
                JOptionPane.ERROR_MESSAGE);
    }
}