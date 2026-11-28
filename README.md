# Persian Learning App

A Java 8 desktop application for managing Persian lessons and Persian-Urdu vocabulary. Iteration 3 adds a Persian-typing editor with accepted alternatives to the chapter exercise configuration.

## Features and team

| Member | Chapter management | Exercise authoring |
| --- | --- | --- |
| Laiba | UC1: Create, view, rename and delete chapters | UC5: Write multiple-choice questions and mark the correct option |
| Zohaib | UC2: Select chapter components and set their order | UC7: Write sentence-completion questions with accepted answers |
| Faseeh | UC3: Add, edit and remove Persian and Urdu instructional content | UC8: Write translation questions with a main answer and ordered alternatives |
| Rabia | UC4: Manage Persian words and their Urdu meanings | UC6: Create vocabulary-matching questions using Persian-Urdu pairs |

To add questions, select a chapter, enable the exercise type in its configuration and open the corresponding editor. Use question ordering to arrange exercises within the chapter.

## Run in Eclipse

1. Clone the iteration branch.

   ```bash
   git clone --branch iteration3 https://github.com/SoftwareConstructionAndDev/26-fall-se3005-project-group-1.git
   ```

2. In Eclipse, select **File > Import > General > Existing Projects into Workspace**. Choose the folder containing `.project`. Set the project compiler to Java 8 and the text encoding to UTF-8.
3. Place MySQL Connector/J at `lib/mysql-connector-j-8.4.0.jar`.
4. Start MySQL using Laragon or XAMPP. For a fresh database, run the following scripts in order.

   | Order | Script | Purpose |
   | --- | --- | --- |
   | 1 | [schema.sql](database/schema.sql) | Create the database and chapter, component, content and glossary tables |
   | 2 | [iteration2_migration.sql](database/iteration2_migration.sql) | Add exercise configuration, questions, options, matching pairs and answers |
   | 3 | [uc5_option_smallint_migration.sql](database/uc5_option_smallint_migration.sql) | Update the MCQ option ID and display-order column types |
   | 4 | [uc9_persian_typing_migration.sql](database/uc9_persian_typing_migration.sql) | Enable Persian typing in exercise configuration and question records |

   For an existing Iteration 2 database, apply the pending UC-09 migration after the scripts listed above it.

5. Check the local MySQL settings in [DatabaseConnection.java](src/main/java/edu/persianlearningapp/dao/mysql/DatabaseConnection.java). The defaults are host `localhost`, port `3306`, database `persian_learning_app_team`, user `root` and an empty password.
6. Open [App.java](src/main/java/edu/persianlearningapp/App.java) and select **Run As > Java Application**.

## Architecture

Swing screens call the business facade. Business objects validate requests and use the data-access facade to read or save records. MySQL DAOs execute SQL through the shared database connection. DTOs carry data between layers, and observer notifications refresh dependent screens after changes.

## Run the tests

Right-click `src/test/java` in Eclipse and select **Run As > JUnit Test**. If the JUnit library is missing, select **Build Path > Add Libraries > JUnit > JUnit 5**.

The business tests use in-memory DAL stubs to check validation, editing, question ordering and deletion. Use the project root as the working directory so the UC8 schema tests can read the migration file and check the deletion rules for related answers.

To run the UC-09 database integration tests, launch `UC9MySQLPersianTypingDAOIntegrationTest` as a JUnit test from the project root. Add the following to the Eclipse run configuration's VM arguments, using the host and port of an isolated MySQL or MariaDB server.

```text
-Duc9.integration.jdbcUrl=jdbc:mysql://127.0.0.1:3307/?characterEncoding=UTF-8
```

Set `UC9_TEST_DB_USER` and `UC9_TEST_DB_PASSWORD` in the run configuration's environment if needed. The suite defaults to the local `root` account with an empty password. The account must be able to create, migrate and drop the temporary `uc9_test_*` schema and create a trigger for the rollback test. JUnit skips these database tests when the JDBC URL is absent.

## Learning material

The reference text is [Farsi Ki Pehli Kitab by Professor Khan Sahab Qazi Fazle Haq](https://archive.org/details/FarsiKiPehliKitabByProfessorKhanSahabQaziFazleHaq). Administrators enter chapter text and vocabulary after database setup.
