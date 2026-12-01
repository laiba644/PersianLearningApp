package edu.persianlearningapp.business;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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
assertThrows(InvalidMCQException.class, () -> business.validateQuestion(question));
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
private static class MCQCreateStub extends StubDALFacade {
private boolean chapterExists = true;
private int insertCalls;
private UC5MultipleChoiceQuestionDTO receivedQuestion;
@Override
public UC1ChapterDTO findById(int chapterId) {
if (chapterExists && chapterId == 1) {
return new UC1ChapterDTO(1, "پہلا باب");
}
return null;
}
@Override
public int insertQuestion(UC5MultipleChoiceQuestionDTO question) {
insertCalls++;
receivedQuestion = question;
return 10;
}
}
@Test
void createValidQuestionReturnsGeneratedId() {
MCQCreateStub stub = new MCQCreateStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
int questionId = service.createQuestion(question);
assertEquals(10, questionId);
assertEquals(1, stub.insertCalls);
assertSame(question, stub.receivedQuestion);
}
@Test
void createInvalidQuestionDoesNotCallInsert() {
MCQCreateStub stub = new MCQCreateStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().prompt("").build());
assertThrows(BusinessException.class, () -> service.createQuestion(question));
assertEquals(0, stub.insertCalls);
}
@Test
void createQuestionForMissingChapterDoesNotCallInsert() {
MCQCreateStub stub = new MCQCreateStub();
stub.chapterExists = false;
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
assertThrows(BusinessException.class, () -> service.createQuestion(question));
assertEquals(0, stub.insertCalls);
}
@Test
void createQuestionWithExistingQuestionIdIsRejected() {
MCQCreateStub stub = new MCQCreateStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
assertThrows(BusinessException.class, () -> service.createQuestion(question));
assertEquals(0, stub.insertCalls);
}
@Test
void createQuestionWithExistingOptionIdIsRejected() {
MCQCreateStub stub = new MCQCreateStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().build());
question.getOptions().get(1).setOptionId((short) 7);
assertThrows(BusinessException.class, () -> service.createQuestion(question));
assertEquals(0, stub.insertCalls);
}
private static class MCQReadStub extends StubDALFacade {
private boolean chapterExists = true;
private int listCalls;
private int findCalls;
private int requestedChapterId;
private int requestedQuestionId;
private final List<UC5MultipleChoiceQuestionDTO> questions = new ArrayList<UC5MultipleChoiceQuestionDTO>();
private UC5MultipleChoiceQuestionDTO savedQuestion;
@Override
public UC1ChapterDTO findById(int chapterId) {
if (chapterExists && chapterId == 1) {
return new UC1ChapterDTO(1, "پہلا باب");
}
return null;
}
@Override
public List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int chapterId) {
listCalls++;
requestedChapterId = chapterId;
return questions;
}
@Override
public UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId) {
findCalls++;
requestedChapterId = chapterId;
requestedQuestionId = questionId;
return savedQuestion;
}
}
@Test
void listQuestionsReturnsChapterQuestions() {
MCQReadStub stub = new MCQReadStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
stub.questions.add(question);
List<UC5MultipleChoiceQuestionDTO> result = service.listQuestions(1);
assertEquals(1, result.size());
assertSame(question, result.get(0));
assertEquals(1, stub.listCalls);
assertEquals(1, stub.requestedChapterId);
}
@Test
void chapterWithoutQuestionsReturnsEmptyList() {
MCQReadStub stub = new MCQReadStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
List<UC5MultipleChoiceQuestionDTO> result = service.listQuestions(1);
assertTrue(result.isEmpty());
assertEquals(1, stub.listCalls);
}
@Test
void listQuestionsForMissingChapterIsRejected() {
MCQReadStub stub = new MCQReadStub();
stub.chapterExists = false;
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
assertThrows(BusinessException.class, () -> service.listQuestions(1));
assertEquals(0, stub.listCalls);
}
@Test
void getQuestionReturnsSavedQuestion() {
MCQReadStub stub = new MCQReadStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
UC5MultipleChoiceQuestionDTO question = withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
stub.savedQuestion = question;
UC5MultipleChoiceQuestionDTO result = service.getQuestion(1, 5);
assertSame(question, result);
assertEquals(1, stub.findCalls);
assertEquals(1, stub.requestedChapterId);
assertEquals(5, stub.requestedQuestionId);
}
@Test
void getMissingQuestionIsRejected() {
MCQReadStub stub = new MCQReadStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
assertThrows(BusinessException.class, () -> service.getQuestion(1, 5));
assertEquals(1, stub.findCalls);
}
@Test
void getQuestionWithZeroIdDoesNotCallQuestionDAO() {
MCQReadStub stub = new MCQReadStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);
assertThrows(BusinessException.class, () -> service.getQuestion(1, 0));
assertEquals(0, stub.findCalls);
}
private static class MCQWriteStub extends StubDALFacade {
private UC5MultipleChoiceQuestionDTO saved;
private UC5MultipleChoiceQuestionDTO updated;
private boolean writeSucceeds = true;
private int updateCalls;
private int deleteCalls;
private int deletedChapterId;
private int deletedQuestionId;

@Override
public UC1ChapterDTO findById(int chapterId) {
return chapterId == 1 ? new UC1ChapterDTO(1, "پہلا باب") : null;
}

@Override
public UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId) {
return saved;
}

@Override
public boolean updateQuestion(UC5MultipleChoiceQuestionDTO question) {
updateCalls++;
updated = question;
return writeSucceeds;
}

@Override
public boolean deleteQuestion(int chapterId, int questionId) {
deleteCalls++;
deletedChapterId = chapterId;
deletedQuestionId = questionId;
return writeSucceeds;
}
}

private UC5MultipleChoiceQuestionDTO savedQuestionForWriteTest() {
UC5MultipleChoiceQuestionDTO question =
withValidOptions(validQuestionBuilder().questionId(5).displayOrder(1).build());
question.getOptions().get(0).setOptionId((short) 10);
question.getOptions().get(1).setOptionId((short) 11);
return question;
}

@Test
void validEditWithExistingAndNewOptionsCallsUpdate() {
MCQWriteStub stub = new MCQWriteStub();
stub.saved = savedQuestionForWriteTest();
UC5MultipleChoiceQuestionDTO edit = withValidOptions(
validQuestionBuilder().questionId(5).displayOrder(1).prompt("نیا سوال").build());
edit.getOptions().get(0).setOptionId((short) 10);
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

service.updateQuestion(edit);

assertEquals(1, stub.updateCalls);
assertSame(edit, stub.updated);
}

@Test
void invalidEditDoesNotCallUpdate() {
MCQWriteStub stub = new MCQWriteStub();
stub.saved = savedQuestionForWriteTest();
UC5MultipleChoiceQuestionDTO edit = withValidOptions(
validQuestionBuilder().questionId(5).displayOrder(1).prompt("").build());
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

assertThrows(BusinessException.class, () -> service.updateQuestion(edit));
assertEquals(0, stub.updateCalls);
}

@Test
void changingQuestionOrderThroughEditDoesNotCallUpdate() {
MCQWriteStub stub = new MCQWriteStub();
stub.saved = savedQuestionForWriteTest();
UC5MultipleChoiceQuestionDTO edit = withValidOptions(
validQuestionBuilder().questionId(5).displayOrder(2).build());
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

assertThrows(BusinessException.class, () -> service.updateQuestion(edit));
assertEquals(0, stub.updateCalls);
}

@Test
void foreignOptionIdDoesNotCallUpdate() {
MCQWriteStub stub = new MCQWriteStub();
stub.saved = savedQuestionForWriteTest();
UC5MultipleChoiceQuestionDTO edit = savedQuestionForWriteTest();
edit.getOptions().get(1).setOptionId((short) 99);
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

assertThrows(BusinessException.class, () -> service.updateQuestion(edit));
assertEquals(0, stub.updateCalls);
}

@Test
void failedDaoUpdateIsReported() {
MCQWriteStub stub = new MCQWriteStub();
stub.saved = savedQuestionForWriteTest();
stub.writeSucceeds = false;
UC5MultipleChoiceQuestionDTO edit = savedQuestionForWriteTest();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

assertThrows(BusinessException.class, () -> service.updateQuestion(edit));
assertEquals(1, stub.updateCalls);
}

@Test
void unconfirmedDeleteDoesNotCallDao() {
MCQWriteStub stub = new MCQWriteStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

service.deleteQuestion(1, 5, false);

assertEquals(0, stub.deleteCalls);
}

@Test
void confirmedDeletePassesCorrectIdsToDao() {
MCQWriteStub stub = new MCQWriteStub();
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

service.deleteQuestion(1, 5, true);

assertEquals(1, stub.deleteCalls);
assertEquals(1, stub.deletedChapterId);
assertEquals(5, stub.deletedQuestionId);
}

@Test
void deletingMissingQuestionIsReported() {
MCQWriteStub stub = new MCQWriteStub();
stub.writeSucceeds = false;
UC5MultipleChoiceBO service = new UC5MultipleChoiceBO(stub, stub);

assertThrows(BusinessException.class, () -> service.deleteQuestion(1, 5, true));
assertEquals(1, stub.deleteCalls);
}
}