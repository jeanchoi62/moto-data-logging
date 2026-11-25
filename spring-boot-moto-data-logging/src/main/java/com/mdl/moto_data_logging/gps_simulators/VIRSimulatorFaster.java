package com.mdl.moto_data_logging.gps_simulators;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import org.json.JSONArray;
import org.json.JSONObject;

public class VIRSimulatorFaster {

    static final int SESSION_SECONDS = 925;

    static final double MIN_SPEED_MPH = 45.0;
    static final double MAX_SPEED_MPH = 120.0;
    static final double MPH_TO_MPS = 0.44704;

    // VIR Full Course with Pit Lane
    static final String URL =
            "https://api.openstreetmap.org/api/0.6/relation/15765486/full.json";

    static final Random random = new Random(98);

    static double distance(
            double lat1, double lon1,
            double lat2, double lon2) {

        double r = 6371000;

        double p1 = Math.toRadians(lat1);
        double p2 = Math.toRadians(lat2);

        double dp = Math.toRadians(lat2 - lat1);
        double dl = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(dp / 2) * Math.sin(dp / 2)
                        + Math.cos(p1) * Math.cos(p2)
                        * Math.sin(dl / 2) * Math.sin(dl / 2);

        return 2 * r * Math.asin(Math.sqrt(a));
    }

    static double[] getPosition(
            List<double[]> track,
            List<Double> distances,
            double target) {

        double totalDistance =
                distances.get(distances.size() - 1);

        target = ((target % totalDistance) + totalDistance)
                % totalDistance;

        int index = Collections.binarySearch(
                distances, target);

        if (index < 0) {
            index = -index - 2;
        }

        index = Math.max(0,
                Math.min(index, track.size() - 2));

        double segmentLength =
                distances.get(index + 1)
                        - distances.get(index);

        double fraction = segmentLength == 0
                ? 0
                : (target - distances.get(index))
                / segmentLength;

        double[] a = track.get(index);
        double[] b = track.get(index + 1);

        double lat = a[0] + (b[0] - a[0]) * fraction;
        double lon = a[1] + (b[1] - a[1]) * fraction;

        return new double[]{lat, lon};
    }

    static double getSpeedForPosition(
            List<double[]> track,
            List<Double> distances,
            double currentDistance) {

        double lookAhead = 30.0;

        double[] before = getPosition(
                track, distances, currentDistance - lookAhead);

        double[] center = getPosition(
                track, distances, currentDistance);

        double[] after = getPosition(
                track, distances, currentDistance + lookAhead);

        double latRadians = Math.toRadians(center[0]);

        double x1 = (center[1] - before[1])
                * 111320 * Math.cos(latRadians);

        double y1 = (center[0] - before[0]) * 111320;

        double x2 = (after[1] - center[1])
                * 111320 * Math.cos(latRadians);

        double y2 = (after[0] - center[0]) * 111320;

        double dot = x1 * x2 + y1 * y2;
        double cross = x1 * y2 - y1 * x2;

        double angle = Math.atan2(Math.abs(cross), dot);

        double radius = angle < 0.001
                ? 10000
                : (lookAhead * 2) / angle;

        // More conservative corner-speed profile.
        double minRadius = 25.0;
        double maxRadius = 220.0;

        if (radius <= minRadius) {
            return 35.0;
        }

        if (radius >= maxRadius) {
            return 125.0;
        }

        double progress =
                (radius - minRadius) / (maxRadius - minRadius);

        // Nonlinear curve: slower speeds in tighter corners.
        progress = Math.pow(progress, 2);

        return 35.0 + progress * (125.0 - 35.0);
    }

    static double smoothSpeed(
            double currentSpeed,
            double targetSpeed) {

        double variation = random.nextGaussian() * 0.15;

        double smoothingFactor = 0.10 + variation;

        smoothingFactor = Math.max(
                0.02,
                Math.min(0.30, smoothingFactor));

        double newSpeed = currentSpeed
                + (targetSpeed - currentSpeed) * smoothingFactor;

        return Math.max(
                MIN_SPEED_MPH,
                Math.min(MAX_SPEED_MPH, newSpeed));
    }

    // Assemble VIR's ordered OSM relation members into one track.
    static List<double[]> buildTrack(
            JSONArray members,
            Map<Long, double[]> nodes,
            Map<Long, JSONArray> ways) {

        List<Long> orderedNodeIds = new ArrayList<>();

        for (int i = 0; i < members.length(); i++) {

            JSONObject member = members.getJSONObject(i);

            if (!member.getString("type").equals("way")) {
                continue;
            }

            long wayId = member.getLong("ref");

            JSONArray wayNodes = ways.get(wayId);

            if (wayNodes == null || wayNodes.length() < 2) {
                continue;
            }

            List<Long> segment = new ArrayList<>();

            for (int j = 0; j < wayNodes.length(); j++) {
                segment.add(wayNodes.getLong(j));
            }

            if (orderedNodeIds.isEmpty()) {

                orderedNodeIds.addAll(segment);

            } else {

                long previousEnd =
                        orderedNodeIds.get(orderedNodeIds.size() - 1);

                long segmentStart = segment.get(0);
                long segmentEnd = segment.get(segment.size() - 1);

                if (previousEnd == segmentEnd) {
                    Collections.reverse(segment);
                } else if (previousEnd != segmentStart) {

                    double[] previousPoint = nodes.get(previousEnd);
                    double[] startPoint = nodes.get(segmentStart);
                    double[] endPoint = nodes.get(segmentEnd);

                    if (previousPoint != null
                            && startPoint != null
                            && endPoint != null) {

                        double startDistance = distance(
                                previousPoint[0], previousPoint[1],
                                startPoint[0], startPoint[1]);

                        double endDistance = distance(
                                previousPoint[0], previousPoint[1],
                                endPoint[0], endPoint[1]);

                        if (endDistance < startDistance) {
                            Collections.reverse(segment);
                        }
                    }
                }

                int startIndex =
                        orderedNodeIds.get(orderedNodeIds.size() - 1)
                                .equals(segment.get(0)) ? 1 : 0;

                for (int j = startIndex; j < segment.size(); j++) {
                    orderedNodeIds.add(segment.get(j));
                }
            }
        }

        List<double[]> track = new ArrayList<>();

        for (Long nodeId : orderedNodeIds) {

            double[] point = nodes.get(nodeId);

            if (point != null) {
                track.add(point);
            }
        }

        return track;
    }

    public static void main(String[] args) throws Exception {

        System.out.println("Downloading VIR track geometry...");

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(URL))
                .header("User-Agent", "VIR-Synthetic-GPS-Simulator")
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Failed to download VIR track: "
                            + response.statusCode());
        }

        JSONObject json = new JSONObject(response.body());

        JSONArray elements = json.getJSONArray("elements");

        Map<Long, double[]> nodes = new HashMap<>();
        Map<Long, JSONArray> ways = new HashMap<>();

        JSONObject relation = null;

        // Read nodes, ways, and the VIR relation.
        for (int i = 0; i < elements.length(); i++) {

            JSONObject element = elements.getJSONObject(i);

            String type = element.getString("type");

            if (type.equals("node")) {

                nodes.put(
                        element.getLong("id"),
                        new double[]{
                                element.getDouble("lat"),
                                element.getDouble("lon")
                        });

            } else if (type.equals("way")) {

                ways.put(
                        element.getLong("id"),
                        element.getJSONArray("nodes"));

            } else if (type.equals("relation")) {

                relation = element;
            }
        }

        if (relation == null) {
            throw new RuntimeException(
                    "VIR track relation not found");
        }

        // Build the complete VIR circuit from its relation members.
        List<double[]> track = buildTrack(
                relation.getJSONArray("members"),
                nodes,
                ways);

        if (track.size() < 2) {
            throw new RuntimeException(
                    "Invalid VIR track geometry");
        }

        // Close the circuit.
        double[] first = track.get(0);
        double[] last = track.get(track.size() - 1);

        if (distance(
                first[0], first[1],
                last[0], last[1]) > 1) {

            track.add(first);
        }

        // Calculate cumulative track distances.
        List<Double> distances = new ArrayList<>();

        distances.add(0.0);

        for (int i = 1; i < track.size(); i++) {

            double[] a = track.get(i - 1);
            double[] b = track.get(i);

            double d = distance(
                    a[0], a[1], b[0], b[1]);

            distances.add(
                    distances.get(i - 1) + d);
        }

        double totalDistance =
                distances.get(distances.size() - 1);

        if (totalDistance <= 0) {
            throw new RuntimeException(
                    "Invalid VIR track length");
        }

        System.out.println(
                "Track coordinates: " + track.size());

        System.out.printf(
                "VIR track length: %.2f meters (%.2f miles)%n",
                totalDistance,
                totalDistance / 1609.344);

        // Generate GPS records.
        List<String> output = new ArrayList<>();

        List<Double> lapTimes = new ArrayList<>();

        LocalTime startTime = LocalTime.of(16, 14, 6);

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("HH:mm:ss");

        double cumulativeDistance = 0;

        double currentSpeed = getSpeedForPosition(
                track, distances, 0);

        int currentLap = 0;

        double lapStartTime = 0;

        double minObservedSpeed = Double.MAX_VALUE;
        double maxObservedSpeed = Double.MIN_VALUE;
        double totalSpeed = 0;

        System.out.println();
        System.out.println("Generating VIR synthetic GPS session...");

        for (int second = 0;
             second <= SESSION_SECONDS;
             second++) {

            double positionOnTrack =
                    cumulativeDistance % totalDistance;

            double targetSpeed = getSpeedForPosition(
                    track,
                    distances,
                    positionOnTrack);

            currentSpeed = smoothSpeed(
                    currentSpeed,
                    targetSpeed);

            double speedMps = currentSpeed * MPH_TO_MPS;

            double previousDistance = cumulativeDistance;

            if (second > 0) {
                cumulativeDistance += speedMps;
            }

            int completedLaps =
                    (int) (cumulativeDistance / totalDistance);

            if (completedLaps > currentLap) {

                double crossingDistance =
                        (currentLap + 1) * totalDistance;

                double distanceIntoSecond =
                        crossingDistance - previousDistance;

                double fraction = speedMps > 0
                        ? distanceIntoSecond / speedMps
                        : 0;

                double crossingTime =
                        second == 0
                                ? 0
                                : second - 1 + fraction;

                double lapDuration =
                        crossingTime - lapStartTime;

                lapTimes.add(lapDuration);

                System.out.printf(
                        "Simulated VIR lap %d: %.2f seconds%n",
                        completedLaps,
                        lapDuration);

                currentLap = completedLaps;
                lapStartTime = crossingTime;
            }

            // Get GPS position.
            double[] position = getPosition(
                    track,
                    distances,
                    cumulativeDistance % totalDistance);

            double lat = position[0];
            double lon = position[1];

            // Small synthetic GPS measurement noise.
            lat += random.nextGaussian() * 0.000005;
            lon += random.nextGaussian() * 0.000005;

            LocalTime timestamp =
                    startTime.plusSeconds(second);

            output.add(
                    lat + " " + lon + " "
                            + timestamp.format(formatter));

            minObservedSpeed = Math.min(
                    minObservedSpeed, currentSpeed);

            maxObservedSpeed = Math.max(
                    maxObservedSpeed, currentSpeed);

            totalSpeed += currentSpeed;
        }

        // Save output file.
        Path outputPath = Path.of(
                "vir_synthetic_session.txt");

        Files.write(outputPath, output);

        // Lap summary.
        System.out.println();
        System.out.println("VIR LAP SUMMARY");

        for (int i = 0; i < lapTimes.size(); i++) {

            System.out.printf(
                    "Lap %d: %.2f seconds (%.2f minutes)%n",
                    i + 1,
                    lapTimes.get(i),
                    lapTimes.get(i) / 60.0);
        }

        System.out.println();
        System.out.println("VIR session complete.");

        System.out.println(
                "Total GPS records: " + output.size());

        System.out.printf(
                "Minimum speed: %.2f mph%n",
                minObservedSpeed);

        System.out.printf(
                "Maximum speed: %.2f mph%n",
                maxObservedSpeed);

        System.out.printf(
                "Average speed: %.2f mph%n",
                totalSpeed / output.size());

        System.out.println(
                "Saved to: " + outputPath.toAbsolutePath());

        System.out.println();
        System.out.println("First 5 records:");

        for (int i = 0; i < Math.min(5, output.size()); i++) {
            System.out.println(output.get(i));
        }
    }
}
