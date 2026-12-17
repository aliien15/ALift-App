<div align="center">
  <h1>ALift App</h1>
  <p>A workout journal for strength training on Android.</p>
  <a href="https://github.com/aliien15/ALift-App/actions/workflows/ci-pre-commit.yml"><img src="https://github.com/aliien15/ALift-App/actions/workflows/ci-pre-commit.yml/badge.svg?branch=main" alt="CI workflow status"></a>
</div>

## About ALift

ALift helps you keep track of what you did in each workout so you can pick up where you left off. Log exercises, weights, and reps as you train, then revisit past sessions to see how often you’ve been training and what you’ve done.

## What you can do

- **Log your workout.** Start or resume a session and record your sets as you go.
- **Find exercises that fit.** Browse the built-in exercise library and filter it by the equipment you have or the muscles you want to train.
- **Time your rest.** Use a rest timer between sets and adjust it to suit your routine.
- **Look back on your training.** See recent workouts, browse your calendar, and get an overview of your activity.

Your workout history and preferences are stored on your device. You can use ALift offline and get started without creating an account.

## About the project

ALift is a native Android app built with Kotlin and Jetpack Compose. Automated checks cover code formatting, workout logging, saved settings, and other core flows. The [CI workflow](.github/workflows/ci-pre-commit.yml) runs these checks as the project changes.

To try the app from source, open the repository in Android Studio and run the `app` configuration on an Android device or emulator. ALift supports Android 8.0 and newer.
