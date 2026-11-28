USE persian_learning_app_team;
SET NAMES utf8mb4;

ALTER TABLE chapter_exercise_types
    MODIFY COLUMN exercise_type ENUM(
        'MULTIPLE_CHOICE',
        'VOCABULARY_MATCHING',
        'SENTENCE_COMPLETION',
        'TRANSLATION',
        'PERSIAN_TYPING'
    ) NOT NULL;

ALTER TABLE exercise_questions
    MODIFY COLUMN exercise_type ENUM(
        'MULTIPLE_CHOICE',
        'VOCABULARY_MATCHING',
        'SENTENCE_COMPLETION',
        'TRANSLATION',
        'PERSIAN_TYPING'
    ) NOT NULL;
