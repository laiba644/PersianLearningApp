
# Persian Learning App

A Java 8 application for managing Persian lessons, Persian–Urdu vocabulary and chapter exercises.

Iteration 4 converts the existing Swing desktop application into a distributed client/server application using Java RMI, while preserving the functionality and scoring rules of Iterations 1–3.

**Integration Branch:** `iteration4`

**Remote Contract Version:** `1.0`

**Technologies:** Java 8, Swing, Java RMI, MySQL, JDBC and JUnit 5.

---

## 1. Project Features

| Use Case | Functionality |
|---|---|
| UC-01 | Create, view, rename and delete chapters |
| UC-02 | Configure chapter components and their order |
| UC-03 | Manage Persian content and Urdu explanations |
| UC-04 | Manage Persian–Urdu glossary entries |
| UC-05 | Manage multiple-choice questions |
| UC-06 | Manage vocabulary-matching questions |
| UC-07 | Manage sentence-completion questions |
| UC-08 | Manage translation questions |
| UC-09 | Manage Persian-typing questions |
| UC-10 | Browse, select and read chapters |
| UC-11 | Attempt chapter exercises |
| UC-12 | View results and corrective feedback |

---

## 2. Team Members and Work Packages

| Member | Work Package | Responsibility |
|---|---|---|
| Zohaib | WP-01 | Remote contracts, shared DTOs, mapping and contract testing |
| Laiba | WP-02 | RMI server, business logic, DAL and server-side evaluation |
| Rabia | WP-03 | Swing client and remote business facade integration |
| Faseeh | WP-04 | Configuration, packaging, deployment and concurrency testing |

For detailed implementation instructions, see:

[Team Implementation Guide](WP01_INTEGRATION_README.md)

The implementation guide defines:

- Files to create.
- Files to move.
- Existing files to update.
- Package and source folder locations.
- Implementation order.
- Integration responsibilities.
- Testing requirements.
- Git workflow.

---

## 3. Iteration 4 Objectives

- Convert the desktop application into a distributed application.
- Execute the Swing presentation layer on the client.
- Execute business logic and data access on the server.
- Use Java RMI for client/server communication.
- Transfer serializable DTOs through shared remote contracts.
- Preserve existing functionality and scoring algorithms.
- Support multiple concurrent clients.
- Handle connection and remote operation failures.
- Produce independently deployable client and server artifacts.
- Prevent exposure of correct answers during exercise attempts.

---

## 4. Distributed Architecture

The application follows a distributed client/server architecture.

```text
CLIENT MACHINE
+----------------------------------+
| ClientMain                       |
| Swing Presentation Layer         |
| IClientBusinessFacade            |
| BusinessFacadeRmiClient          |
+----------------+-----------------+
                 |
                 | Java RMI
                 |
+----------------v-----------------+
| BusinessFacadeRmiService         |
| BusinessFacade                   |
| Business Objects (BOs)           |
| Evaluation Strategies            |
| Data Access Layer                |
| MySQL Database                   |
+----------------------------------+
SERVER MACHINE

Both processes use shared-contract.jar.
```

### Client Responsibilities

- Display administrator and learner interfaces.
- Retrieve data through the remote business facade.
- Maintain active learner responses.
- Confirm exercise submissions.
- Display server-calculated results.
- Handle network and connection failures.
- Preserve editable input when remote operations fail.

### Server Responsibilities

- Execute business logic.
- Validate incoming requests.
- Manage database operations.
- Execute exercise evaluation strategies.
- Calculate question and overall scores.
- Generate corrective feedback.
- Manage concurrent requests.
- Enforce transaction boundaries.

### Shared Responsibilities

- Define remote business interfaces.
- Define serializable DTOs.
- Define common contract enums.
- Define contract-safe exceptions.
- Define application contract version.

The client must not directly access the database,
DAOs, BOs or server-side evaluation strategies.

---

## 5. Target Project Structure

```text
scd2/
|
|-- shared/
|   `-- src/main/java/
|       `-- edu/persianlearningapp/
|           |-- DTO/
|           `-- remote/
|
|-- server/
|   `-- src/main/java/
|       `-- edu/persianlearningapp/
|           |-- BusinessServer.java
|           |-- business/
|           |-- dao/
|           |   `-- mysql/
|           `-- DTO/
|               `-- UC11PersianTypingReadDTO.java
|
|-- client/
|   `-- src/main/java/
|       `-- edu/persianlearningapp/
|           |-- ClientMain.java
|           |-- App.java
|           `-- presentation/
|
|-- src/
|   |-- main/java/
|   |   `-- edu/persianlearningapp/
|   |       |-- observer/
|   |       |-- DTO/
|   |       |   `-- LearningEventDTO.java
|   |       `-- remote/
|   |           `-- RmiConfig.java
|   |
|   `-- test/java/
|       `-- edu/persianlearningapp/
|
|-- database/
|-- lib/
|-- config/
|-- build/
|-- dist/
|
|-- .classpath
|-- .project
|-- .gitignore
|-- README.md
|-- WP01_INTEGRATION_README.md
|-- DEPLOYMENT_README.md
`-- ITERATION4_TEST_REPORT.md
```

This is the target Iteration 4 structure.
Some directories and implementation files are
pending completion by their assigned members.

Existing Java package names must remain unchanged.

The `shared` source root replaces the previous
`shared-contract` source root.

The generated shared artifact remains:

```text
shared-contract.jar
```

---

## 6. Shared Module

The shared module is located at:

```text
shared/src/main/java/
```

### Packages

```text
edu.persianlearningapp.DTO
edu.persianlearningapp.remote
```

### Chapter and Content DTOs

```text
UC1ChapterDTO.java
UC2ChapterComponentDTO.java
UC3ComponentContentDTO.java
UC4GlossaryEntryDTO.java
UC10ChapterReadingDTO.java
ComponentType.java
LearningMode.java
```

### Question Authoring DTOs

```text
ExerciseQuestionDTO.java
ExerciseConfigurationDTO.java
ExerciseTypeEnum.java

UC5AnswerOptionDTO.java
UC5MultipleChoiceQuestionDTO.java

UC6MatchingPairDTO.java
UC6VocabularyMatchingQuestionDTO.java

UC7SentenceCompletionQuestionDTO.java
UC8TranslationQuestionDTO.java
UC7UC8AcceptedAlternative.java

UC9PersianTypingQuestionDTO.java
UC9AcceptedAlternativeDTO.java
```

### Response and Result DTOs

```text
ExerciseResponseDTO.java
ExerciseResultDTO.java
QuestionResultDTO.java
QuestionResultStatusEnum.java

UC12QuestionFeedbackDTO.java
UC12ResultsDTO.java
UC12SimilarityTypeEnum.java
```

### Answer-Safe Presentation DTOs

```text
ExerciseChoiceDTO.java
ExerciseQuestionPresentationDTO.java
ExercisePresentationDTO.java
```

### Submission DTOs

```text
ExerciseQuestionSubmissionDTO.java
ExerciseSubmissionDTO.java
```

### Remote Contracts

```text
RemoteBusinessFacade.java
RemoteBusinessException.java
RemoteFailureTypeEnum.java
ContractVersion.java
```

### Shared Module Rules

- DTOs crossing the RMI boundary must be Serializable.
- Serializable classes must declare serialVersionUID.
- Java enums are automatically serializable.
- Shared DTOs must not depend on Swing, JDBC, BOs or DAOs.
- Learner presentation DTOs must not contain answer keys.
- Submission DTOs must not contain authoritative scores.
- Both client and server must use compatible contract versions.

---

## 7. Local and Server-Only DTOs

The following files are not remote exercise payloads.

| File | Location |
|---|---|
| ComponentType.java | Shared DTO package |
| LearningEventDTO.java | Existing local DTO package |
| UC11PersianTypingReadDTO.java | Server DTO package |

`ComponentType.java` is shared because both client
and server require the common enum.

`LearningEventDTO.java` supports local Observer
notifications and is not transferred through RMI.

`UC11PersianTypingReadDTO.java` contains model answers
and accepted alternatives required for server-side
Persian-typing evaluation.

It must not be sent to the learner client.

---

## 8. Remote Business Facade

The shared remote interface is:

```java
public interface RemoteBusinessFacade extends Remote {
    // Remote business operations
}
```

Every remote operation declares `RemoteException`.

Business failures are represented using
`RemoteBusinessException`.

The existing local `IBusinessFacade` and
`BusinessFacade` remain server-side business contracts.

The client uses a separate client-compatible gateway
because the existing local facade exposes server-side
business objects.

### RMI Components

| Component | Responsibility |
|---|---|
| RemoteBusinessFacade | Shared remote contract |
| BusinessFacadeRmiClient | Client-side RMI adapter |
| BusinessFacadeRmiService | Server-side RMI adapter |
| BusinessFacade | Existing business facade |
| BusinessServer | Server startup and registry binding |
| ClientMain | Client startup and remote connection |

The RMI implementation follows the architecture
demonstrated in the classroom CP and lecture slides.

---

## 9. Exercise Communication Flow

```text
Client requests exercise
          |
          v
Server loads configured questions
          |
          v
ExerciseDTOMapper
          |
          v
ExercisePresentationDTO
          |
          v
Client displays answer-safe questions
          |
          v
Learner enters responses
          |
          v
Learner confirms submission
          |
          v
ExerciseSubmissionDTO
          |
          v
Server validates submission
          |
          v
ExerciseDTOMapper
          |
          v
Existing evaluation strategies
          |
          v
ExerciseResultDTO
          |
          v
UC12ResultsBO
          |
          v
UC12ResultsDTO
          |
          v
Client displays results and feedback
```

### Exercise Mapping

The server uses:

```text
IExerciseDTOMapper.java
ExerciseDTOMapper.java
```

These files belong to:

```text
edu.persianlearningapp.business
```

The mapper is responsible for:

- Converting questions into answer-safe DTOs.
- Preserving configured question order.
- Separating matching choices from correct pairs.
- Validating exercise and chapter identifiers.
- Rejecting duplicate and unknown question identifiers.
- Converting remote responses into existing response DTOs.
- Preserving unanswered responses.

The server must retain the authoritative question and
presentation snapshot associated with each active exercise.

The client must not independently evaluate answers.

---

## 10. Design Patterns

Existing design patterns must be preserved during
the distributed migration.

| Pattern | Application |
|---|---|
| Facade | BusinessFacade and DALFacade |
| Strategy | Exercise evaluation strategies |
| State | Exercise attempt lifecycle |
| Observer | Local application notifications |
| Factory | Existing object creation mechanisms |
| Builder | Complex DTO construction |
| Proxy | Java RMI remote stub |
| Adapter | RMI client and server adapters |

### Strategy Design Pattern

The existing evaluation strategies support:

- Multiple-choice evaluation.
- Vocabulary-matching evaluation.
- Sentence-completion evaluation.
- Translation evaluation.
- Persian-typing evaluation.

All evaluation strategies remain on the server.

### State Design Pattern

The existing authoritative exercise lifecycle is
preserved on the server.

```text
IN_PROGRESS
     |
     v
CONFIRMATION
     |
     v
EVALUATING
     |
     v
COMPLETED
```

The client maintains only local response-entry and
presentation state.

### Observer Design Pattern

Observer notifications remain local to each process.

Swing observers and UI objects must not be transferred
through Java RMI.

---

## 11. SOLID Principles

The distributed implementation follows SOLID principles.

### Single Responsibility Principle

Client presentation, business logic, data access,
remote communication and DTO mapping have separate
responsibilities.

### Open/Closed Principle

Existing evaluation strategies can be extended without
changing unrelated scoring implementations.

### Liskov Substitution Principle

Implementations must respect the contracts defined
by their interfaces.

### Interface Segregation Principle

Remote clients depend on remote-compatible operations
rather than server-only business object interfaces.

### Dependency Inversion Principle

Business and presentation components depend on
appropriate abstractions instead of concrete remote
or database implementations.

---

## 12. Technologies and Requirements

| Technology | Purpose |
|---|---|
| Java 8 | Programming language |
| Swing | Graphical user interface |
| Java RMI | Distributed communication |
| MySQL | Database |
| JDBC | Database connectivity |
| Eclipse IDE | Development environment |
| JUnit 5 | Unit and integration testing |
| Git and GitHub | Version control |

### Required Software

- JDK 8.
- Eclipse IDE.
- MySQL Server.
- MySQL Connector/J.
- Git.
- JUnit 5.

The project uses hand-written test stubs where
necessary. Mockito is not used.

---

## 13. Project Setup

### Step 1: Clone Repository

```bash
git clone --branch iteration4 https://github.com/SoftwareConstructionAndDev/26-fall-se3005-project-group-1.git
```

```bash
cd 26-fall-se3005-project-group-1
```

If WP-01 has not yet been merged, use the reviewed
WP-01 feature branch for contract development.

### Step 2: Import into Eclipse

1. Open Eclipse.
2. Select File.
3. Select Import.
4. Select General.
5. Select Existing Projects into Workspace.
6. Select the cloned repository.
7. Finish importing the project.

### Step 3: Configure Java

Set the project compiler compatibility to Java 8.

Set text encoding to UTF-8 to preserve Persian and
Urdu text.

### Step 4: Configure Source Folders

The final Eclipse source folders are:

```text
shared/src/main/java
server/src/main/java
client/src/main/java
src/main/java
src/test/java
```

Add client and server source folders when their
physical directories are created.

Remove the old shared-contract source folder entry.

Retain the existing JRE, JDBC and JUnit entries.

### Step 5: Configure Libraries

The MySQL JDBC driver is located at:

```text
lib/mysql-connector-j-8.4.0.jar
```

Add the JDBC driver to the development build path.

The JDBC driver must not be included in the
distributed client artifact.

### Step 6: Clean Project

```text
Project > Clean
```

Run JUnit tests before committing changes.

---

## 14. Database Setup

Database setup is required on the server machine only.

Start MySQL using Laragon, XAMPP or another configured
MySQL installation.

The baseline database name is:

```text
persian_learning_app_team
```

### Database Scripts

Execute the following scripts in order for a fresh
database installation.

| Order | Script |
|---|---|
| 1 | database/schema.sql |
| 2 | database/iteration2_migration.sql |
| 3 | database/uc5_option_smallint_migration.sql |
| 4 | database/uc9_persian_typing_migration.sql |
| 5 | wp02_chapter_revision.sql |

For an existing database, apply only pending migrations
after inspecting the schema.

Back up existing data before applying migrations.

### Database Configuration

Set `db.url`, `db.user`, and `db.password` in `config/server.properties`.
The server checks the MySQL connection before publishing its RMI service
when launched with this file.

Default development coordinates:

```text
Host: localhost
Port: 3306
Database: persian_learning_app_team
```

Real database credentials must not be committed
to GitHub or distributed with the client.

---

## 15. RMI Configuration

Copy each `.properties.example` file to the matching `.properties` file,
then edit the server's MySQL settings for your machine.

```text
config/
|-- server.properties.example
|-- client.properties.example
|-- server.properties
`-- client.properties
```

### Server Configuration

```properties
rmi.host=127.0.0.1
rmi.registryPort=1099
rmi.exportPort=1100
rmi.serviceName=PersianLearning

db.url=jdbc:mysql://localhost:3306/persian_learning_app_team?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC
db.user=YOUR_DB_USER
db.password=
```

### Client Configuration

```properties
rmi.host=127.0.0.1
rmi.registryPort=1099
rmi.serviceName=PersianLearning
```

For two-machine execution, configure the client's
remote host and the server's advertised host using
the server's reachable LAN address. Both files must use the same registry
port and service name.

Example configuration files may be committed.

Actual configuration files containing credentials
must remain untracked.

---

## 16. Build and Deployment

Iteration 4 requires three separate artifacts.

```text
dist/
|-- shared-contract.jar
|-- server.jar
`-- client.jar
```

| Artifact | Contents |
|---|---|
| shared-contract.jar | DTOs, enums and remote contracts |
| server.jar | RMI service, BOs, DAL and evaluation strategies |
| client.jar | Swing UI and RMI client adapter |

### Build Order

```text
1. Build shared-contract.jar
2. Build server.jar using shared-contract.jar
3. Build client.jar using shared-contract.jar
```

The server and client must be compiled independently.

The client artifact must not contain:

- Business objects.
- Data access objects.
- MySQL JDBC driver.
- Server database configuration.
- Server evaluation strategies.
- Server-only question data.

Do not package the client using the combined Eclipse
bin directory.

### Build the JARs

Run `./build.ps1` from PowerShell with a JDK that supports `javac --release 8`
and the Connector/J file from the setup steps above. The build writes the
three JARs to `dist/` and copies the server's JDBC driver into `dist/lib/`.

### Windows Launch Scripts

`start-server.bat` and `start-client.bat` launch the matching JAR with its
configuration under `config/`. Either script also accepts a configuration
file path as its first argument.

---

## 17. Running the Distributed Application

Build the JARs and create the local configuration files before launching.

### Step 1: Start MySQL

Start MySQL on the server machine.

### Step 2: Start RMI Server

```powershell
./start-server.bat
```

The server must report successful initialization
and RMI registry binding.

### Step 3: Start Client

Open another terminal or use the client machine.

```powershell
./start-client.bat
```

You can also launch the JARs directly in separate terminals, starting the
server before the client.

```sh
java -jar dist/server.jar config/server.properties
java -jar dist/client.jar config/client.properties
```

### Local Machine Deployment

Run both server and client using localhost.

### Two-Machine Deployment

```text
Machine 1:
    MySQL Database
    RMI Registry
    Business Server

Machine 2:
    Swing Client
    Shared Contract
```

The server firewall must allow inbound TCP connections
on the configured registry and RMI service ports.

The MySQL database must remain inaccessible to clients.

The [deployment guide](DEPLOYMENT_README.md) has the full setup,
connectivity checks, and troubleshooting steps.

---

## 18. Contract Version Compatibility

The current remote application contract version is:

```text
1.0
```

The version is maintained in:

```text
ContractVersion.java
```

The client retrieves the server contract version
during connection initialization.

Incompatible versions must be rejected with an
understandable message.

Both processes must use compatible copies of the
shared contract artifact.

---

## 19. Exception Handling

The remote contract distinguishes business failures
from network and transport failures.

| Exception or Category | Purpose |
|---|---|
| RemoteException | RMI communication failure |
| RemoteBusinessException | Structured business failure |
| RemoteAccessException | Client-side remote failure handling |
| VALIDATION | Invalid request |
| BUSINESS | Business rule violation |
| CONFLICT | Conflicting data update |
| SERVER | Internal server failure |

The server must not expose:

- SQL queries.
- Database credentials.
- Internal exception causes.
- Sensitive stack traces.
- Unnecessary implementation details.

The client must preserve editable input when possible.

Requests with unknown execution outcomes must not
be automatically repeated.

---

## 20. Concurrent Client Support

The distributed server must support at least four
simultaneously connected clients.

Concurrent operations must preserve:

- Chapter integrity.
- Content integrity.
- Glossary integrity.
- Question integrity.
- Independent exercise attempts.
- Independent learner results.

The remote contract includes chapter revision
identifiers for detecting conflicting updates.

```text
Client A retrieves Revision R1
Client B retrieves Revision R1

Client A updates successfully.
Server generates Revision R2.

Client B attempts update using Revision R1.
Server rejects the conflicting update.
```

Revision verification and database mutation must
execute atomically on the server.

Revision identifiers alone do not enforce concurrency.
The server implementation and distributed tests must
verify the complete behavior.

---

## 21. Testing

The project uses JUnit 5.

Existing tests are located in:

```text
src/test/java/
```

### WP-01 Tests

| Test Class | Tests | Reported Status |
|---|---|---|
| WP01SerializationTest | 13 | Passed |
| WP01ContractTest | 15 | Passed |
| Total | 28 | Passed |

### Serialization Testing

Serialization tests verify:

- Serializable DTOs.
- Nested DTO graphs.
- Unicode text preservation.
- Null and optional values.
- Collection serialization.
- Remote exception serialization.
- Contract version compatibility.

### Contract Testing

Contract tests verify:

- Remote interface inheritance.
- RemoteException declarations.
- Answer-safe presentation DTOs.
- Exercise submission DTOs.
- Question identifier validation.
- Matching choice validation.
- Response mapping.
- Duplicate identifier rejection.
- Unknown identifier rejection.

### Running Tests in Eclipse

1. Right-click the test source folder.
2. Select Run As.
3. Select JUnit Test.
4. Verify that all tests pass.

If JUnit is unavailable:

```text
Build Path > Add Libraries > JUnit > JUnit 5
```

All existing regression tests must also be executed
after the distributed migration.

### WP-04 Concurrent Client Testing

Run `Wp04RmiConcurrencyIntegrationTest` as a JUnit 5 test while the RMI server
is running against a temporary MySQL test database initialized with the scripts
from section 14. The tests create their own chapters and delete them afterward.
Add the following VM argument in the Eclipse test run configuration.

```text
-Dwp04.rmi.integration=true
```

For a custom RMI endpoint, set `persian.rmi.host`, `persian.rmi.registryPort`,
and `persian.rmi.serviceName` as VM properties. The defaults are `127.0.0.1`,
`1099`, and `PersianLearning`.

### WP-04 Functional and Score Parity Testing

Run `Wp04RmiParityIntegrationTest` as a JUnit 5 test on the server machine
with the RMI server running against a temporary database. Use the same test
server configuration for the server and the JUnit run. The configuration lets
JUnit read the same questions directly through the local business layer for
comparison with the RMI results.

```text
-Dwp04.parity.serverConfig=config/server.properties
```

The suite exercises UC-01 through UC-12 over RMI. It compares overall scores,
per-question scores and corrective feedback for complete, mixed, nearly
correct and unanswered submissions.

### UC-09 Database Integration Testing

Run:

```text
UC9MySQLPersianTypingDAOIntegrationTest
```

Example VM argument for an isolated test database:

```text
-Duc9.integration.jdbcUrl=jdbc:mysql://127.0.0.1:3307/?characterEncoding=UTF-8
```

Configure the following environment variables
when required:

```text
UC9_TEST_DB_USER
UC9_TEST_DB_PASSWORD
```

The test account must be able to create, migrate and
drop temporary test schemas and create the trigger
required for rollback testing.

Database integration tests are skipped when the
required JDBC URL is absent.

Do not execute these tests against a production database.

---

## 22. Git Workflow

### Integration Branch

```text
iteration4
```

### Feature Branches

Each member develops their assigned work package
on a separate feature branch.

WP-01 branch:

```text
feature/zohaib-wp01-remote-contracts
```

Suggested remaining branches:

```text
feature/laiba-wp02-rmi-server
feature/rabia-wp03-rmi-client
feature/faseeh-wp04-deployment
```

Review and merge WP-01 before downstream integration.

### Development Rules

- Follow existing naming conventions.
- Do not duplicate existing classes.
- Do not rename existing Java packages.
- Do not modify unrelated work packages.
- Coordinate shared contract changes.
- Coordinate .classpath updates.
- Preserve previous iteration functionality.
- Use meaningful Git commit messages.
- Run tests before committing.
- Do not commit database credentials.
- Do not commit generated build artifacts.

---

## 23. Implementation Status

| Work Package | Status |
|---|---|
| WP-01 Remote Contracts and DTOs | Implemented; final repository verification pending |
| WP-02 RMI Server Implementation | Integration pending |
| WP-03 RMI Client Implementation | Integration pending |
| WP-04 Deployment and Testing | Local verification passed. Two-PC classroom acceptance pending. |

### WP-01 Deliverables

- [x] Serializable DTOs
- [x] Shared remote business interface
- [x] Answer-safe exercise presentation DTOs
- [x] Exercise submission DTOs
- [x] Contract-safe exceptions
- [x] Contract version representation
- [x] Exercise mapping interface
- [x] Exercise mapping implementation
- [x] Serialization tests
- [x] Remote contract and mapping tests
- [x] Team implementation guide
- [ ] Final shared-root and enum relocation verification
- [ ] Integration branch merge verification
- [ ] Final regression testing

---

## 24. Iteration 4 Acceptance Checklist

- [x] Shared contract compiles independently.
- [x] Server compiles independently.
- [x] Client compiles without server dependencies.
- [x] Client JAR excludes the JDBC driver and database-access code.
- [x] RMI server starts successfully.
- [x] Client connects successfully.
- [x] Contract version compatibility is verified.
- [x] All 12 use cases work remotely.
- [x] All five evaluation types execute on the server.
- [x] Existing scoring algorithms are preserved.
- [x] Correct answers remain hidden before submission.
- [x] Invalid submissions are rejected.
- [x] Failed requests do not corrupt persistent data.
- [x] Concurrent updates are handled safely.
- [x] Four simultaneous clients are supported.
- [x] Separate learner attempts remain independent.
- [x] Client handles server unavailability.
- [x] Client preserves responses during failures.
- [x] Swing UI remains responsive.
- [ ] SRS response-time targets are verified on the classroom LAN.
- [x] Local-machine deployment is verified.
- [ ] Two-machine deployment is verified.
- [x] All JUnit regression tests pass.
- [x] Deployment documentation is complete.
- [ ] Final SRS requirements are verified.

---

## 25. Documentation

| Document | Purpose |
|---|---|
| README.md | Overall project documentation |
| WP01_INTEGRATION_README.md | Team implementation guide |
| [DEPLOYMENT_README.md](DEPLOYMENT_README.md) | Build and deployment instructions |
| [ITERATION4_TEST_REPORT.md](ITERATION4_TEST_REPORT.md) | Distributed testing and acceptance results |

---

## 26. Learning Material

The application uses Persian learning content based on:

[Farsi Ki Pehli Kitab by Professor Khan Sahab Qazi Fazle Haq](https://archive.org/details/FarsiKiPehliKitabByProfessorKhanSahabQaziFazleHaq)

Administrators can enter Persian chapter content,
Urdu explanations, glossary entries and exercises
after database setup.
