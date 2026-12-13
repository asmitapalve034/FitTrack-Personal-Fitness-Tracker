# Java Concepts Used

| # | Concept | Where | What it does |
|---|---|---|---|
| 1 | OOP (classes, objects, constructors) | `model/` | Workouts and the profile are objects |
| 2 | Inheritance | `CardioWorkout`, `StrengthWorkout` | Both `extends Workout` |
| 3 | Polymorphism | `Workout.caloriesBurned()`, `Storage` | The same call behaves differently for each subclass or storage |
| 4 | Encapsulation | `UserProfile`, `Workout` | Private fields, validation in constructors |
| 5 | Abstraction | `Workout`, `Storage` | Abstract class and interface hide the details |
| 6 | Exception handling | `FitnessException`, try-with-resources | Bad input and storage errors show a message |
| 7 | Collections | `ArrayList` in storage, `TreeMap` in `FitnessService.minutesByType()` | Hold and group records |
| 8 | File handling | `FileStorage`, `FitnessService.exportReport()` | Save data and export CSV |
| 9 | Java Swing & `HttpServer` | `ui/`, `web/` | Swing desktop window + embedded Core Java HTTP server for the HTML/CSS frontend |
| 10 | JDBC and MySQL | `JdbcStorage` | `PreparedStatement` queries |
| 11 | Event handling | `WorkoutPanel`, `ProfilePanel`, `MainFrame` | Button, row selection and tab change listeners |
| 12 | CRUD operations | `Storage` and both implementations | Create, read, update, delete workouts |

## Likely viva questions
**Why is `Workout` abstract?** A plain "workout" has no intensity; only a specific type does.

**Where is runtime polymorphism?** `caloriesBurned()` calls `getMet()`, and Java picks the subclass
version while the program runs.

**Why an interface for storage?** The app can switch between files and MySQL without changing the screens.

**Why `PreparedStatement`?** It keeps user input separate from the SQL, which prevents SQL injection.

**What is a checked exception?** One the compiler forces you to catch or declare, like `FitnessException`.
