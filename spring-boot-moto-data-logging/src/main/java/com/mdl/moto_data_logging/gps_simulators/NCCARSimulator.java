package com.mdl.moto_data_logging.gps_simulators;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import org.json.JSONArray;
import org.json.JSONObject;

public class NCCARSimulator {

    static final int SESSION_SECONDS = 900;
    static final int LAP_SECONDS = 115;

    static final double CENTER_LAT = 36.47899;
    static final double CENTER_LON = -77.57949;

    static final double MAX_CONNECT_GAP = 20.0;

    static final String OVERPASS_URL =
            "https://overpass.private.coffee/api/interpreter";

    static final Random random = new Random(42);

    // Calculate distance between GPS coordinates in meters
    static double distance(
            double lat1, double lon1,
            double lat2, double lon2
    ) {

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



    static String downloadOverpassData(String body)
            throws Exception {

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(15))
                .build();

        for (int attempt = 1; attempt <= 4; attempt++) {

            System.out.println(
                    "Sending Overpass request. Attempt "
                            + attempt + "/4"
            );

            try {

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(OVERPASS_URL))
                        .timeout(java.time.Duration.ofSeconds(45))
                        .header(
                                "Content-Type",
                                "application/x-www-form-urlencoded"
                        )
                        .header(
                                "User-Agent",
                                "NCCAR-GPS-Simulator/1.0"
                        )
                        .POST(
                                HttpRequest.BodyPublishers.ofString(body)
                        )
                        .build();

                long start = System.currentTimeMillis();
                System.out.println("Connecting to Overpass...");
                HttpResponse<String> response =
                        client.send(
                                request,
                                HttpResponse.BodyHandlers.ofString()
                        );
                System.out.println("Overpass responded.");

                long elapsed =
                        (System.currentTimeMillis() - start) / 1000;

                System.out.println(
                        "Response received in " + elapsed + " seconds."
                );

                if (response.statusCode() == 200) {

                    System.out.println("Download successful!");

                    return response.body();
                }

                int status = response.statusCode();

                System.out.println(
                        "HTTP Error: " + status
                );

                if (status != 429 &&
                        status != 502 &&
                        status != 503 &&
                        status != 504) {

                    throw new RuntimeException(
                            "Overpass error: " + status
                    );
                }

                if (attempt < 4) {

                    long waitSeconds = 30L * attempt;

                    Optional<String> retryAfter =
                            response.headers().firstValue("Retry-After");

                    if (retryAfter.isPresent()) {
                        try {
                            waitSeconds = Math.max(
                                    waitSeconds,
                                    Long.parseLong(retryAfter.get())
                            );
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    System.out.println(
                            "Waiting " + waitSeconds
                                    + " seconds before retry..."
                    );

                    Thread.sleep(waitSeconds * 1000);
                }

            } catch (java.net.http.HttpTimeoutException e) {

                System.out.println("Request timed out.");

                if (attempt == 4) {
                    throw e;
                }

                Thread.sleep(10000);

            } catch (java.io.IOException e) {

                System.out.println(
                        "Connection error: " + e.getMessage()
                );

                if (attempt == 4) {
                    throw e;
                }

                Thread.sleep(10000);
            }
        }

        throw new RuntimeException(
                "Unable to retrieve NCCAR track after retries."
        );
    }


    // Download mapped NCCAR racing geometry
    static List<List<double[]>> downloadTrack()
            throws Exception {

        String query =
                "[out:json][timeout:60];"
                        + "way[\"highway\"=\"raceway\"]"
                        + "(around:2500,"
                        + CENTER_LAT + ","
                        + CENTER_LON + ");"
                        + "out geom;";

        String body =
                "data=" + URLEncoder.encode(
                        query,
                        StandardCharsets.UTF_8
                );



        String responseBody = downloadOverpassData(body);

        JSONObject json = new JSONObject(responseBody);

        JSONArray elements = json.getJSONArray("elements");


        List<List<double[]>> segments =
                new ArrayList<>();

        for (int i = 0; i < elements.length(); i++) {

            JSONObject element =
                    elements.getJSONObject(i);

            if (!element.getString("type").equals("way")) {
                continue;
            }

            if (!element.has("geometry")) {
                continue;
            }

            JSONArray geometry =
                    element.getJSONArray("geometry");

            List<double[]> segment =
                    new ArrayList<>();

            for (int j = 0; j < geometry.length(); j++) {

                JSONObject point =
                        geometry.getJSONObject(j);

                segment.add(new double[]{
                        point.getDouble("lat"),
                        point.getDouble("lon")
                });
            }

            if (segment.size() >= 2) {

                System.out.println(
                        "Way ID: " + element.getLong("id")
                                + " | Points: " + segment.size()
                );

                segments.add(segment);
            }
        }

        if (segments.isEmpty()) {
            throw new RuntimeException(
                    "No highway=raceway geometry found near NCCAR. "
                            + "The track may not be mapped with this OSM tag."
            );
        }

        System.out.println(
                "Found " + segments.size() + " racing ways."
        );

        return segments;
    }

    // Assemble connected ways into a continuous closed circuit
    static List<double[]> assembleTrack(
            List<List<double[]>> segments
    ) {

        // Start with the longest segment
        int longestIndex = 0;
        double longestLength = 0;

        for (int i = 0; i < segments.size(); i++) {

            List<double[]> segment = segments.get(i);

            double length = 0;

            for (int j = 1; j < segment.size(); j++) {

                double[] a = segment.get(j - 1);
                double[] b = segment.get(j);

                length += distance(
                        a[0], a[1],
                        b[0], b[1]
                );
            }

            if (length > longestLength) {
                longestLength = length;
                longestIndex = i;
            }
        }

        List<List<double[]>> remaining =
                new ArrayList<>(segments);

        List<double[]> track =
                new ArrayList<>(remaining.remove(longestIndex));

        double[] start = track.get(0);

        while (true) {

            double[] end =
                    track.get(track.size() - 1);

            // Check whether circuit is already closed
            double closingDistance = distance(
                    end[0], end[1],
                    start[0], start[1]
            );

            if (closingDistance <= MAX_CONNECT_GAP) {
                break;
            }

            int bestIndex = -1;
            boolean reverse = false;
            double bestDistance = Double.MAX_VALUE;

            // Find the nearest connected segment
            for (int i = 0; i < remaining.size(); i++) {

                List<double[]> segment = remaining.get(i);

                double[] first = segment.get(0);
                double[] last =
                        segment.get(segment.size() - 1);

                double dFirst = distance(
                        end[0], end[1],
                        first[0], first[1]
                );

                double dLast = distance(
                        end[0], end[1],
                        last[0], last[1]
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

            if (bestIndex == -1 ||
                    bestDistance > MAX_CONNECT_GAP) {

                throw new RuntimeException(
                        "Could not assemble NCCAR circuit. "
                                + "Nearest gap: "
                                + bestDistance
                                + " meters. Inspect OSM geometry."
                );
            }

            List<double[]> next =
                    remaining.remove(bestIndex);

            if (reverse) {
                Collections.reverse(next);
            }

            // Avoid duplicate connecting coordinate
            track.addAll(
                    next.subList(1, next.size())
            );
        }

        // Close the circuit
        double[] last =
                track.get(track.size() - 1);

        double closingDistance = distance(
                last[0], last[1],
                start[0], start[1]
        );

        if (closingDistance > 1) {
            track.add(start);
        }

        return track;
    }

    // Calculate cumulative distance along the track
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

    // Get interpolated position at a distance along track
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

    public static void main(String[] args)
            throws Exception {

        System.out.println("Starting NCCAR simulator...");

        System.out.println("Downloading NCCAR track geometry...");

        List<List<double[]>> segments = downloadTrack();

        System.out.println(
                "Downloaded " + segments.size() + " track segments."
        );

        System.out.println("Assembling track...");

        List<double[]> track = assembleTrack(segments);

        System.out.println("Track assembled successfully.");

        System.out.println(
                "Downloading NCCAR track geometry..."
        );



        List<Double> distances =
                calculateDistances(track);

        double totalDistance =
                distances.get(distances.size() - 1);

        System.out.println(
                "Track points: " + track.size()
        );

        System.out.println(
                "Track length: "
                        + String.format("%.2f", totalDistance)
                        + " meters"
        );

        // Generate GPS session
        List<String> output = new ArrayList<>();

        LocalTime startTime =
                LocalTime.of(16, 16, 6);

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("HH:mm:ss");

        System.out.println(
                "Generating 15-minute session..."
        );

        for (int second = 0;
             second <= SESSION_SECONDS;
             second++) {

            // Position along circuit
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

            // Simulate small GPS variations
            lat += random.nextGaussian() * 0.000005;
            lon += random.nextGaussian() * 0.000005;

            // Timestamp
            LocalTime timestamp =
                    startTime.plusSeconds(second);

            output.add(
                    lat + " "
                            + lon + " "
                            + timestamp.format(formatter)
            );
        }

        // Save GPS data
        Files.write(
                Path.of("nccar_session.txt"),
                output
        );

        System.out.println();
        System.out.println(
                "NCCAR session generated!"
        );

        System.out.println(
                "Records: " + output.size()
        );

        System.out.println(
                "File: nccar_session.txt"
        );

        System.out.println();
        System.out.println("First 10 records:");

        for (int i = 0; i < 10; i++) {
            System.out.println(output.get(i));
        }
    }
}
