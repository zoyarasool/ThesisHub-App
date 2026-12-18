# ThesisHub

**Your Thesis Journey.**

ThesisHub is an Android app that brings thesis supervision into one place. Students send proposals to a supervisor, and supervisors review them, schedule meetings, assign tasks and track progress.

Course project for **CS3113 Mobile Application Development** (PBL), NUTECH, Batch CS22, Semester 6. Instructor: Ms. Sadia Zaib.

## Features

- Animated splash screen
- Register and login for two roles: **Student** and **Supervisor** (Firebase Authentication, Forgot Password)
- Dashboard with Proposals, Progress Tracker, Meetings and Notifications, plus a red badge for unread notifications
- **Proposals:** the student picks a supervisor, adds a title, abstract, research area and one or more document links; the supervisor can Approve, Reject or Request Revision
- **Meetings:** the supervisor schedules Face to Face or Online meetings (with link) and can mark them Completed or Cancelled; the student can join online meetings
- **Progress Tracker:** the supervisor adds tasks with due dates, the student updates the status, and a progress bar shows the completed percentage
- **Notifications:** separate cards for Meeting, Task and Proposal; tapping one opens the related page
- View-only profiles of the supervisor and the student
- Profile bottom sheet with **Dark Mode** switch and Logout
- Material Design 3 with light and dark themes, input validation and a back arrow on every inner screen

## Tech Stack

- Kotlin, XML layouts, Android Studio
- Material Components (Material 3)
- Firebase Authentication
- Firebase Realtime Database
- minSdk 24, targetSdk 37

## Screens

Splash, Login, Register, Dashboard, Proposals, New Proposal, Meetings, Schedule Meeting, Progress Tracker, Add Task, Notifications, Profile.

## How to Run

1. Clone the repository and open it in Android Studio.
2. Add your own `google-services.json` (from your Firebase project) to the `app/` folder.
3. In the Firebase console, enable **Email/Password** sign-in and create a **Realtime Database**.
4. Sync Gradle and run the app on an emulator or a device.

## Team
Zoya Rasool
Areeba Zeb
