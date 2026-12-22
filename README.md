# Stop Alarm

Android app that wakes you up before your bus stop.

![Screenshots of the app](img/screenshot.jpg)

Sometimes I fall asleep on the bus and I'm afraid of missing my stop. A normal alarm doesn't work because the bus can be late, so this app uses the GPS.

## How to use it

1. Choose your bus line and your stop, or tap any place on the map. The stops you use a lot can be saved as favourites
2. Choose the distance (from 200 m to 2 km)
3. Press Start and lock the phone

When you are close to the stop it rings and vibrates until you stop it. If the GPS is lost for 5 minutes it also rings, just in case.

## Code

- `MainActivity`: the screen with the map
- `LinesActivity`: the list of bus lines and stops
- `Favourites`: the favourite stops
- `TripService`: follows the trip and plays the alarm
- `Trip`: calculates when to ring and how often to check the GPS

It is made in Java, with OpenStreetMap for the map. To build it, open the project with Android Studio or run `./gradlew assembleDebug`. It needs Android 10 or newer.

## Bus lines

The app has the lines of AMB and the interurban buses of the Generalitat that go near Barcelona. They are in `lines.txt`, which is created from the open data in GTFS format:

```
python tools/create_lines.py amb_folder generalitat_folder
```

## To do

- The route is drawn with straight lines between the stops, it should follow the streets
- Add the buses of TMB
- It doesn't work on the metro because there is no GPS

Map: © OpenStreetMap contributors

Bus data: AMB (22 December 2026) and Generalitat de Catalunya. Departament de Territori, Habitatge i Transició Ecològica (18 December 2026)
