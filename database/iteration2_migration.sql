USE persian_learning_app_team;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS chapter_exercise_types (
    chapter_id INT NOT NULL,
    exercise_type ENUM(
        'MULTIPLE_CHOICE',
        'VOCABULARY_MATCHING',
        'SENTENCE_COMPLETION',
        'TRANSLATION'
    ) NOT NULL,
    is_enabled TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (chapter_id, exercise_type),
    CONSTRAINT fk_exercise_type_chapter
        FOREIGN KEY (chapter_id) REFERENCES chapters(chapter_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exercise_questions (
    question_id INT NOT NULL AUTO_INCREMENT,
    chapter_id INT NOT NULL,
    exercise_type ENUM(
        'MULTIPLE_CHOICE',
        'VOCABULARY_MATCHING',
        'SENTENCE_COMPLETION',
        'TRANSLATION'
    ) NOT NULL,
    prompt MEDIUMTEXT NOT NULL,
    display_order INT NOT NULL,
    PRIMARY KEY (question_id),
    UNIQUE KEY uq_exercise_question_order (chapter_id, display_order),
    KEY ix_exercise_question_type (chapter_id, exercise_type),
    CONSTRAINT fk_exercise_question_chapter
        FOREIGN KEY (chapter_id) REFERENCES chapters(chapter_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS question_options (
    option_id INT NOT NULL AUTO_INCREMENT,
    question_id INT NOT NULL,
    option_text MEDIUMTEXT NOT NULL,
    display_order INT NOT NULL,
    is_correct TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (option_id),
    UNIQUE KEY uq_question_option_order (question_id, display_order),
    CONSTRAINT fk_option_question
        FOREIGN KEY (question_id) REFERENCES exercise_questions(question_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS matching_pairs (
    pair_id INT NOT NULL AUTO_INCREMENT,
    question_id INT NOT NULL,
    left_text MEDIUMTEXT NOT NULL,
    right_text MEDIUMTEXT NOT NULL,
    display_order INT NOT NULL,
    PRIMARY KEY (pair_id),
    UNIQUE KEY uq_matching_pair_order (question_id, display_order),
    CONSTRAINT fk_pair_question
        FOREIGN KEY (question_id) REFERENCES exercise_questions(question_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS question_model_answers (
    question_id INT NOT NULL,
    model_answer MEDIUMTEXT NOT NULL,
    PRIMARY KEY (question_id),
    CONSTRAINT fk_model_answer_question
        FOREIGN KEY (question_id) REFERENCES exercise_questions(question_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS question_alternatives (
    alternative_id INT NOT NULL AUTO_INCREMENT,
    question_id INT NOT NULL,
    answer_text MEDIUMTEXT NOT NULL,
    display_order INT NOT NULL,
    PRIMARY KEY (alternative_id),
    UNIQUE KEY uq_question_alternative_order (question_id, display_order),
    CONSTRAINT fk_alternative_question
        FOREIGN KEY (question_id) REFERENCES exercise_questions(question_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
