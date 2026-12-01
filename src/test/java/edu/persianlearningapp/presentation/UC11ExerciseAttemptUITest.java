package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.Component;
import java.awt.Container;
import java.util.*;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import edu.persianlearningapp.DTO.*;
import edu.persianlearningapp.business.UC11ExerciseAttemptBO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

class UC11ExerciseAttemptUITest {
	private <T extends Component> List<T> components(Component root, Class<T> type) {
		List<T> found = new ArrayList<>();
		if (type.isInstance(root))
			found.add(type.cast(root));
		if (root instanceof Container) {
			for (Component child : ((Container) root).getComponents())
				found.addAll(components(child, type));
		}
		return found;
	}

	private JButton button(UC11ExerciseAttemptUI ui, String text) {
		return components(ui, JButton.class).stream().filter(b -> text.equals(b.getText())).findFirst()
				.orElseThrow(AssertionError::new);
	}

	private JTextArea answer(UC11ExerciseAttemptUI ui) {
		return components(ui, JTextArea.class).stream().filter(JTextArea::isEditable).findFirst()
				.orElseThrow(AssertionError::new);
	}

	private boolean hasLabel(UC11ExerciseAttemptUI ui, String text) {
		return components(ui, JLabel.class).stream().anyMatch(l -> text.equals(l.getText()));
	}

	private UC11ExerciseAttemptBO attempt() {
		UC5MultipleChoiceQuestionDTO mcq = new UC5MultipleChoiceQuestionDTO.Builder().questionId(1).chapterId(1)
				.prompt("سوال").displayOrder(1).build();
		mcq.addOption(new UC5AnswerOptionDTO((short) 1, "آب", (short) 1, true));
		mcq.addOption(new UC5AnswerOptionDTO((short) 2, "نان", (short) 2, false));
		UC6VocabularyMatchingQuestionDTO matching = new UC6VocabularyMatchingQuestionDTO(2, 1, "جوڑے", 2);
		matching.addPair(new UC6MatchingPairDTO(1, "آب", "پانی", 1));
		matching.addPair(new UC6MatchingPairDTO(2, "نان", "روٹی", 2));
		return new UC11ExerciseAttemptBO(1,
				Arrays.asList(mcq, matching, new UC7SentenceCompletionQuestionDTO(3, 1, "من ___ دارم", "کتاب", 3),
						new UC8TranslationQuestionDTO(4, 1, "سلام", "صبح بخیر", 4),
						new UC11PersianTypingReadDTO(5, 1, "فارسی لکھیں", 5, "کتاب", Collections.emptyList())));
	}

	@Test
	void instructionsChangeForAllFiveQuestionTypes() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI("باب", attempt(), r -> fail("Unexpected submission"));
			String[] labels = { "درست جواب منتخب کریں۔", "ہر لفظ کو اس کے درست معنی سے ملائیں۔",
					"خالی جگہ پُر کرکے جملہ مکمل کریں۔", "دیے گئے متن کا ترجمہ لکھیں۔",
					"سوال کے مطابق فارسی میں جواب لکھیں۔" };
			for (int i = 0; i < labels.length; i++) {
				assertTrue(hasLabel(ui, labels[i]), labels[i]);
				if (i < 4)
					button(ui, "اگلا سوال").doClick();
			}
			assertFalse(button(ui, "اگلا سوال").isEnabled());
		});
	}

	@Test
	void mcqAndMatchingControlsPreserveResponsesAcrossNavigation() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UC11ExerciseAttemptBO a = attempt();
			UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI("باب", a, r -> fail("Unexpected submission"));
			JRadioButton water = components(ui, JRadioButton.class).stream().filter(b -> "آب".equals(b.getText()))
					.findFirst().orElseThrow(AssertionError::new);
			water.doClick();
			assertEquals(Integer.valueOf(1), a.getResponse(1).getSelectedOptionId());
			button(ui, "اگلا سوال").doClick();
			List<JComboBox> combos = components(ui, JComboBox.class);
			assertEquals(2, combos.size());
			combos.get(0).setSelectedItem("پانی");
			combos.get(1).setSelectedItem("روٹی");
			assertEquals(2, a.getResponse(2).getMatchingPairs().size());
			button(ui, "پچھلا سوال").doClick();
			assertTrue(components(ui, JRadioButton.class).stream()
					.anyMatch(b -> "آب".equals(b.getText()) && b.isSelected()));
			button(ui, "اگلا سوال").doClick();
			assertEquals("پانی", components(ui, JComboBox.class).get(0).getSelectedItem());
		});
	}

	@Test
	void typedControlsRejectEnglishAndMixedPasteButKeepValidAnswers() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			UC11ExerciseAttemptBO a = attempt();
			UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI("باب", a, r -> fail("Unexpected submission"));
			button(ui, "اگلا سوال").doClick();
			button(ui, "اگلا سوال").doClick();
			for (int id = 3; id <= 5; id++) {
				JTextArea input = answer(ui);
				input.setText("سلام");
				input.append(" Hello");
				assertEquals("سلام", input.getText());
				input.selectAll();
				input.replaceSelection("سلام Hello");
				assertEquals("سلام", input.getText());
				assertEquals("سلام", a.getResponse(id).getTypedAnswer());
				input.selectAll();
				input.replaceSelection("کتاب 123،");
				assertEquals("کتاب 123،", input.getText());
				input.setText("");
				assertEquals("", a.getResponse(id).getTypedAnswer());
				if (id < 5)
					button(ui, "اگلا سوال").doClick();
			}
		});
	}
}
