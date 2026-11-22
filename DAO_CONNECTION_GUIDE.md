# DAO connection changes — Iteration 1

We now use one shared database connection. DAO methods must leave it open. They must still close their statements and result sets.

## Files to update

| Member | File |
| --- | --- |
| Laiba | UC1MySQLChapterDAO.java |
| Zohaib | UC2MySQLComponentDAO.java |
| Faseeh | UC3MySQLComponentContentDAO.java |
| Rabia | UC4MySQLGlossaryDAO.java |

These files are in `edu.persianlearningapp.dao.mysql`.

## 1. Move the connection line

Find this pattern in each method:

```java
try (Connection connection = DatabaseConnection.open();
     PreparedStatement statement = connection.prepareStatement(sql)) {

    // Existing code

} catch (SQLException e) {
    throw new DataAccessException("Could not save the data.", e);
}
```

Change it to:

```java
try {
    Connection connection = DatabaseConnection.open();

    try (PreparedStatement statement = connection.prepareStatement(sql)) {

        // Existing code

    }
} catch (SQLException e) {
    throw new DataAccessException("Could not save the data.", e);
}
```

Keep your own SQL, method code, return values, and error messages. `sql` is only an example name.

The connection line is now inside `try { }`, not inside `try ( )`. This stops the method from closing the shared connection automatically.

There is one extra closing brace before `catch` because we added an inner `try` block.

## 2. Keep result sets as they are

Keep this code inside the statement block:

```java
try (ResultSet results = statement.executeQuery()) {
    // Existing code that reads the rows
}
```

Also keep the block used to read a new record's ID:

```java
try (ResultSet keys = statement.getGeneratedKeys()) {
    // Existing code that reads the new ID
}
```

Do not remove `Statement.RETURN_GENERATED_KEYS` from insert methods.

## 3. Remove connection closing from DAO methods

Remove these calls if they close the shared connection:

```java
connection.close();
conn.close();
DatabaseConnection.close();
```

Check `finally` blocks too. Remove only the connection close, not the whole block.

Keep the code that closes statements and result sets. The app should close the shared connection when it exits, after database work finishes.

## 4. Check all methods

Update create, read, update, and delete methods. Check private helper methods too, such as `chapterExists()`.

Use `DatabaseConnection.open()` to get the shared connection. Do not create another connection with `DriverManager.getConnection()` inside the DAO.

Keep the existing SQL and business behaviour.

## 5. If the method already uses a transaction

A transaction keeps several related database changes together. Either all changes are saved, or they are undone if something fails.

If you see these calls, keep their purpose:

```java
connection.setAutoCommit(false);
connection.commit();
connection.rollback();
```

Do not replace that whole method with the simple example above. Remove the automatic connection closing, but keep commit on success and rollback on failure. After the transaction finishes, restore the previous auto-commit setting so the next DAO operation works correctly.

Do not turn auto-commit on before handling a failed transaction. Do not commit or roll back work started by another method.

If your method does not use a transaction, you do not need to add one just for this connection change.

## 6. Run the app

Create, view, edit, and delete a record. Repeat the actions without restarting the app. Open the other screens too.

All DAOs must follow these rules before the full change is merged into main. A DAO that still closes the connection will stop it from being reused.

Use the shared connection for one database operation at a time. `synchronized open()` protects connection creation; it does not protect the SQL code that runs afterwards.
