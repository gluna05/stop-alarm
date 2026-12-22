# Stop Alarm

Android app that wakes you up before your bus stop.

![Screenshots of the app](img/screenshot.jpg)

Sometimes I fall asleep on the bus and I'm afraid of missing my stop. A normal alarm doesn't work because the bus can be late, so this app uses the GPS.

## How to use it

1. Tap your stop on the map
2. Choose the distance (from 200 m to 2 km)
3. Press Start and lock the phone

When you are close to the stop it rings and vibrates until you stop it. If the GPS is lost for 5 minutes it also rings, just in case.

## Code

- `MainActivity`: the screen with the map
- `TripService`: follows the trip and plays the alarm
- `Trip`: calculates when to ring and how often to check the GPS

It is made in Java, with OpenStreetMap for the map. To build it, open the project with Android Studio or run `./gradlew assembleDebug`. It needs Android 10 or newer.

## To do

- Search the stop by name
- Save favourite stops
- It doesn't work on the metro because there is no GPS

Map: © OpenStreetMap contributors
