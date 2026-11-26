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

public class VIRSimulator {

    static final int SESSION_SECONDS = 875;
    static Random random = new Random();
    static int randomInt = random.nextInt(6) + 1;
    static final int LAP_SECONDS = 115 + randomInt;

    static final long RELATION_ID = 15765486;

    static final String URL =
            "https://api.openstreetmap.org/api/0.6/relation/"
                    + RELATION_ID + "/full.json";

    // Calculate distance between two GPS coordinates in meters
    static double distance(double lat1, double lon1,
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

    // Download VIR track geometry

    static List<double[]> getTrack() throws Exception {

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(URL))
                .header("User-Agent", "VIR-GPS-Simulator/1.0")
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "Failed to download track: " + response.statusCode()
            );
        }

        JSONObject json = new JSONObject(response.body());
        JSONArray elements = json.getJSONArray("elements");

        Map<Long, double[]> nodes = new HashMap<>();
        Map<Long, JSONObject> ways = new HashMap<>();

        JSONObject relation = null;

        for (int i = 0; i < elements.length(); i++) {

            JSONObject element = elements.getJSONObject(i);
            String type = element.getString("type");

            if (type.equals("node")) {
                nodes.put(
                        element.getLong("id"),
                        new double[]{
                                element.getDouble("lat"),
                                element.getDouble("lon")
                        }
                );
            }
            else if (type.equals("way")) {
                ways.put(element.getLong("id"), element);
            }
            else if (type.equals("relation")
                    && element.getLong("id") == RELATION_ID) {
                relation = element;
            }
        }

        if (relation == null) {
            throw new RuntimeException("VIR relation not found");
        }

        // Collect candidate track ways
        List<List<double[]>> segments = new ArrayList<>();

        JSONArray members = relation.getJSONArray("members");

        System.out.println("VIR relation members:");

        for (int i = 0; i < members.length(); i++) {

            JSONObject member = members.getJSONObject(i);


        }

        for (int i = 0; i < members.length(); i++) {

            JSONObject member = members.getJSONObject(i);

            if (!member.getString("type").equals("way")) {
                continue;
            }

            JSONObject way = ways.get(member.getLong("ref"));

            if (way == null) {
                continue;
            }

            JSONArray ids = way.getJSONArray("nodes");

            List<double[]> segment = new ArrayList<>();

            for (int j = 0; j < ids.length(); j++) {

                double[] point = nodes.get(ids.getLong(j));

                if (point != null) {
                    segment.add(point);
                }
            }

            if (segment.size() >= 2) {

                long wayId = member.getLong("ref");

                // Skip duplicate overlapping way
                if (wayId == 20293988) {
                    continue;
                }

                segments.add(segment);
            }
        }

        if (segments.isEmpty()) {
            throw new RuntimeException("No track segments found");
        }

        // Start with the first segment
        List<double[]> track = new ArrayList<>(segments.remove(0));

        // Join remaining segments using their nearest endpoints
        while (!segments.isEmpty()) {

            double[] end = track.get(track.size() - 1);

            int bestIndex = -1;
            boolean reverse = false;
            double bestDistance = Double.MAX_VALUE;

            for (int i = 0; i < segments.size(); i++) {

                List<double[]> segment = segments.get(i);

                double[] first = segment.get(0);
                double[] last = segment.get(segment.size() - 1);

                double dFirst = distance(
                        end[0], end[1], first[0], first[1]
                );

                double dLast = distance(
                        end[0], end[1], last[0], last[1]
                );

                if (dFirst < bestDistance) {
                    bestDistance = dFirst;
                    bestIndex = i;
                    reverse = false;
                }

                if (dLast < bestDistance) {
                    bestDistance = dLast;
                    bestIndex = i;
                    reverse = true;
                }
            }

            // Don't connect unrelated ways across large gaps
            if (bestDistance > 30) {
                throw new RuntimeException(
                        "Could not assemble a continuous circuit. "
                                + "Nearest segment is " + bestDistance + " meters away. "
                                + "The selected relation may contain unrelated ways."
                );
            }

            List<double[]> next = segments.remove(bestIndex);

            if (reverse) {
                Collections.reverse(next);
            }

            // Avoid duplicate connecting coordinate
            track.addAll(next.subList(1, next.size()));
        }

        // Check circuit closure
        double[] first = track.get(0);
        double[] last = track.get(track.size() - 1);

        double closingDistance = distance(
                first[0], first[1],
                last[0], last[1]
        );

        if (closingDistance > 30) {
            throw new RuntimeException(
                    "Circuit is not closed. Closing gap: "
                            + closingDistance + " meters"
            );
        }

        if (closingDistance > 1) {
            track.add(first);
        }

        return track;
    }


    // Calculate cumulative track distances
    static List<Double> calculateDistances(
            List<double[]> track
    ) {

        List<Double> distances = new ArrayList<>();

        distances.add(0.0);

        for (int i = 1; i < track.size(); i++) {

            double[] a = track.get(i - 1);
            double[] b = track.get(i);

            double d = distance(
                    a[0], a[1],
                    b[0], b[1]
            );

            distances.add(
                    distances.get(i - 1) + d
            );
        }

        return distances;
    }

    // Find GPS position at a given distance along track
    static double[] getPosition(
            List<double[]> track,
            List<Double> distances,
            double target
    ) {

        int index = Collections.binarySearch(
                distances,
                target
        );

        if (index < 0) {
            index = -index - 2;
        }

        index = Math.max(
                0,
                Math.min(index, track.size() - 2)
        );

        double segmentLength =
                distances.get(index + 1)
                        - distances.get(index);

        double fraction = segmentLength == 0
                ? 0
                : (target - distances.get(index))
                / segmentLength;

        double[] a = track.get(index);
        double[] b = track.get(index + 1);

        double lat =
                a[0] + (b[0] - a[0]) * fraction;

        double lon =
                a[1] + (b[1] - a[1]) * fraction;

        return new double[]{lat, lon};
    }

    public static void main(String[] args) throws Exception {

        System.out.println("Downloading VIR track...");

        List<double[]> track = getTrack();

        List<Double> distances =
                calculateDistances(track);

        double totalDistance =
                distances.get(distances.size() - 1);

        System.out.println(
                "Track coordinates: " + track.size()
        );

        System.out.println(
                "Track length: "
                        + String.format("%.2f", totalDistance)
                        + " meters"
        );

        // Starting timestamp
        LocalTime startTime =
                LocalTime.of(8, 18, 26);

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("HH:mm:ss");

        List<String> output = new ArrayList<>();

        System.out.println("Generating GPS session...");

        for (int second = 0;
             second <= SESSION_SECONDS;
             second++) {

            // Position along the circuit
            double progress =
                    (second % LAP_SECONDS)
                            / (double) LAP_SECONDS;

            double target =
                    progress * totalDistance;

            double[] position = getPosition(
                    track,
                    distances,
                    target
            );

            double lat = position[0];
            double lon = position[1];

            // Add small simulated GPS variations
            lat += random.nextGaussian() * 0.000005;

            lon += random.nextGaussian() * 0.000005;

            // Generate timestamp
            LocalTime timestamp =
                    startTime.plusSeconds(second);

            // Format: latitude longitude HH:MM:SS
            String record =
                    lat + " "
                            + lon + " "
                            + timestamp.format(formatter);

            output.add(record);
        }

        // Save output file
        Files.write(
                Path.of("vir_session.txt"),
                output
        );

        System.out.println();
        System.out.println("Session generated successfully!");

        System.out.println(
                "Total records: " + output.size()
        );

        System.out.println(
                "Session duration: 15 minutes"
        );

        System.out.println(
                "Saved to: vir_session.txt"
        );

        System.out.println();
        System.out.println("First 10 records:");

        for (int i = 0; i < 10; i++) {
            System.out.println(output.get(i));
        }
    }
}
