# Setup

## Requirements
- JDK 8 or later (`javac -version` to check)
- Only for MySQL mode: MySQL Server and MySQL Connector/J

## Run with file storage (no database)
Windows (PowerShell):
```powershell
javac --release 8 -d out -sourcepath src src/fittrack/Main.java
Copy-Item -Recurse -Force web out\web
java -cp out fittrack.Main
```

Package as a self-contained runnable JAR:
```powershell
jar cfe FitTrack.jar fittrack.Main -C out .
java -jar FitTrack.jar
```

To launch the classic Swing desktop window instead of the browser UI:
```powershell
java -cp out fittrack.Main --swing
```

## Run with MySQL
1. Create the database and tables. In the MySQL command line client, from the project folder:
   ```sql
   source database/schema.sql;
   ```
2. Download MySQL Connector/J from https://dev.mysql.com/downloads/connector/j/
   (choose "Platform Independent") and put the `.jar` file in the `lib/` folder.
3. Copy `db.properties.example` to `db.properties` and set your MySQL password.
4. Compile as above, then run:

   Windows:
   ```
   java -cp "out;lib/*" fittrack.Main mysql
   ```
   macOS / Linux:
   ```
   java -cp "out:lib/*" fittrack.Main mysql
   ```

`db.properties` is listed in `.gitignore`, so your password is not committed by Git.
If you upload files through the GitHub website, do not select `db.properties`.

File data and MySQL data are separate; switching modes does not copy records.

## Common problems
| Message | Fix |
|---|---|
| Cannot read db.properties | Copy the example file and run from the project folder |
| No suitable driver | Check that the Connector/J jar is in `lib/` |
| Access denied | Check the user and password in `db.properties` |
| Communications link failure | Start the MySQL server |
