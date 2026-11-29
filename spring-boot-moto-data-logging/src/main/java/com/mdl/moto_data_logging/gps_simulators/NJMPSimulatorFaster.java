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

public class NJMPSimulatorFaster {

    static final int SESSION_SECONDS = 980;

    static final double MIN_SPEED_MPH = 55.0;   // slowest speed, used in tight corners
    static final double MAX_SPEED_MPH = 115.0;  // straight-line top speed
    static final double MPH_TO_MPS = 0.44704;

    // Corner tuning
    static final double MIN_RADIUS = 40.0;      // radius at or below this = slowest speed
    static final double MAX_RADIUS = 300.0;     // radius at or above this = top speed
    static final double CORNER_CURVE = 2.2;     // >1 = slower through medium corners
    static final double LOOK_AHEAD = 30.0;      // meters, span used to measure corner radius

    // Braking tuning (slowing down BEFORE the corner)
    static final double BRAKE_DECEL_MPS2 = 5.0;     // lower = starts braking earlier / more gradually
    static final double BRAKE_SCAN_DISTANCE = 300.0; // meters ahead to look for upcoming corners
    static final double BRAKE_SCAN_STEP = 10.0;      // meters between sample points

    // Smoothing tuning
    static final double BRAKE_SMOOTHING = 0.35;     // how quickly speed drops toward a lower target
    static final double ACCEL_SMOOTHING = 0.12;     // how quickly speed rises toward a higher target

    static final String URL =
            "https://api.openstreetmap.org/api/0.6/way/97404285/full.json";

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

    /**
     * Maximum speed the corner at exactly this point allows,
     * based only on the local corner radius.
     */
    static double getCornerSpeed(
            List<double[]> track,
            List<Double> distances,
            double currentDistance) {

        double[] before = getPosition(
                track, distances, currentDistance - LOOK_AHEAD);

        double[] center = getPosition(
                track, distances, currentDistance);

        double[] after = getPosition(
                track, distances, currentDistance + LOOK_AHEAD);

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
                : (LOOK_AHEAD * 2) / angle;

        if (radius <= MIN_RADIUS) return MIN_SPEED_MPH;
        if (radius >= MAX_RADIUS) return MAX_SPEED_MPH;

        double progress =
                (radius - MIN_RADIUS) / (MAX_RADIUS - MIN_RADIUS);

        // Curved profile: stays slow longer as radius grows
        double curved = Math.pow(progress, CORNER_CURVE);

        return MIN_SPEED_MPH
                + curved * (MAX_SPEED_MPH - MIN_SPEED_MPH);
    }

    /**
     * Target speed for the current position. Looks down the track and
     * applies a braking curve (v^2 = vCorner^2 + 2*a*d) so the target
     * drops steadily on the approach to every upcoming corner.
     */
    static double getSpeedForPosition(
            List<double[]> track,
            List<Double> distances,
            double currentDistance) {

        double target = getCornerSpeed(
                track, distances, currentDistance);

        for (double ahead = BRAKE_SCAN_STEP;
             ahead <= BRAKE_SCAN_DISTANCE;
             ahead += BRAKE_SCAN_STEP) {

            double cornerSpeedMph = getCornerSpeed(
                    track, distances, currentDistance + ahead);

            double cornerSpeedMps = cornerSpeedMph * MPH_TO_MPS;

            // Fastest we can be right now and still brake down
            // to the corner speed by the time we reach it.
            double allowedMps = Math.sqrt(
                    cornerSpeedMps * cornerSpeedMps
                            + 2 * BRAKE_DECEL_MPS2 * ahead);

            double allowedMph = allowedMps / MPH_TO_MPS;

            target = Math.min(target, allowedMph);
        }

        return Math.max(MIN_SPEED_MPH,
                Math.min(MAX_SPEED_MPH, target));
    }

    static double smoothSpeed(
            double currentSpeed,
            double targetSpeed) {

        // Brake hard, accelerate more gently
        double base = targetSpeed < currentSpeed
                ? BRAKE_SMOOTHING
                : ACCEL_SMOOTHING;

        double variation = random.nextGaussian() * 0.04;
        double smoothingFactor = base + variation;

        // Clamp so it never overshoots or reverses
        smoothingFactor = Math.max(0.03, Math.min(0.6, smoothingFactor));

        double newSpeed = currentSpeed
                + (targetSpeed - currentSpeed) * smoothingFactor;

        return Math.max(
                MIN_SPEED_MPH,
                Math.min(MAX_SPEED_MPH, newSpeed));
    }

    public static void main(String[] args) throws Exception {

        System.out.println("Downloading NJMP track geometry...");

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(URL))
                .header("User-Agent", "NJMP-Synthetic-GPS-Simulator")
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Failed to download track: " + response.statusCode());
        }

        JSONObject json = new JSONObject(response.body());
        JSONArray elements = json.getJSONArray("elements");

        Map<Long, double[]> nodes = new HashMap<>();
        JSONObject way = null;

        for (int i = 0; i < elements.length(); i++) {

            JSONObject element = elements.getJSONObject(i);

            if (element.getString("type").equals("node")) {
                nodes.put(
                        element.getLong("id"),
                        new double[]{
                                element.getDouble("lat"),
                                element.getDouble("lon")
                        });
            }

            if (element.getString("type").equals("way")) {
                way = element;
            }
        }

        if (way == null) {
            throw new RuntimeException("Track geometry not found");
        }

        JSONArray nodeIds = way.getJSONArray("nodes");

        List<double[]> track = new ArrayList<>();

        for (int i = 0; i < nodeIds.length(); i++) {
            double[] point = nodes.get(nodeIds.getLong(i));

            if (point != null) {
                track.add(point);
            }
        }

        if (track.size() < 2) {
            throw new RuntimeException("Invalid track geometry");
        }

        double[] first = track.get(0);
        double[] last = track.get(track.size() - 1);

        if (distance(
                first[0], first[1],
                last[0], last[1]) > 1) {
            track.add(first);
        }

        List<Double> distances = new ArrayList<>();
        distances.add(0.0);

        for (int i = 1; i < track.size(); i++) {

            double[] a = track.get(i - 1);
            double[] b = track.get(i);

            double d = distance(
                    a[0], a[1], b[0], b[1]);

            distances.add(distances.get(i - 1) + d);
        }

        double totalDistance =
                distances.get(distances.size() - 1);

        if (totalDistance <= 0) {
            throw new RuntimeException("Invalid track length");
        }

        System.out.printf(
                "Track length: %.2f meters%n", totalDistance);

        List<String> output = new ArrayList<>();

        List<Double> lapTimes = new ArrayList<>();

        LocalTime startTime = LocalTime.of(2, 46, 23);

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

        System.out.println("Generating synthetic GPS session...");

        for (int second = 0;
             second <= SESSION_SECONDS;
             second++) {

            double positionOnTrack =
                    cumulativeDistance % totalDistance;

            double targetSpeed = getSpeedForPosition(
                    track, distances, positionOnTrack);

            currentSpeed = smoothSpeed(
                    currentSpeed, targetSpeed);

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
                        "Simulated lap %d: %.2f seconds%n",
                        completedLaps,
                        lapDuration);

                currentLap = completedLaps;
                lapStartTime = crossingTime;
            }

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

        Path outputPath = Path.of(
                "njmp_synthetic_session.txt");

        Files.write(outputPath, output);

        System.out.println();
        System.out.println("SYNTHETIC LAP SUMMARY");

        for (int i = 0; i < lapTimes.size(); i++) {
            System.out.printf(
                    "Lap %d: %.2f seconds (%.2f minutes)%n",
                    i + 1,
                    lapTimes.get(i),
                    lapTimes.get(i) / 60.0);
        }

        System.out.println();
        System.out.println("Session complete.");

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