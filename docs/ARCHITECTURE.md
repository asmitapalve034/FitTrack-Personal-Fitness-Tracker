# Architecture

## Layers
```
web/ (HTML + CSS + JS)  ->  web/WebServer (HttpServer) --+
                                                         +-> service (FitnessService) -> storage (Storage interface)
ui/  (Java Swing)       ---------------------------------+           |                      |-- FileStorage -> data/
                                                                   model                    |-- JdbcStorage -> MySQL
```
The screens (both Web and Swing) never read files or run SQL directly. `Main` chooses the storage
(`FileStorage` or `JdbcStorage`) and starts the `WebServer` by default (or `MainFrame` with `--swing`).

## Class relationships
```
Workout (abstract)          Storage (interface)
  |-- CardioWorkout           |-- FileStorage
  |-- StrengthWorkout         |-- JdbcStorage
```

## Database
Script: [`database/schema.sql`](../database/schema.sql)

**workouts**: `id` (primary key, auto increment), `type`, `workout_date`, `activity`, `minutes`

**profile** (single row, `id = 1`): `name`, `height_cm`, `weight_kg`, `minutes_target`, `calories_target`

Calories are not stored. They are calculated from the current weight, so changing your weight
also changes the estimates for past workouts.

## File formats
- `data/workouts.csv`: `id,type,date,activity,minutes`
- `data/profile.txt`: name, height, weight, minutes target, calories target (one per line)
