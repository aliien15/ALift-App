<div align="center">
  <h1>ALift App</h1>
  <p>A workout journal for training on Android.</p>
  <a href="https://github.com/aliien15/ALift-App/actions/workflows/ci-pre-commit.yml"><img src="https://github.com/aliien15/ALift-App/actions/workflows/ci-pre-commit.yml/badge.svg?branch=main" alt="CI workflow status"></a>
</div>

## About ALift

ALift helps you keep track your workouts so you can pick up where you left off. Log exercises, weights, and reps as you train, then revisit past sessions to see how often you’ve been training and what you’ve been doing.

This project was started for 2 main reasons:
- I wanted to expand my kotlin skills, and I thought that the best way to do that was by throwing myself onto something I've never done before (an Android app) and figuring things out.
- I really wanted to start a larger project than what I'm used to, and since I'm someone who loves going to the gym frequently I found that this was the perfect idea.

I choose to make this project open source as I believe that there is always room (no pun intended) for improvements, specially since this is the first Android app I've ever made, so anyone is more and free to contribute with ideas, suggestions, bug fixes, and more. Furthermore, open-sourcing this project is also done to give users safety over what they are putting on their own devices.

## What you can do

- **Log your workout.** Start or resume a session and record your sets as you go.
- **Find exercises that fit.** Browse the built-in exercise library and filter it by the equipment you have or the muscles you want to train.
- **Time your rest.** Use a rest timer between sets and adjust it to suit your routine.
- **Look back on your training.** See recent workouts, browse your calendar, and get an overview of your activity.
- **View personal stats.** Check your streak, sessions performed, workout calendar, and more.

Your workout history and preferences are stored on your device. You can use ALift offline and get started without creating an account.

## About the project

ALift is a native Android app built with Kotlin and Jetpack Compose. The interface is organized around three parts of the training experience: checking your progress, logging a workout, and adjusting how the app fits your routine.

### How it works

ALift comes with an exercise catalog, so you can start logging a workout as soon as the app is installed. It uses Room to save workouts and sets on your device (on an SQLite DB), including sessions you leave unfinished and come back to later. The home screen uses your completed workouts to show your history and activity, while DataStore remembers preferences such as your weight unit and rest timer settings.

### How it’s tested

Automated checks cover small pieces of logic, such as exercise filters and time formatting, as well as complete flows on an Android emulator. These include starting and finishing a workout, browsing the calendar, and saving settings. The [CI workflow](.github/workflows/ci-pre-commit.yml) runs these tests and checks code formatting on pull requests and pushes to the main branch.

### Try it from source

Open the repository in Android Studio and run the `app` configuration on an Android device or emulator. ALift supports Android 8.0 and newer.
