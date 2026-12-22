# Creates the file with the bus lines and stops that the app uses.
# The data comes from the GTFS of AMB and Generalitat, each one unzipped in a folder.
# python tools/create_lines.py folder1 folder2

import csv
import math
import sys

# only lines with some stop in this area (Barcelona and around)
MIN_LAT, MAX_LAT = 41.20, 41.65
MIN_LON, MAX_LON = 1.70, 2.50


def read(folder, name):
    with open(folder + "/" + name + ".txt", encoding="utf-8-sig", newline="") as file:
        return list(csv.DictReader(file))


def in_area(stop):
    lat = float(stop["stop_lat"])
    lon = float(stop["stop_lon"])
    return MIN_LAT < lat < MAX_LAT and MIN_LON < lon < MAX_LON


def distance(stop1, stop2):
    lat = (float(stop1["stop_lat"]) - float(stop2["stop_lat"])) * 111
    lon = (float(stop1["stop_lon"]) - float(stop2["stop_lon"])) * 83
    return math.sqrt(lat * lat + lon * lon)


# extra km if we put the stop in that position
def extra_distance(result, position, stop, stops):
    extra = 0
    if position > 0:
        extra += distance(stops[result[position - 1]], stops[stop])
    if position < len(result):
        extra += distance(stops[stop], stops[result[position]])
    if 0 < position < len(result):
        extra -= distance(stops[result[position - 1]], stops[result[position]])
    return extra


# Some buses of the same line have different stops. It starts with the longest path
# and adds the stops that only the others have, where they add less distance.
def join_paths(options, stops):
    options = sorted(options, key=lambda path: (-len(path), path))
    result = list(options[0])
    for path in options[1:]:
        for i in range(len(path)):
            if path[i] in result:
                continue

            # it must be after the previous stop and before the next one in common
            first = 0
            if i > 0:
                first = result.index(path[i - 1]) + 1
            last = len(result)
            for stop in path[i + 1:]:
                if stop in result and result.index(stop) >= first:
                    last = result.index(stop)
                    break

            best = first
            for position in range(first, last + 1):
                if extra_distance(result, position, path[i], stops) < extra_distance(result, best, path[i], stops):
                    best = position
            result.insert(best, path[i])
    return result


# In the Generalitat data the real number is in the name: "(L61) Barcelona-Molins de Rei"
def get_number_and_name(route):
    number = route["route_short_name"]
    name = route["route_long_name"].strip()
    if name.startswith("(") and ")" in name:
        end = name.index(")")
        number = name[1:end]
        name = name[end + 1:].strip()
    return number, name


def clean(text):
    return " ".join(text.replace(";", ",").replace("<M>", "Metro").split())


def get_lines(folder):
    agencies = {}
    for a in read(folder, "agency"):
        agencies[a["agency_id"]] = a["agency_name"]

    stops = {}
    for s in read(folder, "stops"):
        stops[s["stop_id"]] = s

    # stops of each trip, in order
    trip_stops = {}
    for st in read(folder, "stop_times"):
        trip = st["trip_id"]
        if trip not in trip_stops:
            trip_stops[trip] = []
        trip_stops[trip].append((int(st["stop_sequence"]), st["stop_id"]))

    # different paths of each line and direction (many trips have the same stops)
    paths = {}
    destinations = {}
    for t in read(folder, "trips"):
        if t["trip_id"] not in trip_stops:
            continue
        key = (t["route_id"], t["direction_id"])
        path = []
        for number, stop in sorted(trip_stops[t["trip_id"]]):
            path.append(stop)
        if key not in paths:
            paths[key] = set()
        paths[key].add(tuple(path))
        if key not in destinations or len(path) > destinations[key][0]:
            destinations[key] = (len(path), t["trip_headsign"])

    lines = []
    for r in read(folder, "routes"):
        for direction in ["0", "1"]:
            key = (r["route_id"], direction)
            if key not in paths:
                continue

            line_stops = []
            for stop in join_paths(paths[key], stops):
                line_stops.append(stops[stop])

            near = False
            for s in line_stops:
                if in_area(s):
                    near = True
            if not near or len(line_stops) < 2:
                continue

            number, name = get_number_and_name(r)
            destination = destinations[key][1]
            if destination == "":
                destination = line_stops[-1]["stop_name"]
            lines.append((clean(number), clean(destination), clean(name + " - " + agencies[r["agency_id"]]), line_stops))
    return lines


all_lines = []
for folder in sys.argv[1:]:
    lines = get_lines(folder)
    print(folder, len(lines), "lines")
    all_lines += lines

all_lines.sort(key=lambda line: line[:3])

with open("app/src/main/res/raw/lines.txt", "w", encoding="utf-8", newline="\n") as file:
    for number, destination, name, line_stops in all_lines:
        file.write("L;" + number + ";" + destination + ";" + name + "\n")
        for s in line_stops:
            lat = str(round(float(s["stop_lat"]), 6))
            lon = str(round(float(s["stop_lon"]), 6))
            file.write("S;" + clean(s["stop_name"]) + ";" + lat + ";" + lon + "\n")
