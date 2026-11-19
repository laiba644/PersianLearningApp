package edu.persianlearningapp.business;
import edu.persianlearningapp.DTO.ExerciseConfiguration;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IExerciseConfigurationDAO;
public class ExerciseConfigurationBO {
    private final IDALFacade dal;
    private final IExerciseConfigurationDAO configurationDAO;
    public ExerciseConfigurationBO(
            IDALFacade dal,
            IExerciseConfigurationDAO configurationDAO) {
        this.dal = dal;
        this.configurationDAO = configurationDAO;
    }
    public ExerciseConfiguration getConfiguration(int chapterId) {
        requireExistingChapter(chapterId);
        return configurationDAO.findExerciseConfiguration(chapterId);
    }
    public void saveConfiguration(ExerciseConfiguration configuration) {
        if (configuration == null) {
            throw new BusinessException(
                    "باب کی مشقوں کا انتخاب فراہم کریں۔");
        }
        requireExistingChapter(configuration.getChapterId());
        configurationDAO.saveExerciseConfiguration(configuration);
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