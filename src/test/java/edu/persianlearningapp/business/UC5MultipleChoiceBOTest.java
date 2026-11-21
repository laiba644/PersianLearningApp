package edu.persianlearningapp.business;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import edu.persianlearningapp.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestionDTO;
public class UC5MultipleChoiceBOTest {
private UC5MultipleChoiceBO business;
@BeforeEach
void setUp() {
StubDALFacade stub = new StubDALFacade();
business = new UC5MultipleChoiceBO(stub, stub);
}
private UC5MultipleChoiceQuestionDTO.Builder validQuestionBuilder() {
return new UC5MultipleChoiceQuestionDTO.Builder().chapterId(1).prompt("کتاب کا مطلب کیا ہے؟").displayOrder(0);
}
private UC5MultipleChoiceQuestionDTO withValidOptions(UC5MultipleChoiceQuestionDTO question) {
question.addOption(new UC5AnswerOptionDTO((short) 0, "کتاب", (short) 1, true));
question.addOption(new UC5AnswerOptionDTO((short) 0, "قلم", (short) 2, false));
return question;
}
@Test
void validQuestionIsAccepted() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
assertDoesNotThrow(() -> business.validateQuestion(question));
}
@Test
void nullQuestionIsRejected() {
assertThrows(BusinessException.class, () -> business.validateQuestion(null));
}
@Test
void blankPromptIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt("   ").build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void zeroChapterIdIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().chapterId(0).build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void negativeQuestionOrderIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().displayOrder(-1).build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void existingQuestionWithZeroOrderIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(0).build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void existingQuestionWithPositiveOrderIsAccepted() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
assertDoesNotThrow(() -> business.validateQuestion(question));
}
@Test
void oneOptionIsRejected() {
UC5MultipleChoiceQuestionDTO question = validQuestionBuilder().build();
question.addOption(new UC5AnswerOptionDTO((short) 0, "کتاب", (short) 1, true));
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void blankOptionTextIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setOptionText("   ");
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void duplicateOptionTextsAreRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setOptionText(" کتاب ");
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void noCorrectAnswerIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(0).setCorrect(false);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void twoCorrectAnswersAreRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setCorrect(true);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void nullOptionIsRejected() {
UC5MultipleChoiceQuestionDTO question = validQuestionBuilder().build();
question.addOption(null);
question.addOption(new UC5AnswerOptionDTO((short) 0, "قلم", (short) 2, true));
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void zeroOptionOrderIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(0).setDisplayOrder((short) 0);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void duplicateOptionOrdersAreRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setDisplayOrder((short) 1);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void negativeOptionIdIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(0).setOptionId((short) -1);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void duplicatePositiveOptionIdsAreRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
question.getOptions().get(0).setOptionId((short) 10);
question.getOptions().get(1).setOptionId((short) 10);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void distinctPositiveOptionIdsAreAccepted() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
question.getOptions().get(0).setOptionId((short) 10);
question.getOptions().get(1).setOptionId((short) 11);
assertDoesNotThrow(() -> business.validateQuestion(question));
}
@Test
void nullPromptIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt(null).build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void emptyPromptIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt("").build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void tabsAndNewlinesPromptIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt("\t\n").build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void nonBreakingSpacePromptIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt("\u00A0").build());
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void promptWithSurroundingWhitespaceIsAccepted() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt(" \tکتاب کا مطلب کیا ہے؟\n").build());
assertDoesNotThrow(() -> business.validateQuestion(question));
}
@Test
void nullOptionTextIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setOptionText(null);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void emptyOptionTextIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setOptionText("");
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void negativeOptionOrderIsRejected() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setDisplayOrder((short) -1);
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
@Test
void maximumPositiveOptionOrderIsAccepted() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setDisplayOrder(Short.MAX_VALUE);
assertDoesNotThrow(() -> business.validateQuestion(question));
}
@Test
void correctAnswerInLastOptionIsAccepted() {
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(0).setCorrect(false);
question.getOptions().get(1).setCorrect(true);
assertDoesNotThrow(() -> business.validateQuestion(question));
}
}