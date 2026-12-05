package edu.persianlearningapp.presentation;
import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.DTO.LearningEventDTO;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridLayout;//components ko top bottom left krt hai 
import javax.swing.JButton;
import javax.swing.JComboBox;//chp or com select krnay ka dropdown
import javax.swing.JLabel;
import javax.swing.JPanel;//gui container
import javax.swing.JScrollPane;//text ziada ho to scroll allow krta hai
import javax.swing.JTextArea;

import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;
import javax.swing.JOptionPane;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;

import javax.swing.SwingUtilities;
public class UC3ContentUI extends JPanel implements Observer{
	private boolean loadingComponents = false;
    private final IClientBusinessFacade businessFacade;
    private final JComboBox<String> chapterComboBox = new JComboBox<>();
    private final JComboBox<String> componentComboBox = new JComboBox<>();
    private final JTextArea persianArea = new JTextArea(5, 30);
    private final JTextArea urduArea = new JTextArea(5, 30);
    private final JButton saveButton = new JButton("محفوظ کرنا");
    private final JButton deleteButton = new JButton("مواد ختم کریں");
    private final JButton refreshButton = new JButton("تازہ کریں");
    private boolean contentExists = false;
    private final List<UC1ChapterDTO> chapters = new ArrayList<>();
    private final List<UC2ChapterComponentDTO> components = new ArrayList<>();
    private boolean loadingChapters = false;
    
    public UC3ContentUI(IClientBusinessFacade businessFacade, LearningEventSource eventSource) {
        this.businessFacade = businessFacade;
        setLayout(new BorderLayout(10, 10));

        JPanel selectionPanel = new JPanel(new GridLayout(2, 2, 10, 10));

        selectionPanel.add(new JLabel("باب منتخب کریں"));
        selectionPanel.add(chapterComboBox);
        selectionPanel.add(new JLabel("حصہ منتخب کریں"));
        selectionPanel.add(componentComboBox);
        add(selectionPanel, BorderLayout.NORTH);
        //persian ya urdu kay content area
        JPanel textPanel = new JPanel(new GridLayout(2, 1, 10, 10));

        persianArea.setLineWrap(true);
        persianArea.setWrapStyleWord(true);
        persianArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        urduArea.setLineWrap(true);
        urduArea.setWrapStyleWord(true);
        urduArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JPanel persianPanel = new JPanel(new BorderLayout());
        persianPanel.add(new JLabel("فارسی مواد"), BorderLayout.NORTH);
        persianPanel.add(new JScrollPane(persianArea), BorderLayout.CENTER);
        
        JPanel urduPanel = new JPanel(new BorderLayout());
        urduPanel.add(new JLabel("اردو مواد"), BorderLayout.NORTH);
        urduPanel.add(new JScrollPane(urduArea), BorderLayout.CENTER);
        textPanel.add(persianPanel);
        textPanel.add(urduPanel);
        add(textPanel, BorderLayout.CENTER);

        //buttonss
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(saveButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);
        add(buttonPanel, BorderLayout.SOUTH);
        refreshButton.addActionListener(e -> loadChapters());
        saveButton.addActionListener(e -> saveContent());
        deleteButton.addActionListener(e -> deleteContent());
        chapterComboBox.addActionListener(e -> {
            if (!loadingChapters) {
                loadComponents();
                updateActionButtons();
            }
        });
		DocumentListener textListener = new DocumentListener() {
		
		    @Override
		    public void insertUpdate(DocumentEvent e) {
		        updateActionButtons();
		    }
		
		    @Override
		    public void removeUpdate(DocumentEvent e) {
		        updateActionButtons();
		    }
		
		    @Override
		    public void changedUpdate(DocumentEvent e) {
		        updateActionButtons();
		    }
		};
		
		persianArea.getDocument().addDocumentListener(textListener);
		urduArea.getDocument().addDocumentListener(textListener);
		
		updateActionButtons();

		componentComboBox.addActionListener(e -> {
		    if (!loadingComponents) {
		        loadContent();
		        updateActionButtons();
		    }
		});
        loadChapters();
        
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        eventSource.addObserver(this);
    }

	private void updateActionButtons() {	
	    int chapterIndex = chapterComboBox.getSelectedIndex();
	    int componentIndex = componentComboBox.getSelectedIndex();
	    boolean hasSelection =
	            chapterIndex >= 0 &&
	            chapterIndex < chapters.size() &&
	            componentIndex >= 0 &&
	            componentIndex < components.size();
	    boolean hasInput =
	            !persianArea.getText().trim().isEmpty() ||
	            !urduArea.getText().trim().isEmpty();
	    saveButton.setEnabled(hasSelection && hasInput);
	    deleteButton.setEnabled(hasSelection && contentExists);
	    refreshButton.setEnabled(true);
	}

	private void loadChapters() {
		contentExists = false;
		loadingChapters = true;
	    chapterComboBox.removeAllItems();
	    componentComboBox.removeAllItems();
	    chapters.clear();
	    persianArea.setText("");
	    urduArea.setText("");
	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, saveButton, deleteButton, refreshButton),
	            () -> businessFacade.listChapters(),
	            loadedChapters -> {
	                loadingChapters = true;
	                try {
	                    for (UC1ChapterDTO chapter : loadedChapters) {
	                        chapters.add(chapter);
	                        chapterComboBox.addItem(chapter.getId() + " - " + chapter.getTitle());
	                    }
	                } finally {
	                    loadingChapters = false;
	                }
	                loadComponents();
	            },
	            e -> {
	                loadingChapters = false;
	                RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters);
	            });
	}

	private void loadComponents() {
	    componentComboBox.removeAllItems();
	    components.clear();
	    persianArea.setText("");
	    urduArea.setText("");
	    int index = chapterComboBox.getSelectedIndex();
	    if (index < 0 || index >= chapters.size()) {
	        return;
	    }
	    final int chapterId = chapters.get(index).getId();
	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, saveButton, deleteButton, refreshButton),
	            () -> businessFacade.listConfiguredComponents(chapterId),
	            loadedComponents -> {
	                for (UC2ChapterComponentDTO component : loadedComponents) {
	                    components.add(component);
	                    componentComboBox.addItem(
	                            component.getDisplayOrder() + " - "
	                            + componentNameInUrdu(component.getComponentType()));
	                }
	                loadContent();
	            },
	            e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadComponents));
	}

	private void loadContent() {
		contentExists = false;
	    persianArea.setText("");
	    urduArea.setText("");
	    int chapterIndex = chapterComboBox.getSelectedIndex();
	    int componentIndex = componentComboBox.getSelectedIndex();
	    if (chapterIndex < 0 || componentIndex < 0) {
	        return;
	    }
	    if (chapterIndex >= chapters.size() ||
	        componentIndex >= components.size()) {
	        return;
	    }
	    final int chapterId = chapters.get(chapterIndex).getId();
	    final int componentId = components.get(componentIndex).getId();
	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, persianArea, urduArea, saveButton, deleteButton, refreshButton),
	            () -> businessFacade.getContent(chapterId, componentId),
	            content -> {
	                if (content != null) {
	                    contentExists = true;
	                    persianArea.setText(content.getPersianContent());
	                    urduArea.setText(content.getUrduContent());
	                }
	                updateActionButtons();
	            },
	            e -> {
	                updateActionButtons();
	                RemoteFailurePresenter.handle(this, e, businessFacade, this::loadContent);
	            });
	}


	private void saveContent() {

	    int chapterIndex = chapterComboBox.getSelectedIndex();
	    int componentIndex = componentComboBox.getSelectedIndex();

	    if (chapterIndex < 0 || componentIndex < 0) {
	        JOptionPane.showMessageDialog(this, "برائے مہربانی ایک باب اور جزو منتخب کریں۔");
	        return;
	    }

	    final int chapterId = chapters.get(chapterIndex).getId();
	    final int componentId = components.get(componentIndex).getId();

	    final String persian = persianArea.getText();
	    final String urdu = urduArea.getText();

	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, persianArea, urduArea, saveButton, deleteButton, refreshButton),
	            () -> {
	                businessFacade.saveContent(chapterId, componentId, persian, urdu);
	                return null;
	            },
	            ignored -> {
	                JOptionPane.showMessageDialog(this, "مواد کامیابی سے محفوظ ہو گیا۔");
	                loadContent();
	            },
	            e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadContent));
	}

	private void deleteContent() {
	    int chapterIndex = chapterComboBox.getSelectedIndex();
	    int componentIndex = componentComboBox.getSelectedIndex();
	    if (chapterIndex < 0 || componentIndex < 0) {
	        JOptionPane.showMessageDialog(this, "	برائے مہربانی ایک باب اور جزو منتخب کریں۔");
	        return;
	    }
	    final int chapterId = chapters.get(chapterIndex).getId();
	    final int componentId = components.get(componentIndex).getId();
	    int choice = JOptionPane.showConfirmDialog(
	        this,"Are you sure you want to delete this content?","	ڈیلیٹ کرنے کی تصدیق کریں",JOptionPane.YES_NO_OPTION);
	    if (choice != JOptionPane.YES_OPTION) {
	        return;
	    }
	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, persianArea, urduArea, saveButton, deleteButton, refreshButton),
	            () -> {
	                businessFacade.removeContent(chapterId, componentId);
	                return null;
	            },
	            ignored -> {
	                JOptionPane.showMessageDialog(this, "مواد کامیابی سے ڈیلیٹ ہو گیا۔");
	                loadContent();
	            },
	            e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadContent));
	}
    private String componentNameInUrdu(String type) {

        switch (type) {
            case "LEARNING_OBJECTIVES":
                return "سیکھنے کے مقاصد";

            case "PERSIAN_DIALOGUE":
                return "فارسی مکالمہ";

            case "PERSIAN_READING_PASSAGE":
                return "فارسی پڑھنے کا متن";

            case "URDU_TRANSLATION_OR_EXPLANATION":
                return "اردو ترجمہ یا وضاحت";

            case "GRAMMAR_OR_LANGUAGE_NOTE":
                return "قواعد اور زبان کے نکات";

            case "EXAMPLES":
                return "مثالیں";

            case "EXERCISES":
                return "مشقیں";

            case "GLOSSARY":
                return "فرہنگ";
            case "LESSON_TEXT":
                return "باب کا متن";

            default:
                return type;
        }
    }


	@Override
	public void update(Observable subject) {
	
	    if (!(subject instanceof LearningEventSource)) {
	        return;
	    }
	
	    LearningEventDTO event =((LearningEventSource) subject).getLatestEvent();
	
	    if (event == null) {
	        return;
	    }
	
	    Runnable refresh = () -> {
	
	        if ("STRUCTURE_UPDATED".equals(event.getType())) {
	
	            int index = chapterComboBox.getSelectedIndex();
	
	            if (index >= 0 && index < chapters.size()) {
	
	                int selectedChapterId = chapters.get(index).getId();
	
	                if (selectedChapterId == event.getChapterId()) {
	                    refreshComponentsFromEvent();
	                }
	            }
	
	        } else if (
	            "CHAPTER_CREATED".equals(event.getType()) ||
	            "CHAPTER_UPDATED".equals(event.getType()) ||
	            "CHAPTER_DELETED".equals(event.getType())) {
	
	            refreshChaptersFromEvent();
	        }
	    };
	
	    if (SwingUtilities.isEventDispatchThread()) {
	        refresh.run();
	    } else {
	        SwingUtilities.invokeLater(refresh);
	    }
	}


	private void refreshComponentsFromEvent() {
	
	    int chapterIndex = chapterComboBox.getSelectedIndex();
	
	    if (chapterIndex < 0 || chapterIndex >= chapters.size()) {
	        return;
	    }
	
	    int oldComponentId = -1;
	    int oldIndex = componentComboBox.getSelectedIndex();
	
	    if (oldIndex >= 0 && oldIndex < components.size()) {
	        oldComponentId = components.get(oldIndex).getId();
	    }
	    String oldPersian = persianArea.getText();
	    String oldUrdu = urduArea.getText();
	    boolean oldContentExists = contentExists;
	
	    final int chapterId = chapters.get(chapterIndex).getId();
	    final int targetOldComponentId = oldComponentId;
	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, saveButton, deleteButton, refreshButton),
	            () -> businessFacade.listConfiguredComponents(chapterId),
	            latestComponents -> {
	                int newSelectedIndex = -1;
	                loadingComponents = true;
	                try {
	                    componentComboBox.removeAllItems();
	                    components.clear();
	                    for (UC2ChapterComponentDTO component : latestComponents) {
	                        if (component.getId() == targetOldComponentId) {
	                            newSelectedIndex = components.size();
	                        }
	                        components.add(component);
	                        componentComboBox.addItem(
	                                component.getDisplayOrder() + " - "
	                                + componentNameInUrdu(component.getComponentType()));
	                    }
	                    componentComboBox.setSelectedIndex(newSelectedIndex);
	                } finally {
	                    loadingComponents = false;
	                }
	                if (newSelectedIndex >= 0) {
	                    persianArea.setText(oldPersian);
	                    urduArea.setText(oldUrdu);
	                    contentExists = oldContentExists;
	                } else {
	                    persianArea.setText("");
	                    urduArea.setText("");
	                    contentExists = false;
	                }
	                updateActionButtons();
	            },
	            e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::refreshComponentsFromEvent));
	}

	private void refreshChaptersFromEvent() {

	    int oldIndex = chapterComboBox.getSelectedIndex();
	    int oldChapterIdTmp = -1;

	    if (oldIndex >= 0 && oldIndex < chapters.size()) {
	        oldChapterIdTmp = chapters.get(oldIndex).getId();
	    }
	    final int oldChapterId = oldChapterIdTmp;

	    RemoteTask.run(
	            this,
	            Arrays.asList(chapterComboBox, componentComboBox, saveButton, deleteButton, refreshButton),
	            () -> businessFacade.listChapters(),
	            latestChapters -> {
	                loadingChapters = true;
	                try {
	                    chapterComboBox.removeAllItems();
	                    chapters.clear();
	                    int newIndex = -1;
	                    for (UC1ChapterDTO chapter : latestChapters) {
	                        if (chapter.getId() == oldChapterId) {
	                            newIndex = chapters.size();
	                        }
	                        chapters.add(chapter);
	                        chapterComboBox.addItem(chapter.getId() + " - " + chapter.getTitle());
	                    }
	                    chapterComboBox.setSelectedIndex(newIndex);
	                } finally {
	                    loadingChapters = false;
	                }
	                if (oldChapterId > 0 && chapterComboBox.getSelectedIndex() == -1) {
	                    loadComponents();
	                }
	                updateActionButtons();
	            },
	            e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::refreshChaptersFromEvent));
	}


}
