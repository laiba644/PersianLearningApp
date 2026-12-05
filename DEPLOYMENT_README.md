# Deploy the Iteration 4 RMI application

The Swing client connects to the Persian Learning RMI server. The server runs
the business logic, evaluates exercises, and connects to MySQL. You can run both
Java programs on one PC or put the client and server on two PCs on the same LAN.

## 1. Build the JARs

Use a JDK that supports `javac --release 8`. Put the Connector/J distribution
JAR at `lib/mysql-connector-j-8.4.0.jar` and run the build from the repository
root.

Git Bash

```bash
powershell.exe -NoProfile -File ./build.ps1
```

PowerShell

```powershell
.\build.ps1
```

The build creates `dist/client.jar`, `dist/server.jar`, and
`dist/shared-contract.jar`. It also copies Connector/J to `dist/lib/` for
the server. Use JARs from the same build on both machines. Each machine needs a
Java runtime on its `PATH`. Java 8 runs the built JARs.

## 2. Prepare MySQL on the server PC

Start MySQL. For a new database, open the SQL client from the repository root.
Use an account that can create the schema and its tables. Adjust the port and
username for your installation. `--password` prompts for the password.

```bash
mysql --host=127.0.0.1 --port=3306 --user=YOUR_DB_USER --password --default-character-set=utf8mb4
```

For the default Windows XAMPP installation, you can run
`/c/xampp/mysql/bin/mysql.exe` from Git Bash in place of `mysql`.

Run these statements in the SQL client, in order.

```sql
SOURCE database/schema.sql;
SOURCE database/iteration2_migration.sql;
SOURCE database/uc5_option_smallint_migration.sql;
SOURCE database/uc9_persian_typing_migration.sql;
SOURCE wp02_chapter_revision.sql;
```

`schema.sql` creates `persian_learning_app_team`. For an existing database,
back it up, check its schema, and apply only the pending migrations. The last
migration adds the `chapter_revision` column used by RMI admin edits.

Copy the sample configuration files from Git Bash. Keep any local files you
already configured.

```bash
cp -i config/server.properties.example config/server.properties
cp -i config/client.properties.example config/client.properties
```

Edit the MySQL settings in `config/server.properties`. Use the account that the
RMI server will use for database reads and writes. Replace `YOUR_DB_USER` and
fill in the password used by that account. Both local `.properties` files are
ignored by Git.

```properties
db.url=jdbc:mysql://127.0.0.1:3306/persian_learning_app_team?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC
db.user=YOUR_DB_USER
db.password=
```

## 3. Run on one PC

Leave `rmi.host=127.0.0.1` in both local configuration files. With the
default ports and service name, the files have these RMI settings.

| Setting | Server file | Client file |
|---|---|---|
| `rmi.host` | `127.0.0.1` | `127.0.0.1` |
| `rmi.registryPort` | `1099` | `1099` |
| `rmi.exportPort` | `1100` | |
| `rmi.serviceName` | `PersianLearning` | `PersianLearning` |

1. Start MySQL and leave it running.
2. In the first terminal, run `./start-server.bat` from Git Bash. Wait for
   `RMI ready: 127.0.0.1:1099/PersianLearning (service port 1100)`.
3. In the second terminal, run `./start-client.bat` from Git Bash. Check that the
   Swing window opens and loads the chapter list. If the database is fresh, create
   a chapter with a title such as `فصل آزمایشی` and check that it appears in the list.

You can also launch the JARs directly from separate terminals. Start the
server first, wait for `RMI ready`, and then start the client.

```bash
java -jar dist/server.jar config/server.properties
java -jar dist/client.jar config/client.properties
```

## 4. Run on two PCs

1. Connect both PCs to the same classroom LAN. On the server PC, run
   `ipconfig` and find the IPv4 address of the network adapter on that LAN.
2. On the server PC, keep `start-server.bat`, `config/server.properties`,
   `dist/server.jar`, `dist/shared-contract.jar`, and
   `dist/lib/mysql-connector-j-8.4.0.jar` in their existing relative locations.
   Run MySQL on this PC and keep the database URL pointing to its local MySQL
   instance.
3. On the client PC, copy `start-client.bat`, `dist/client.jar`, and
   `dist/shared-contract.jar` into the same relative locations. Put the client
   configuration at `config/client.properties`.
4. Set `rmi.host` to the **server PC's LAN address** in both files. For a server
   at `192.168.1.20`, both files use `rmi.host=192.168.1.20`. Keep
   `rmi.registryPort` and `rmi.serviceName` identical in the two files.

The client connects to the registry port first to find `PersianLearning`. The
registry returns a reference that points to the server's advertised address and
service port. With the sample settings, the server firewall needs to allow
inbound TCP `1099` and `1100` from the client PC. Keep the MySQL port local to
the server setup.

If a Windows Firewall rule is required, a server administrator can add it in
an elevated PowerShell. This example permits the client at `192.168.1.21` on a
Private network. Use your actual client IP, ports, and active network profile.

```powershell
New-NetFirewallRule -DisplayName 'Persian Learning RMI' -Direction Inbound -Action Allow `
  -Protocol TCP -LocalPort 1099,1100 -RemoteAddress 192.168.1.21 -Profile Private
```

5. On the server PC, run `./start-server.bat` and wait for the `RMI ready`
   message with its LAN address.
6. On the client PC, run both TCP checks in PowerShell, using the server's
   actual LAN address and configured ports. Each check should return `True`.

   ```powershell
   Test-NetConnection 192.168.1.20 -Port 1099 -InformationLevel Quiet
   Test-NetConnection 192.168.1.20 -Port 1100 -InformationLevel Quiet
   ```

7. Run `./start-client.bat` in Git Bash on the client PC. Open a chapter on the
   client and verify that it can load the title and content from the server.
   For a fresh database, create a sample chapter first. To check scoring,
   configure a chapter exercise with a known correct answer, submit that answer
   from the client, and confirm the expected score and feedback appear.

## Troubleshoot startup

| Symptom | What to check |
|---|---|
| Launch script reports a missing JAR or configuration | Check the `dist/` and `config/` paths beside the script. Run the build again if needed. |
| Server reports `Could not connect to MySQL` | Check that MySQL is running, the database name and port match `db.url`, and the account can connect to it. |
| Server reports `Could not start RMI` | Check whether either configured port is already in use. If you change the registry port, update both configuration files. |
| TCP check on `1099` fails | Check the server address, `RMI ready` message, and inbound registry port rule. |
| Registry is reachable but the service is missing | Use the same `rmi.serviceName` on both machines. |
| Registry is reachable but exercise or chapter requests fail | Check the server's advertised `rmi.host`, the TCP check for the service port, and the server logs. |
| Client reports an incompatible contract | Copy `shared-contract.jar`, `client.jar`, and `server.jar` from the same build to their respective machines. |
| Chapter edits fail on a fresh database | Check that `wp02_chapter_revision.sql` ran after the other database migrations. |

To stop the deployment, close the Swing client, press `Ctrl+C` in the RMI
server terminal, then stop MySQL if you started it for this deployment.
