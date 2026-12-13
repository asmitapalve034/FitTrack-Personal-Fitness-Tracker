CREATE DATABASE IF NOT EXISTS fittrack;
USE fittrack;

CREATE TABLE IF NOT EXISTS workouts (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    type         VARCHAR(20) NOT NULL,
    workout_date DATE        NOT NULL,
    activity     VARCHAR(50) NOT NULL,
    minutes      INT         NOT NULL
);

CREATE TABLE IF NOT EXISTS profile (
    id              INT PRIMARY KEY,
    name            VARCHAR(50) NOT NULL,
    height_cm       DOUBLE      NOT NULL,
    weight_kg       DOUBLE      NOT NULL,
    minutes_target  INT         NOT NULL,
    calories_target INT         NOT NULL
);
