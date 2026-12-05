# Iteration 4 acceptance test report

**Verification date** 5 December 2026

The build, full JUnit suite, and one-PC deployment passed. The classroom demo
on two physical PCs and the response-time measurements across that LAN are
pending.

## Test environment

- Windows, with the packaged Swing client and RMI server in separate folders on
  one PC. The registry and service used distinct localhost TCP ports.
- JDK 26 for compilation with `--release 8`. Java 8u401 for the test suite and
  packaged application. JUnit Jupiter 5.14.4 with Swing display tests enabled.
- A temporary XAMPP MariaDB 10.4.32 database with MySQL Connector/J 8.4.0. The
  database was initialized with the five scripts in the deployment guide.

## Acceptance evidence

| Check | Result | Evidence |
|---|---|---|
| Separate artifacts and client boundary | Pass | Built `client.jar`, `server.jar`, and `shared-contract.jar` independently. Verified Java 8 class files and identical shared JARs on both sides. The client JAR contains its UI and remote adapter, and the server JAR contains business logic and data access. The JDBC driver is installed beside the server JAR in `dist/lib/`. |
| Local launch and configuration | Pass | Loaded both external configuration files from the deployment layout. The server reported `RMI ready`, both TCP ports were reachable, and the packaged Swing window opened after connecting. |
| Contract and serialization | Pass | Verified version compatibility, Persian and Urdu data transfer, and rejection of incompatible versions and serialization failures. Contract tests check that exercise presentation DTOs hide correct answers and accepted alternatives before submission. |
| Functional and score parity | Pass | Exercised UC-01 through UC-12 over RMI. For all five question types, the suite compared per-question scores, totals, statuses, and corrective feedback with the direct local business logic. It covered correct, mixed, nearly correct, and unanswered responses. |
| Connection and submission failures | Pass | Tests covered invalid configuration, missing registry or service, service shutdown, reconnect, and a dropped reply after submission. Swing preserved answers and required a new explicit confirmation before retrying an uncertain submission. |
| Transaction rollback and concurrent clients | Pass | Verified that a failed update rolls back its data and revision. Four clients read and wrote independent chapters, one of four competing edits from the same revision succeeded, and four learner attempts returned their own scores and feedback. |
| Persistent data after server restart | Pass | Restarted the packaged RMI server on the same ports while the database stayed running. The saved chapter title, lesson text, glossary, and all 100 questions were still available. Submitting the same correct answers again returned 100% and 100 feedback entries. |
| Swing responsiveness | Pass | Swing tests verified that remote work runs off the event-dispatch thread, callbacks update the UI on that thread, and controls recover after the operation. |
| Iterations 1 through 4 JUnit suite | Pass | **427 of 427 tests passed** across 35 test classes, with 0 failures, 0 skips, and 0 aborts. The run enabled the database, RMI, concurrency, and parity suites. The application test schema had zero leftover fixture rows after the suite. |
| Two-physical-PC classroom deployment | Pending | The one-PC run used separate client and server folders and processes. The second-PC connection and firewall behavior still need to be demonstrated on the classroom LAN. |

The initial suite run exposed an open modal error dialog in the admin failure
tests that could delay a later Swing callback. Those tests now wait for their
dialogs to appear and close them after each case. The full suite passed on rerun.

## Response times on one PC

These are the slowest of three measurements for each operation over localhost
after connection setup. The exercise contained 100 multiple-choice questions.
The SRS response-time target is three seconds on the classroom LAN. The local
measurements leave the classroom LAN performance check pending.

| Operation | Slowest observed |
|---|---:|
| List chapters | 6.3 ms |
| Read chapter details | 15.4 ms |
| Save a chapter rename | 12.2 ms |
| Retrieve a 100-question exercise | 56.5 ms |
| Submit and evaluate a 100-question exercise | 41.0 ms |

## Pending classroom demonstration

Follow [the two-PC deployment procedure](DEPLOYMENT_README.md#4-run-on-two-pcs).
On the second PC, record the TCP checks for the configured registry and service
ports, the Swing client opening, a chapter read, and an exercise score with
feedback. Repeat the administration, browse, detail, and 100-question checks
across the classroom LAN and record their response times against the three-second
target.
