# Creates the file with the bus lines and stops that the app uses.
# The data is the GTFS of AMB, unzipped in a folder.
# python create_lines.py folder

import csv
import sys

folder = sys.argv[1]


def read(name):
    with open(folder + "/" + name + ".txt", encoding="utf-8-sig", newline="") as file:
        return list(csv.DictReader(file))


agencies = {}
for a in read("agency"):
    agencies[a["agency_id"]] = a["agency_name"]

stops = {}
for s in read("stops"):
    stops[s["stop_id"]] = s

# stops of each trip, in order
trip_stops = {}
for st in read("stop_times"):
    trip = st["trip_id"]
    if trip not in trip_stops:
        trip_stops[trip] = []
    trip_stops[trip].append((int(st["stop_sequence"]), st["stop_id"]))

# different paths of each line and direction (many trips have the same stops)
paths = {}
names = {}
for t in read("trips"):
    if t["trip_id"] not in trip_stops:
        continue
    key = (t["route_id"], t["direction_id"])
    path = []
    for number, stop in sorted(trip_stops[t["trip_id"]]):
        path.append(stop)
    if key not in paths:
        paths[key] = set()
    paths[key].add(tuple(path))
    if key not in names or len(path) > names[key][0]:
        names[key] = (len(path), t["trip_headsign"].replace("<M>", "Metro"))


# starts with the longest path and adds the stops that only the others have
def join_paths(options):
    options = sorted(options, key=lambda path: (-len(path), path))
    result = list(options[0])
    for path in options[1:]:
        for i in range(len(path)):
            if path[i] not in result:
                position = 0
                if i > 0:
                    position = result.index(path[i - 1]) + 1
                result.insert(position, path[i])
    return result


routes = sorted(read("routes"), key=lambda r: (r["route_short_name"], r["route_id"]))
total = 0

with open("app/src/main/res/raw/lines.txt", "w", encoding="utf-8", newline="\n") as file:
    for r in routes:
        for direction in ["0", "1"]:
            key = (r["route_id"], direction)
            if key not in paths:
                continue
            total += 1
            file.write("L;" + r["route_short_name"] + ";" + names[key][1] + ";" + agencies[r["agency_id"]] + "\n")
            for stop in join_paths(paths[key]):
                s = stops[stop]
                file.write("S;" + s["stop_name"].replace(";", ",") + ";" + s["stop_lat"] + ";" + s["stop_lon"] + "\n")

print("Lines (with directions):", total)
