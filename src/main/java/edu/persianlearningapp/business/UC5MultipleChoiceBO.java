package edu.persianlearningapp.business;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IUC5MultipleChoiceDAO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

public class UC5MultipleChoiceBO implements IUC5MultipleChoiceBO {
	private final IDALFacade dal;
private final IUC5MultipleChoiceDAO mcq;
public UC5MultipleChoiceBO(IDALFacade dal, IUC5MultipleChoiceDAO mcq) {
    this.dal = dal;
    this.mcq = mcq;
}
@Override
public int createQuestion(UC5MultipleChoiceQuestionDTO question) {
    validateQuestion(question);
    if (question.getQuestionId() != 0) {
        throw new BusinessException("نئے سوال کی شناخت صفر ہونی چاہیے۔");
    }
    for (UC5AnswerOptionDTO option : question.getOptions()) {
        if (option.getOptionId() != 0) {
            throw new BusinessException("نئے سوال کے اختیارات کی شناخت صفر ہونی چاہیے۔");
        }
    }
    requireExistingChapter(question.getChapterId());
    return mcq.insertQuestion(question);
}
@Override
public List<UC5MultipleChoiceQuestionDTO> listQuestions(int chapterId) {
    requireExistingChapter(chapterId);
    return mcq.findQuestionsByChapterId(chapterId);
}
@Override
public UC5MultipleChoiceQuestionDTO getQuestion(int chapterId, int questionId) {
    requirePositiveQuestionId(questionId);
    requireExistingChapter(chapterId);
    UC5MultipleChoiceQuestionDTO question = mcq.findQuestionById(chapterId, questionId);
    if (question == null) {
        throw new BusinessException("منتخب باب میں یہ سوال موجود نہیں ہے۔");
    }
    return question;
}
@Override
public void updateQuestion(UC5MultipleChoiceQuestionDTO question) {
    validateQuestion(question);
    UC5MultipleChoiceQuestionDTO savedQuestion = getQuestion(question.getChapterId(), question.getQuestionId());
    if (question.getDisplayOrder() != savedQuestion.getDisplayOrder()) {
        throw new BusinessException("سوال کی ترتیب بدلنے کے لیے مشترکہ ترتیب والا عمل استعمال کریں۔");
    }
    requireOwnedOptions(savedQuestion, question);
    boolean updated = mcq.updateQuestion(question);
    if (!updated) {
        throw new BusinessException("منتخب سوال اب موجود نہیں ہے۔");
    }
}
@Override
public void deleteQuestion(int chapterId, int questionId, boolean confirmed) {
    if (!confirmed) {
        return;
    }
    requirePositiveQuestionId(questionId);
    requireExistingChapter(chapterId);
    boolean deleted = mcq.deleteQuestion(chapterId, questionId);
    if (!deleted) {
        throw new BusinessException("منتخب باب میں یہ سوال موجود نہیں ہے۔");
    }
}
private void requireExistingChapter(int chapterId) {
    if (chapterId <= 0) {
        throw new BusinessException("درست باب منتخب کریں۔");
    }
    if (dal.findById(chapterId) == null) {
        throw new BusinessException("منتخب باب موجود نہیں ہے۔");
    }
}
private void requirePositiveQuestionId(int questionId) {
    if (questionId <= 0) {
        throw new BusinessException("درست سوال منتخب کریں۔");
    }
}
private void requireOwnedOptions(UC5MultipleChoiceQuestionDTO savedQuestion, UC5MultipleChoiceQuestionDTO editedQuestion) {
    Set<Short> savedIds = new HashSet<Short>();
    for (UC5AnswerOptionDTO option : savedQuestion.getOptions()) {
        savedIds.add(option.getOptionId());
    }
    for (UC5AnswerOptionDTO option : editedQuestion.getOptions()) {
        short optionId = option.getOptionId();
        if (optionId > 0 && !savedIds.contains(optionId)) {
            throw new BusinessException("اختیار منتخب سوال کا حصہ نہیں ہے۔");
        }
    }
}
    public void validateQuestion(UC5MultipleChoiceQuestionDTO question) {
        if (question == null) {
            throw new InvalidMCQException("سوال فراہم کریں۔");
        }
        if (question.getChapterId() <= 0) {
            throw new InvalidMCQException("درست باب منتخب کریں۔");
        }
        if (question.getDisplayOrder() < 0 || (question.getQuestionId() != 0 && question.getDisplayOrder() == 0)) {
        	throw new InvalidMCQException("سوال کی ترتیب درست نہیں ہے۔");
        	}
        if (isBlank(question.getPrompt())) {
            throw new InvalidMCQException("سوال کا متن درج کریں۔");
        }
        validateOptions(question.getOptions());
    }
    private void validateOptions(List<UC5AnswerOptionDTO> options) {
        if (options == null || options.size() < 2) {
            throw new InvalidMCQException("کم از کم دو اختیارات درج کریں۔");
        }
        if (options.size() > Short.MAX_VALUE) {
            throw new InvalidMCQException("اختیارات کی تعداد مقررہ حد سے زیادہ ہے۔");
        }
        Set<String> optionTexts = new HashSet<String>();
        Set<Short> optionOrders = new HashSet<Short>();
        Set<Short> optionIds = new HashSet<Short>();
        boolean correctFound = false;
        for (UC5AnswerOptionDTO option : options) {
            if (option == null) {
                throw new InvalidMCQException("اختیار کی معلومات مکمل کریں۔");
            }
            if (isBlank(option.getOptionText())) {
                throw new InvalidMCQException("ہر اختیار کا متن درج کریں۔");
            }
            String comparisonText = option.getOptionText().trim();
            if (!optionTexts.add(comparisonText)) {
                throw new InvalidMCQException("ایک جیسے اختیارات درج نہیں کیے جا سکتے۔");
            }
            short position = option.getDisplayOrder();
            if (position <= 0 || !optionOrders.add(position)) {
                throw new InvalidMCQException("ہر اختیار کی ترتیب مثبت اور الگ ہونی چاہیے۔");
            }
            short optionId = option.getOptionId();
            if (optionId < 0) {
                throw new InvalidMCQException("اختیار کی شناخت منفی نہیں ہو سکتی۔");
            }
            if (optionId > 0 && !optionIds.add(optionId)) {
                throw new InvalidMCQException("ایک اختیار کی شناخت دوبارہ استعمال نہیں ہو سکتی۔");
            }
           if (option.isCorrect()) {
                if (correctFound) {
                    throw new InvalidMCQException("صرف ایک درست جواب منتخب کریں۔");
                }
                correctFound = true;
            }
        }
        if (!correctFound) {
            throw new InvalidMCQException("ایک درست جواب منتخب کریں۔");
        }
    }
    private boolean isBlank(String text) {
        if (text == null || text.isEmpty()) {
            return true;
        }
        return text.codePoints().allMatch(codePoint ->
                Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint));
    }
}