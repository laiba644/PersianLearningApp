# Iteration 2: Team Class Names

Use the existing project and packages. Every package below starts with `edu.persianlearningapp`.

Use `UC5`, `UC6`, `UC7`, or `UC8` at the start of use-case class names. Do not use a hyphen: `UC5MultipleChoiceBO` is valid; `UC5-MultipleChoiceBO` is not.

## Laiba: UC-05 Multiple-choice questions

| Package                  | Class / interface name      | Purpose                                   |
| ------------------------ | --------------------------- | ----------------------------------------- |
| `DTO`                    | `UC5MultipleChoiceQuestion` | Question data                             |
| `DTO`                    | `UC5AnswerOption`           | Option text, order, and correct selection |
| `presentation`           | `UC5MultipleChoiceUI`       | Screen                                    |
| `business`               | `UC5MultipleChoiceBO`       | Validation and operations                 |
| `dao`                    | `UC5MultipleChoiceDAO`      | DAO interface                             |
| `dao.mysql`              | `UC5MySQLMultipleChoiceDAO` | SQL implementation                        |
| `business` (test folder) | `UC5MultipleChoiceBOTest`   | Business tests                            |

## Rabia: UC-06 Vocabulary matching

| Package                  | Class / interface name          | Purpose                               |
| ------------------------ | ------------------------------- | ------------------------------------- |
| `DTO`                    | `UC6VocabularyMatchingQuestion` | Question data                         |
| `DTO`                    | `UC6MatchingPair`               | Left text, right text, and pair order |
| `presentation`           | `UC6VocabularyMatchingUI`       | Screen                                |
| `business`               | `UC6VocabularyMatchingBO`       | Validation and operations             |
| `dao`                    | `UC6VocabularyMatchingDAO`      | DAO interface                         |
| `dao.mysql`              | `UC6MySQLVocabularyMatchingDAO` | SQL implementation                    |
| `business` (test folder) | `UC6VocabularyMatchingBOTest`   | Business tests                        |

## Zohaib: UC-07 Sentence completion

| Package                  | Class / interface name          | Purpose                                |
| ------------------------ | ------------------------------- | -------------------------------------- |
| `DTO`                    | `UC7SentenceCompletionQuestion` | Incomplete sentence and model answer   |
| `DTO`                    | `UC7UC8AcceptedAlternative` (shared)  | Other accepted answers and their order |
| `presentation`           | `UC7SentenceCompletionUI`       | Screen                                 |
| `business`               | `UC7SentenceCompletionBO`       | Validation and operations              |
| `dao`                    | `UC7SentenceCompletionDAO`      | DAO interface                          |
| `dao.mysql`              | `UC7MySQLSentenceCompletionDAO` | SQL implementation                     |
| `business` (test folder) | `UC7SentenceCompletionBOTest`   | Business tests                         |

## Faseeh: UC-08 Translation questions

| Package                  | Class / interface name         | Purpose                                     |
| ------------------------ | ------------------------------ | ------------------------------------------- |
| `DTO`                    | `UC8TranslationQuestion`       | Source text and model translation           |
| `DTO`                    | `UC7UC8AcceptedAlternative` (shared) | Other accepted translations and their order |
| `presentation`           | `UC8TranslationUI`             | Screen                                      |
| `business`               | `UC8TranslationBO`             | Validation and operations                   |
| `dao`                    | `UC8TranslationDAO`            | DAO interface                               |
| `dao.mysql`              | `UC8MySQLTranslationDAO`       | SQL implementation                          |
| `business` (test folder) | `UC8TranslationBOTest`         | Business tests                              |

## Shared classes: one copy for the whole team

Shared classes keep their names without a UC prefix.

| Package                  | Names                                                    | Purpose                                              |
| ------------------------ | -------------------------------------------------------- | ---------------------------------------------------- |
| `DTO`                    | `ExerciseQuestion`                                       | Common parent of the four question classes           |
| `DTO`                    | `ExerciseType`                                           | Enum for the four exercise types                     |
| `DTO`                    | `UC7UC8AcceptedAlternative`                                    | Shared by UC-07 and UC-08                            |
| `DTO`                    | `ExerciseConfiguration`                                  | Chapter's selected exercise types                    |
| `business`               | `ExerciseConfigurationBO`, `QuestionOrderBO`             | Shared configuration and chapter-wide question order |
| `dao`                    | `ExerciseConfigurationDAO`, `QuestionOrderDAO`           | Shared DAO interfaces                                |
| `dao.mysql`              | `MySQLExerciseConfigurationDAO`, `MySQLQuestionOrderDAO` | Shared SQL implementations                           |
| `business`               | `IBusinessFacade`, `BusinessFacade`                      | Shared business facade; Faseeh coordinates this work |
| `dao` / `dao.mysql`      | `IDALFacade` / `DALFacade`                               | Extend the existing DAL facade                       |
| `dao` / `dao.mysql`      | `AbstractDAOFactory` / `MySQLDAOFactory`                 | Extend the existing factories                        |
| `presentation`           | `MainFrame`                                              | Connect screens together                             |
| `edu.persianlearningapp` | `App`                                                    | Connect objects at startup                           |
| `observer`               | `Observable`, `Observer`, `LearningEventSource`          | Reuse existing notification classes                  |

## File locations

| Item               | Location                                                                 |
| ------------------ | ------------------------------------------------------------------------ |
| Main classes       | `src/main/java` followed by the package folders                          |
| Test classes       | `src/test/java` followed by the package folders                          |
| Example            | `src/main/java/edu/persianlearningapp/business/UC5MultipleChoiceBO.java` |
| Database additions | `database/iteration2_migration.sql`                                      |

The `.java` filename must match the public class or interface name. Keep Java 8 compatibility. These names apply to the new Iteration 2 code; existing Iteration 1 classes keep their current names. Database table names do not change.
