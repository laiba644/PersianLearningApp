package edu.persianlearningapp.business;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public class UC1ChapterBO implements IUC1ChapterBO {
    private static final int MAX_TITLE_LENGTH = 255;
    private final IDALFacade dal;
    private final LearningEventSource events;

    public UC1ChapterBO(IDALFacade dal, LearningEventSource events) {
        this.dal = dal;
        this.events = events;
    }

    @Override
    public int createChapter(String title) {
        String cleanTitle = validateAndCleanTitle(title);
        requireUniqueTitle(cleanTitle, 0);
        UC1ChapterDTO chapter = new UC1ChapterDTO(0, cleanTitle);
        int chapterId = dal.insert(chapter);
        events.publish(new LearningEventDTO("CHAPTER_CREATED", chapterId));
        return chapterId;
    }

    @Override
    public List<UC1ChapterDTO> listChapters() {
        return dal.findAll();
    }

    @Override
    public UC1ChapterDTO getChapter(int chapterId) {
        requirePositiveId(chapterId);
        UC1ChapterDTO chapter = dal.findById(chapterId);
        if (chapter == null) {
            throw new BusinessException("باب موجود نہیں ہے۔ شناخت: " + chapterId);
        }
        return chapter;
    }

    @Override
    public void renameChapter(int chapterId, String title) {
        if (!renameChapterIfCurrent(chapterId, title,
                cleanTitle -> dal.updateTitle(chapterId, cleanTitle))) {
            throw new BusinessException("باب موجود نہیں ہے۔ شناخت: " + chapterId);
        }
    }

    public boolean renameChapterIfCurrent(int chapterId, String title,
            Predicate<String> saveTitle) {
        requirePositiveId(chapterId);
        String cleanTitle = validateAndCleanTitle(title);
        getChapter(chapterId);
        requireUniqueTitle(cleanTitle, chapterId);
        if (!saveTitle.test(cleanTitle)) {
            return false;
        }
        events.publish(new LearningEventDTO("CHAPTER_UPDATED", chapterId));
        return true;
    }

    @Override
    public void deleteChapter(int chapterId, boolean confirmed) {
        requirePositiveId(chapterId);
        if (!confirmed) {
            return;
        }
        if (!deleteChapterIfCurrent(chapterId, () -> dal.deleteById(chapterId))) {
            throw new BusinessException("باب موجود نہیں ہے۔ شناخت: " + chapterId);
        }
    }

    public boolean deleteChapterIfCurrent(int chapterId, BooleanSupplier deleteChapter) {
        requirePositiveId(chapterId);
        if (!deleteChapter.getAsBoolean()) {
            return false;
        }
        events.publish(new LearningEventDTO("CHAPTER_DELETED", chapterId));
        return true;
    }

    private void requireUniqueTitle(String title, int excludedChapterId) {
        if (dal.existsByTitleExceptId(title, excludedChapterId)) {
            throw new BusinessException("اس عنوان کا باب پہلے سے موجود ہے۔");
        }
    }

    private String validateAndCleanTitle(String title) {
        if (title == null) {
            throw new BusinessException("باب کا عنوان درج کریں۔");
        }
        String cleanTitle = title.trim();
        if (cleanTitle.isEmpty()) {
            throw new BusinessException("باب کا عنوان درج کریں۔");
        }
        int characterCount = cleanTitle.codePointCount(0, cleanTitle.length());

        if (characterCount > MAX_TITLE_LENGTH) {
            throw new BusinessException("عنوان ۲۵۵ حروف سے زیادہ نہیں ہو سکتا۔");
        }
        String scriptPattern =
                "[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF"
              + "\\uFB50-\\uFDFF\\uFE70-\\uFEFF\\s،۔؟؛:()]+";
        if (!cleanTitle.matches(scriptPattern)) {
            throw new BusinessException("صرف اردو یا فارسی حروف لکھیں");
        }
        boolean hasLetter = cleanTitle.codePoints().anyMatch(Character::isLetter);
        if (!hasLetter) {
            throw new BusinessException("عنوان میں کم از کم ایک حرف ہونا ضروری ہے");
        }
        return cleanTitle;
    }

    private void requirePositiveId(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException("باب کی شناخت صفر سے بڑی ہونی چاہیے۔");
        }
    }
}
