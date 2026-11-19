package edu.persianlearningapp.business;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IQuestionOrderDAO;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class QuestionOrderBO {
    private final IDALFacade dal;
    private final IQuestionOrderDAO questionOrderDAO;
    public QuestionOrderBO(IDALFacade dal, IQuestionOrderDAO questionOrderDAO) {
        this.dal = dal;
        this.questionOrderDAO = questionOrderDAO;
    }
    public List<Integer> getQuestionOrder(int chapterId) {
        requireExistingChapter(chapterId);
        return questionOrderDAO.findQuestionIdsInOrder(chapterId);
    }
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
        requireExistingChapter(chapterId);
        if (questionIds == null) {
            throw new BusinessException("سوالات کی ترتیب فراہم کریں۔");
        }
        List<Integer> newOrder = new ArrayList<Integer>(questionIds);
        Set<Integer> uniqueIds = new HashSet<Integer>();
        for (Integer questionId : newOrder) {
            if (questionId == null || questionId <= 0) {
                throw new BusinessException("سوال کی شناخت درست نہیں ہے۔");
            }
            if (!uniqueIds.add(questionId)) {
                throw new BusinessException("ایک سوال ترتیب میں دوبارہ شامل نہیں ہو سکتا۔");
            }
        }
        List<Integer> savedIds = questionOrderDAO.findQuestionIdsInOrder(chapterId);
        Set<Integer> existingIds = new HashSet<Integer>(savedIds);
        if (!uniqueIds.equals(existingIds)) {
            throw new BusinessException("ترتیب میں اسی باب کے تمام سوالات ایک ایک بار شامل کریں۔");
        }
        questionOrderDAO.saveQuestionOrder(chapterId, newOrder);
    }
    private void requireExistingChapter(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException("باب کی شناخت صفر سے بڑی ہونی چاہیے۔");
        }
        if (dal.findById(chapterId) == null) {
            throw new BusinessException("منتخب باب موجود نہیں ہے۔");
        }
    }
}