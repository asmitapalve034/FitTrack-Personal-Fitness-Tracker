# FitTrack - Personal Fitness Tracker

A personal fitness tracker with a **Core Java backend** (OOP, File I/O, JDBC & MySQL, embedded `HttpServer`) and an **Apple-inspired HTML & CSS web frontend** (plus an optional Java Swing desktop UI).
It uses only the Java standard library — no external Java frameworks.

## Features
- Apple-inspired Overview dashboard with weekly Activity Rings, BMI meter, and All-Time Mix
- Add, view, update, search, filter, and delete workouts (Cardio and Strength)
- Estimated calories burned for each workout (`MET x weight x hours`)
- Profile with live BMI calculation and weekly targets
- Light & Dark mode support
- Export workouts to a CSV file
- Two storage options: text files (default) or MySQL

## Quick start
You need JDK 8 or later. From the project folder:

```powershell
javac --release 8 -d out -sourcepath src src/fittrack/Main.java
xcopy /E /I /Y web out\web
java -cp out fittrack.Main
```

Or run the packaged JAR directly:
```powershell
java -jar FitTrack.jar
```

Optional flags:
- `mysql` — use MySQL via JDBC instead of local text files
- `--swing` — launch the classic Java Swing desktop UI instead of the web UI

This saves data in the `data/` folder by default. To use MySQL, see [docs/SETUP.md](docs/SETUP.md).

## Project structure
```
src/fittrack/
  Main.java       entry point (launches WebServer + browser, or --swing)
  model/          Workout, CardioWorkout, StrengthWorkout, WorkoutFactory, UserProfile
  storage/        Storage, FileStorage, JdbcStorage
  service/        FitnessService
  web/            WebServer, JsonUtil (Core Java HttpServer REST API & static serving)
  ui/             MainFrame, WorkoutPanel, ProfilePanel, ProgressPanel (Swing UI)
  exception/      FitnessException
web/
  index.html      Apple-inspired UI structure
  styles.css      Light/Dark design system, Activity Rings, BMI meter
  app.js          Interactive frontend wired to Core Java APIs
database/schema.sql
docs/
```

## Documentation
- [Setup](docs/SETUP.md)
- [User guide](docs/USER_GUIDE.md)
- [Architecture and database](docs/ARCHITECTURE.md)
- [Java concepts used](docs/CONCEPTS.md)

## Note
Calorie and BMI figures are general estimates, not medical advice.
