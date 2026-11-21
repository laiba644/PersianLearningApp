USE persian_learning_app_team;

ALTER TABLE question_options
    MODIFY COLUMN option_id SMALLINT NOT NULL AUTO_INCREMENT,
    MODIFY COLUMN display_order SMALLINT NOT NULL;