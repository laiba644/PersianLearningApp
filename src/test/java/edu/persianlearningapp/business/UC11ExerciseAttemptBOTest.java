package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import edu.persianlearningapp.DTO.*;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO.MatchingPair;
import edu.persianlearningapp.business.UC11ExerciseAttemptBO.Phase;

class UC11ExerciseAttemptBOTest {
	private static final int CHAPTER = 1;
	private static final double EPS = 1e-9;

	private UC5MultipleChoiceQuestionDTO mcq() {
		UC5MultipleChoiceQuestionDTO q = new UC5MultipleChoiceQuestionDTO.Builder().questionId(11).chapterId(CHAPTER)
				.prompt("درست جواب").displayOrder(1).build();
		q.addOption(new UC5AnswerOptionDTO((short) 1, "آب", (short) 1, true));
		q.addOption(new UC5AnswerOptionDTO((short) 2, "نان", (short) 2, false));
		return q;
	}

	private UC6VocabularyMatchingQuestionDTO matching() {
		UC6VocabularyMatchingQuestionDTO q = new UC6VocabularyMatchingQuestionDTO(12, CHAPTER, "جوڑے", 2);
		q.addPair(new UC6MatchingPairDTO(1, "آب", "پانی", 1));
		q.addPair(new UC6MatchingPairDTO(2, "نان", "روٹی", 2));
		q.addPair(new UC6MatchingPairDTO(3, "کتاب", "کتاب", 3));
		return q;
	}

	private UC7SentenceCompletionQuestionDTO completion() {
		UC7SentenceCompletionQuestionDTO q = new UC7SentenceCompletionQuestionDTO(13, CHAPTER, "من ___ دارم", "کتاب",
				3);
		q.addAlternative(new UC7UC8AcceptedAlternative(1, 13, "دفتر", 1));
		return q;
	}

	private UC8TranslationQuestionDTO translation() {
		UC8TranslationQuestionDTO q = new UC8TranslationQuestionDTO(14, CHAPTER, "سلام", "آب نان", 4);
		q.addAlternative(new UC7UC8AcceptedAlternative(2, 14, "صبح بخیر", 1));
		return q;
	}

	private UC11PersianTypingReadDTO typing() {
		return new UC11PersianTypingReadDTO(15, CHAPTER, "فارسی لکھیں", 5, "کتاب", Arrays.asList("دفتر"));
	}

	private List<ExerciseQuestionDTO> questions() {
		return Arrays.asList(typing(), translation(), matching(), mcq(), completion());
	}

	private UC11ExerciseAttemptBO attempt() {
		return new UC11ExerciseAttemptBO(CHAPTER, questions());
	}

	private ExerciseResponseDTO typed(String s) {
		return ExerciseResponseDTO.forTypedAnswer(s);
	}

	private ExerciseResponseDTO option(int id) {
		return ExerciseResponseDTO.forMultipleChoice(id);
	}

	private ExerciseResponseDTO pairs(MatchingPair... p) {
		return ExerciseResponseDTO.forMatching(Arrays.asList(p));
	}

	private MatchingPair pair(String l, String r) {
		return new MatchingPair(l, r);
	}

	private void score(QuestionResultDTO r, double expected, QuestionResultStatusEnum status) {
		assertEquals(expected, r.getScore(), EPS);
		assertEquals(status, r.getStatus());
	}

	private ExerciseResultDTO submit(UC11ExerciseAttemptBO a) {
		a.requestSubmission();
		return a.confirmSubmission();
	}

	@Test
	void loadsQuestionsInSavedOrder() {
		UC11ExerciseAttemptBO a = attempt();
		for (int i = 0; i < 5; i++) {
			a.goToQuestion(i);
			assertEquals(11 + i, a.getCurrentQuestion().getQuestionId());
		}
		assertEquals(CHAPTER, a.getChapterId());
	}

	@Test
	void preservesAllFiveResponseFormsDuringNavigation() {
		UC11ExerciseAttemptBO a = attempt();
		a.saveResponse(11, option(1));
		a.saveResponse(12, pairs(pair("آب", "پانی")));
		a.saveResponse(13, typed("کتاب"));
		a.saveResponse(14, typed("صبح بخیر"));
		a.saveResponse(15, typed("دفتر"));
		a.goToQuestion(4);
		a.goToQuestion(0);
		assertEquals(Integer.valueOf(1), a.getResponse(11).getSelectedOptionId());
		assertEquals("پانی", a.getResponse(12).getMatchingPairs().get(0).getRightText());
		assertEquals("کتاب", a.getResponse(13).getTypedAnswer());
		assertEquals("صبح بخیر", a.getResponse(14).getTypedAnswer());
		assertEquals("دفتر", a.getResponse(15).getTypedAnswer());
		assertTrue(a.getUnansweredQuestionIds().isEmpty());
	}

	@Test
	void requiresConfirmationAndRejectsInvalidTransitions() {
		UC11ExerciseAttemptBO a = attempt();
		assertEquals(Phase.IN_PROGRESS, a.getPhase());
		assertThrows(BusinessException.class, a::confirmSubmission);
		assertThrows(BusinessException.class, a::cancelSubmission);
		a.requestSubmission();
		assertEquals(Phase.CONFIRMATION, a.getPhase());
		assertThrows(BusinessException.class, () -> a.saveResponse(11, option(1)));
		assertThrows(BusinessException.class, () -> a.goToQuestion(2));
		assertThrows(BusinessException.class, a::requestSubmission);
		a.confirmSubmission();
		assertEquals(Phase.COMPLETED, a.getPhase());
		assertThrows(BusinessException.class, a::confirmSubmission);
		assertThrows(BusinessException.class, () -> a.saveResponse(11, option(1)));
	}

	@Test
	void cancelPreservesResponsesAndAllowsEditing() {
		UC11ExerciseAttemptBO a = attempt();
		a.saveResponse(13, typed("کتاب"));
		a.goToQuestion(2);
		assertEquals(Arrays.asList(11, 12, 14, 15), a.requestSubmission());
		a.cancelSubmission();
		assertEquals(Phase.IN_PROGRESS, a.getPhase());
		assertEquals(2, a.getCurrentQuestionIndex());
		assertEquals("کتاب", a.getResponse(13).getTypedAnswer());
		a.saveResponse(13, typed("دفتر"));
		assertEquals("دفتر", a.getResponse(13).getTypedAnswer());
	}

	@Test
	void confirmedUnansweredQuestionsReceiveZero() {
		UC11ExerciseAttemptBO a = attempt();
		a.saveResponse(11, option(1));
		a.saveResponse(13, typed("  ؟ "));
		assertEquals(Arrays.asList(12, 13, 14, 15), a.requestSubmission());
		ExerciseResultDTO result = a.confirmSubmission();
		assertEquals(20.0, result.getOverallScore(), EPS);
		for (int i = 1; i < 5; i++)
			score(result.getQuestionResults().get(i), 0, QuestionResultStatusEnum.UNANSWERED);
		assertSame(result, a.getResult());
	}

	@Test
	void allUnansweredProducesCompleteZeroResult() {
		ExerciseResultDTO r = submit(attempt());
		assertEquals(5, r.getQuestionResults().size());
		assertEquals(0.0, r.getOverallScore(), EPS);
		for (QuestionResultDTO q : r.getQuestionResults())
			score(q, 0, QuestionResultStatusEnum.UNANSWERED);
	}

	@Test
	void failureReturnsToActiveAttemptWithoutPartialResult() {
		UC11ExerciseAttemptBO a = attempt();
		a.saveResponse(11, option(99));
		a.saveResponse(15, typed("دفتر"));
		a.requestSubmission();
		assertThrows(BusinessException.class, a::confirmSubmission);
		assertNull(a.getResult());
		assertEquals(Phase.IN_PROGRESS, a.getPhase());
		assertEquals(Integer.valueOf(99), a.getResponse(11).getSelectedOptionId());
		assertEquals("دفتر", a.getResponse(15).getTypedAnswer());
		a.saveResponse(11, option(1));
		assertEquals(40.0, submit(a).getOverallScore(), EPS);
	}

	@Test
	void evaluatingStateBlocksMutationsAndFailurePreservesConfirmedAnswers() {
		final UC11ExerciseAttemptBO[] holder = new UC11ExerciseAttemptBO[1];
		UC11EvaluationBO evaluator = new UC11EvaluationBO() {
			@Override
			public ExerciseResultDTO evaluate(int id, List<ExerciseQuestionDTO> qs,
					Map<Integer, ExerciseResponseDTO> rs) {
				assertEquals(Phase.EVALUATING, holder[0].getPhase());
				assertThrows(BusinessException.class, () -> holder[0].saveResponse(11, option(2)));
				assertThrows(BusinessException.class, holder[0]::cancelSubmission);
				assertEquals(Integer.valueOf(1), rs.get(11).getSelectedOptionId());
				assertThrows(UnsupportedOperationException.class, () -> rs.clear());
				throw new BusinessException("Controlled evaluation failure");
			}
		};
		holder[0] = new UC11ExerciseAttemptBO(CHAPTER, questions(), evaluator);
		holder[0].saveResponse(11, option(1));
		holder[0].requestSubmission();
		assertThrows(BusinessException.class, holder[0]::confirmSubmission);
		assertEquals(Phase.IN_PROGRESS, holder[0].getPhase());
		assertNull(holder[0].getResult());
		assertEquals(Integer.valueOf(1), holder[0].getResponse(11).getSelectedOptionId());
	}

	@Test
	void rejectsInvalidNavigationAndResponseTypes() {
		UC11ExerciseAttemptBO a = attempt();
		assertThrows(BusinessException.class, () -> a.goToQuestion(-1));
		assertThrows(BusinessException.class, () -> a.goToQuestion(5));
		assertThrows(BusinessException.class, () -> a.saveResponse(999, option(1)));
		assertThrows(BusinessException.class, () -> a.saveResponse(11, typed("آب")));
		assertThrows(BusinessException.class, () -> a.saveResponse(13, option(1)));
		assertThrows(BusinessException.class, () -> a.saveResponse(15, null));
	}

	@Test
	void rejectsEmptyWrongChapterAndDuplicateQuestions() {
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(CHAPTER, Collections.emptyList()));
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(2, questions()));
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(CHAPTER, Arrays.asList(mcq(), mcq())));
		UC11PersianTypingReadDTO p = typing();
		p.setDisplayOrder(1);
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(CHAPTER, Arrays.asList(mcq(), p)));
	}

	@Test
	void rejectsMalformedConfiguredQuestionData() {
		UC5MultipleChoiceQuestionDTO q = mcq();
		q.getOptions().get(0).setCorrect(false);
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(CHAPTER, Arrays.asList(q)));
		UC7SentenceCompletionQuestionDTO c = completion();
		c.setModelCompletion(" ");
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(CHAPTER, Arrays.asList(c)));
		UC11PersianTypingReadDTO p = new UC11PersianTypingReadDTO(15, CHAPTER, "سوال", 5, "کتاب",
				Arrays.asList("كِتاب"));
		assertThrows(BusinessException.class, () -> new UC11ExerciseAttemptBO(CHAPTER, Arrays.asList(p)));
	}

	@Test
	void defensiveCopiesProtectConfiguredData() {
		UC5MultipleChoiceQuestionDTO q = mcq();
		UC11ExerciseAttemptBO a = new UC11ExerciseAttemptBO(CHAPTER, Arrays.asList(q));
		q.getOptions().get(0).setCorrect(false);
		q.setPrompt("changed");
		UC5MultipleChoiceQuestionDTO copy = (UC5MultipleChoiceQuestionDTO) a.getCurrentQuestion();
		copy.getOptions().get(0).setCorrect(false);
		assertThrows(UnsupportedOperationException.class, () -> a.getQuestions().clear());
		assertEquals("درست جواب", a.getCurrentQuestion().getPrompt());
		a.saveResponse(11, option(1));
		assertEquals(100.0, submit(a).getOverallScore(), EPS);
	}

	@Test
	void rejectsEnglishAndMixedScriptWithoutLosingValidAnswer() {
		UC11ExerciseAttemptBO a = attempt();
		for (int id : new int[] { 13, 14, 15 }) {
			a.saveResponse(id, typed("سلام"));
			assertThrows(BusinessException.class, () -> a.saveResponse(id, typed("Hello")));
			assertThrows(BusinessException.class, () -> a.saveResponse(id, typed("سلام Hello")));
			assertEquals("سلام", a.getResponse(id).getTypedAnswer());
			a.saveResponse(id, typed("سلام، 123!"));
			a.saveResponse(id, typed(""));
		}
	}

	@Test
	void mcqCorrectIncorrectUnansweredAndFeedback() {
		UC11MultipleChoiceEvaluationBO s = new UC11MultipleChoiceEvaluationBO();
		QuestionResultDTO r = s.evaluate(mcq(), option(1));
		score(r, 100, QuestionResultStatusEnum.CORRECT);
		assertEquals("آب", r.getLearnerAnswer());
		assertEquals("آب", r.getModelAnswer());
		score(s.evaluate(mcq(), option(2)), 0, QuestionResultStatusEnum.INCORRECT);
		score(s.evaluate(mcq(), null), 0, QuestionResultStatusEnum.UNANSWERED);
		assertThrows(BusinessException.class, () -> s.evaluate(mcq(), option(99)));
	}

	@Test
	void matchingCorrectPartialIncorrectAndMissing() {
		UC11VocabularyMatchingEvaluationBO s = new UC11VocabularyMatchingEvaluationBO();
		score(s.evaluate(matching(), pairs(pair("آب", "پانی"), pair("نان", "روٹی"), pair("کتاب", "کتاب"))), 100,
				QuestionResultStatusEnum.CORRECT);
		score(s.evaluate(matching(), pairs(pair("آب", "پانی"), pair("نان", "پانی"))), 100.0 / 3,
				QuestionResultStatusEnum.INCORRECT);
		score(s.evaluate(matching(), pairs(pair("آب", "روٹی"))), 0, QuestionResultStatusEnum.INCORRECT);
		score(s.evaluate(matching(), pairs(pair("آب", null))), 0, QuestionResultStatusEnum.UNANSWERED);
	}

	@Test
	void duplicateMatchingPairsDoNotIncreaseScore() {
		score(new UC11VocabularyMatchingEvaluationBO().evaluate(matching(),
				pairs(pair("آب", "پانی"), pair("آب", "پانی"))), 100.0 / 3, QuestionResultStatusEnum.INCORRECT);
	}

	@Test
	void completionNormalizesAndAcceptsAlternatives() {
		UC11SentenceCompletionEvaluationBO s = new UC11SentenceCompletionEvaluationBO();
		score(s.evaluate(completion(), typed("  كِـتاب؟ ")), 100, QuestionResultStatusEnum.CORRECT);
		score(s.evaluate(completion(), typed("دفتر")), 100, QuestionResultStatusEnum.CORRECT);
		score(s.evaluate(completion(), typed("آب")), 0, QuestionResultStatusEnum.INCORRECT);
		score(s.evaluate(completion(), typed("  ")), 0, QuestionResultStatusEnum.UNANSWERED);
	}

	@Test
	void normalizationUnicodeLettersDiacriticsWhitespaceAndPunctuation() {
		assertEquals("آب یکی", TextNormalizer.normalize("ا\u0653ب،\t يـكِی؟"));
		assertEquals("", TextNormalizer.normalize(null));
	}

	@Test
	void bleuExactMatchesForOneThroughFourAndMoreTokens() {
		UC11TranslationEvaluationBO s = new UC11TranslationEvaluationBO();
		for (String text : Arrays.asList("آب", "آب نان", "آب نان شیر", "آب نان شیر چای", "آب نان شیر چای کتاب"))
			assertEquals(1.0, s.calculateBLEU(text, text), EPS);
		assertEquals(1.0, s.calculateBLEU("كِتاب، آب", "کتاب آب"), EPS);
	}

	@Test
	void bleuAddOneSmoothingAndClippedCounts() {
		UC11TranslationEvaluationBO s = new UC11TranslationEvaluationBO();
		assertEquals(0.5, s.calculateBLEU("آب", "نان"), EPS);
		assertEquals(Math.sqrt((2.0 / 3) * (1.0 / 2)), s.calculateBLEU("آب آب", "آب نان"), EPS);
	}

	@Test
	void bleuFourGramPrecisionAndBrevityPenalty() {
		UC11TranslationEvaluationBO s = new UC11TranslationEvaluationBO();
		assertEquals(Math.pow((4.0 / 5) * (3.0 / 4) * (2.0 / 3) * (1.0 / 2), 0.25),
				s.calculateBLEU("آب نان شیر چای", "آب نان شیر کتاب"), EPS);
		assertEquals(Math.exp(-1), s.calculateBLEU("آب", "آب نان"), EPS);
	}

	@Test
	void bleuEmptyBoundariesAndDeterminism() {
		UC11TranslationEvaluationBO s = new UC11TranslationEvaluationBO();
		assertEquals(0.0, s.calculateBLEU("؟", "آب"), EPS);
		assertEquals(0.0, s.calculateBLEU("آب", ""), EPS);
		double v = s.calculateBLEU("آب نان", "آب شیر");
		assertTrue(v > 0 && v < 1);
		assertEquals(v, s.calculateBLEU("آب نان", "آب شیر"), EPS);
	}

	@Test
	void translationUsesBestAlternativeAndSimilarityStatus() {
		UC11TranslationEvaluationBO s = new UC11TranslationEvaluationBO();
		score(s.evaluate(translation(), typed("صبح بخیر")), 100, QuestionResultStatusEnum.SIMILARITY);
		score(s.evaluate(translation(), typed("  ")), 0, QuestionResultStatusEnum.UNANSWERED);
		assertEquals("آب نان", s.evaluate(translation(), typed("صبح بخیر")).getModelAnswer());
	}

	@Test
	void levenshteinInsertionDeletionSubstitutionAndExact() {
		UC11PersianTypingEvaluationBO s = new UC11PersianTypingEvaluationBO();
		assertEquals(1, s.calculateLevenshteinDistance("آب", "آبا"));
		assertEquals(1, s.calculateLevenshteinDistance("آبا", "آب"));
		assertEquals(1, s.calculateLevenshteinDistance("آب", "آم"));
		assertEquals(0, s.calculateLevenshteinDistance("کتاب", "کتاب"));
		assertEquals(3, s.calculateLevenshteinDistance("", "نان"));
	}

	@Test
	void normalizedCharacterSimilarityAndBoundaries() {
		UC11PersianTypingEvaluationBO s = new UC11PersianTypingEvaluationBO();
		assertEquals(1.0, s.calculateSimilarity("كِـتاب؟", "کتاب"), EPS);
		assertEquals(0.75, s.calculateSimilarity("کتاب", "کباب"), EPS);
		assertEquals(0.0, s.calculateSimilarity("آب", "من"), EPS);
		assertEquals(0.0, s.calculateSimilarity("", "آب"), EPS);
		assertEquals(s.calculateSimilarity("کتاب", "کباب"), s.calculateSimilarity("کتاب", "کباب"), EPS);
	}

	@Test
	void typingUsesBestAlternativeAndSimilarityStatus() {
		UC11PersianTypingEvaluationBO s = new UC11PersianTypingEvaluationBO();
		score(s.evaluate(typing(), typed("دفتر")), 100, QuestionResultStatusEnum.SIMILARITY);
		score(s.evaluate(typing(), typed("")), 0, QuestionResultStatusEnum.UNANSWERED);
		assertEquals("کتاب", s.evaluate(typing(), typed("دفتر")).getModelAnswer());
	}

	@Test
	void mixedOverallUsesUnroundedEqualWeightAndProducesAllFeedback() {
		UC11ExerciseAttemptBO a = attempt();
		a.saveResponse(11, option(1));
		a.saveResponse(12, pairs(pair("آب", "پانی")));
		a.saveResponse(13, typed("آب"));
		a.saveResponse(14, typed("صبح بخیر"));
		a.saveResponse(15, typed("کباب"));
		ExerciseResultDTO r = submit(a);
		assertEquals((100 + 100.0 / 3 + 0 + 100 + 75) / 5, r.getOverallScore(), EPS);
		for (int i = 0; i < 5; i++) {
			QuestionResultDTO q = r.getQuestionResults().get(i);
			assertEquals(11 + i, q.getQuestionId());
			assertTrue(q.getScore() >= 0 && q.getScore() <= 100);
			assertNotNull(q.getModelAnswer());
		}
		assertEquals(CHAPTER, r.getChapterId());
		assertThrows(UnsupportedOperationException.class, () -> r.getQuestionResults().clear());
	}

	@Test
	void hundredQuestionEvaluationProducesAllScores() {
		List<ExerciseQuestionDTO> qs = new ArrayList<>();
		for (int i = 1; i <= 100; i++)
			qs.add(new UC11PersianTypingReadDTO(i, CHAPTER, "سوال", i, "کتاب", Collections.emptyList()));
		UC11ExerciseAttemptBO a = new UC11ExerciseAttemptBO(CHAPTER, qs);
		for (int i = 1; i <= 100; i++)
			a.saveResponse(i, typed("کتاب"));
		ExerciseResultDTO r = submit(a);
		assertEquals(100, r.getQuestionResults().size());
		assertEquals(100.0, r.getOverallScore(), EPS);
	}

	// A test-local DAL stub; existing shared StubDALFacade is not modified.
	private class LoadingStub extends StubDALFacade {
		final ExerciseConfigurationDTO config = new ExerciseConfigurationDTO(CHAPTER);
		boolean exists = true;
		boolean empty = false;
		final Set<ExerciseTypeEnum> reads = EnumSet.noneOf(ExerciseTypeEnum.class);

		@Override
		public UC1ChapterDTO findById(int id) {
			return exists && id == CHAPTER ? new UC1ChapterDTO(id, "باب") : null;
		}

		@Override
		public ExerciseConfigurationDTO findExerciseConfiguration(int id) {
			return config;
		}

		@Override
		public List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int id) {
			reads.add(ExerciseTypeEnum.MULTIPLE_CHOICE);
			return empty ? Collections.emptyList() : Arrays.asList(mcq());
		}

		@Override
		public List<UC6VocabularyMatchingQuestionDTO> findVocabularyMatchingByChapterId(int id) {
			reads.add(ExerciseTypeEnum.VOCABULARY_MATCHING);
			return Arrays.asList(matching());
		}

		@Override
		public List<UC7SentenceCompletionQuestionDTO> findByChapterId(int id) {
			reads.add(ExerciseTypeEnum.SENTENCE_COMPLETION);
			return Arrays.asList(completion());
		}

		@Override
		public List<UC8TranslationQuestionDTO> findTranslationsByChapterId(int id) {
			reads.add(ExerciseTypeEnum.TRANSLATION);
			return Arrays.asList(translation());
		}

		@Override
		public List<UC11PersianTypingReadDTO> findPersianTypingByChapterId(int id) {
			reads.add(ExerciseTypeEnum.PERSIAN_TYPING);
			return Arrays.asList(typing());
		}
	}

	@Test
	void loadingOnlyConfiguredTypesIncludingUC9ReadContract() {
		LoadingStub dal = new LoadingStub();
		dal.config.addExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
		dal.config.addExerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE);
		IUC11ExerciseAttemptBO a = new UC11ExerciseLoadingBO(dal).startExercise(CHAPTER);
		assertEquals(EnumSet.of(ExerciseTypeEnum.PERSIAN_TYPING, ExerciseTypeEnum.MULTIPLE_CHOICE), dal.reads);
		assertEquals(2, a.getQuestions().size());
		assertEquals(11, a.getQuestions().get(0).getQuestionId());
		assertEquals(15, a.getQuestions().get(1).getQuestionId());
	}

	@Test
	void loadingAllFiveConfiguredTypes() {
		LoadingStub dal = new LoadingStub();
		for (ExerciseTypeEnum t : ExerciseTypeEnum.values())
			dal.config.addExerciseType(t);
		assertEquals(5, new UC11ExerciseLoadingBO(dal).startExercise(CHAPTER).getQuestions().size());
		assertEquals(EnumSet.allOf(ExerciseTypeEnum.class), dal.reads);
	}

	@Test
	void loadingRejectsMissingChapterConfigurationAndEmptyQuestions() {
		LoadingStub dal = new LoadingStub();
		UC11ExerciseLoadingBO loader = new UC11ExerciseLoadingBO(dal);
		assertThrows(BusinessException.class, () -> loader.startExercise(0));
		assertThrows(BusinessException.class, () -> loader.startExercise(2));
		assertThrows(BusinessException.class, () -> loader.startExercise(CHAPTER));
		dal.config.addExerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE);
		dal.empty = true;
		assertThrows(BusinessException.class, () -> loader.startExercise(CHAPTER));
	}

	@Test
	void loadingRejectsForeignQuestionAndWrapsDataAccessFailure() {
		LoadingStub wrong = new LoadingStub() {
			@Override
			public List<UC11PersianTypingReadDTO> findPersianTypingByChapterId(int id) {
				return Arrays.asList(new UC11PersianTypingReadDTO(15, 2, "سوال", 1, "کتاب", Collections.emptyList()));
			}
		};
		wrong.config.addExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
		assertThrows(BusinessException.class, () -> new UC11ExerciseLoadingBO(wrong).startExercise(CHAPTER));
		LoadingStub failed = new LoadingStub() {
			@Override
			public UC1ChapterDTO findById(int id) {
				throw new DataAccessException("offline", null);
			}
		};
		BusinessException e = assertThrows(BusinessException.class,
				() -> new UC11ExerciseLoadingBO(failed).startExercise(CHAPTER));
		assertTrue(e.getCause() instanceof DataAccessException);
	}
}
