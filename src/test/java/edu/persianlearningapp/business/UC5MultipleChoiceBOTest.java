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
private UC5MultipleChoiceQuestionDTO questionWithPrompt(String prompt) {
UC5MultipleChoiceQuestionDTO question = new UC5MultipleChoiceQuestionDTO.Builder().chapterId(1).prompt(prompt).displayOrder(0).build();
question.addOption(new UC5AnswerOptionDTO((short) 0, "کتاب", (short) 1, true));
question.addOption(new UC5AnswerOptionDTO((short) 0, "قلم", (short) 2, false));
return question;
}
@Test
void validQuestionIsAccepted() {
UC5MultipleChoiceQuestionDTO question = questionWithPrompt("کتاب کا مطلب کیا ہے؟");
assertDoesNotThrow(() -> business.validateQuestion(question));
}
@Test
void nullQuestionIsRejected() {
assertThrows(BusinessException.class, () -> business.validateQuestion(null));
}
@Test
void blankPromptIsRejected() {
UC5MultipleChoiceQuestionDTO question = questionWithPrompt("   ");
assertThrows(BusinessException.class, () -> business.validateQuestion(question));
}
}