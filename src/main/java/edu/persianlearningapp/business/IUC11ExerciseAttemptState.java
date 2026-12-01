
package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;

public interface IUC11ExerciseAttemptState {

    default void saveResponse(int questionId,
            ExerciseResponseDTO response) {

        throw new BusinessException(
                "موجودہ حالت میں جواب تبدیل نہیں کیا جا سکتا۔");
    }

    default void goToQuestion(int questionIndex) {

        throw new BusinessException(
                "موجودہ حالت میں سوال تبدیل نہیں کیا جا سکتا۔");
    }

    default List<Integer> requestSubmission() {

        throw new BusinessException(
                "موجودہ حالت میں مشق جمع نہیں کی جا سکتی۔");
    }

    default void cancelSubmission() {

        throw new BusinessException(
                "جمع کرنے کی تصدیق زیر التوا نہیں ہے۔");
    }

    default ExerciseResultDTO confirmSubmission() {

        throw new BusinessException(
                "موجودہ حالت میں جمع کرنے کی تصدیق نہیں کی جا سکتی۔");
    }
}
