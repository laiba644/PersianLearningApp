package edu.persianlearningapp.business;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
public class ExerciseConfigurationBO implements IExerciseConfigurationBO {
    private final IDALFacade dal;
    public ExerciseConfigurationBO(IDALFacade dal) {
        this.dal = dal;
    }
    @Override
    public ExerciseConfigurationDTO getConfiguration(int chapterId) {
        requireExistingChapter(chapterId);
        return dal.findExerciseConfiguration(chapterId);
    }
    @Override
    public void saveConfiguration(ExerciseConfigurationDTO configuration) {
        if (configuration == null) {
            throw new BusinessException(
                    "باب کی مشقوں کا انتخاب فراہم کریں۔");
        }
        requireExistingChapter(configuration.getChapterId());
        dal.saveExerciseConfiguration(configuration);
    }
    private void requireExistingChapter(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException(
                    "باب کی شناخت صفر سے بڑی ہونی چاہیے۔");
        }
        if (dal.findById(chapterId) == null) {
            throw new BusinessException(
                    "منتخب باب موجود نہیں ہے۔");
        }
    }
}