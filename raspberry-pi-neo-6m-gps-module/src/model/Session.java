package model;

import java.io.File;
import java.io.FileNotFoundException;
import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Scanner;

public class Session {
    private Long sessionId;
    private Long trackDayId;


    public static boolean fkTrackDayExists(int id) {
        String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
        String user = "postgres";
        String password = "postgres";


        // Use try-with-resources to ensure the connection closes automatically
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn != null) {

                // Querying a table
                String query = "SELECT EXISTS(SELECT 1 FROM sessions WHERE session_id = ?)";
                PreparedStatement pstmt = conn.prepareStatement(query);
                pstmt.setInt(1, id);


                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        boolean exists = rs.getBoolean(1);
                        if (exists) {
                            System.out.println("session with FK track_day_id " + id + " exists!");
                            return true;
                        } else {
                            System.out.println("session with FK track_day_id " + id + " does NOT exist");
                            return false;
                        }

                    } else {
                        return false;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    // create new session
    public void newSession(int trackDayId) {
        String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
        String user = "postgres";
        String password = "postgres";

        String sql = "INSERT INTO sessions (track_day_id) VALUES (?)";

        // Use try-with-resources to automatically close connections and statements
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            // Set your parameters
            stmt.setInt(1, trackDayId);

            // Execute the insert statement
            int affectedRows = stmt.executeUpdate();

            if (affectedRows > 0) {
                // Retrieve the generated keys
                try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        // Get the auto-increment ID (usually the first column)
                        long generatedId = generatedKeys.getLong(1);
                        this.sessionId = generatedId;
                        System.out.println("Successfully inserted! Generated ID: " + generatedId);
                    } else {
                        throw new SQLException("Inserting user failed, no ID obtained.");
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
    }

    public long getSessionId() {
        // sort through the sessions with given track day id or date
        // return the highest # session_ID
        System.out.println("session id: " + this.sessionId);
        return this.sessionId;
    }


    //########################################################################################################################################
    // #############################################################################################################################
    // returns calculated lap times
    // 3 laps output example:
    // [ 129,
    //   116,
    //   104 ]
    public static ArrayList<Integer> getLapTimesInSeconds(String filePath) {
        ArrayList<String> times = getSessionsCalculatedLocalTimes(filePath);
        if (times.isEmpty()) {
            System.out.println("No lap times. Not able to convert lap times to seconds");
        }

        ArrayList<Integer> lapTimes = new ArrayList<>();
        int prevMinutes = 0;
        int prevSeconds = 0;
        int currentTimeInSeconds = 0;


        for (int i=0; i < times.size();i++) {
            String currentLap = times.get(i);
            String[] currentMinsAndSeconds = currentLap.split(":");
            if (i==0) {
                prevMinutes = Integer.valueOf(currentMinsAndSeconds[1]);
                prevSeconds = Integer.valueOf(currentMinsAndSeconds[2]);
                continue;
            }
            int mins = Integer.valueOf(currentMinsAndSeconds[1]) - prevMinutes;
            int secs = Integer.valueOf(currentMinsAndSeconds[2]) - prevSeconds;
            currentTimeInSeconds = (mins*60) + secs;

            lapTimes.add(currentTimeInSeconds);

            prevMinutes = Integer.valueOf(currentMinsAndSeconds[1]);
            prevSeconds = Integer.valueOf(currentMinsAndSeconds[2]);

        }

        int count = 1;

        return lapTimes;
    }

    //########################################################################################################################################
    // #############################################################################################################################
    // returns calculated lap times
    // 3 laps output example:
    // [
    //   [16:18:41, 16:20:50],
    //   [16:20:50, 16:22:46],
    //   [16:22:46 16:24:30]
    // ]
    public static ArrayList<LocalTime[]> calculateStartEndInLocalTime(String filePath) {
        ArrayList<String> times = getSessionsCalculatedLocalTimes(filePath);
        ArrayList<LocalTime[]> localtimesStartEndsList = new ArrayList<>();
        if (times.isEmpty()) {
            System.out.println("No lap times. Not able to convert lap times to seconds");
        }

        ArrayList<Integer> lapTimes = new ArrayList<>();
        int prevMinutes = 0;
        int prevSeconds = 0;
        int currentTimeInSeconds = 0;
        LocalTime prevLocalTime = LocalTime.of(0,0,0);



        for (int i=0; i < times.size();i++) {
            String currentLap = times.get(i);
            String[] currentMinsAndSeconds = currentLap.split(":");
            LocalTime[] startEnd = new LocalTime[2];
            LocalTime currentLocalTime = LocalTime.parse(currentLap);
            if (i==0) {
                prevMinutes = Integer.valueOf(currentMinsAndSeconds[1]);
                prevSeconds = Integer.valueOf(currentMinsAndSeconds[2]);
                prevLocalTime = currentLocalTime;
                continue;
            }
            int mins = Integer.valueOf(currentMinsAndSeconds[1]) - prevMinutes;
            int secs = Integer.valueOf(currentMinsAndSeconds[2]) - prevSeconds;
            currentTimeInSeconds = (mins*60) + secs;

            lapTimes.add(currentTimeInSeconds);
            startEnd[0] = prevLocalTime;
            startEnd[1] = currentLocalTime;
            localtimesStartEndsList.add(startEnd);

            prevMinutes = Integer.valueOf(currentMinsAndSeconds[1]);
            prevSeconds = Integer.valueOf(currentMinsAndSeconds[2]);
            prevLocalTime = currentLocalTime;

        }

        int count = 1;
        for (Integer i:lapTimes) {
            System.out.println("LAP " + count + ": " + i);
            count++;
        }

        return localtimesStartEndsList;
    }


    // returns list of localtime lap times
    // example: for 3 laps
    // [ 16:18:41
    //   16:20:50
    //   16:22:46
    //   16:24:30 ]
    public static ArrayList<String> getSessionsCalculatedLocalTimes(String filePath) {
        String[][] container = cleanAndValidateLatLong(filePath);
        double startLat = 40.547360;
        double startLon = -74.367021;
        boolean b = false;

        ArrayList<String> rawTimesInStrings = new ArrayList<>();

        for (int i = 138; i < container.length; i++) {
            double lat = Double.parseDouble(container[i][0]);
            double lon = Double.parseDouble(container[i][1]);
            String time = container[i][2];

            if (haversine(startLat, startLon, lat, lon) <= .1) {

                if (lat <= startLat && lon <= startLon) {
                    b = true;
                }

                if (b && (lat >= startLat && lon >= startLon)) {
                    //System.out.println(lat + " " + lon + " " + time);
                    rawTimesInStrings.add(time);
                    b = false;
                }
            }
        }
        return rawTimesInStrings;
    }

    public static String[][] cleanAndValidateLatLong(String filePath) {

        File file = new File(filePath);
        Scanner sc = null;
        try {
            sc = new Scanner(file);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }

        ArrayList<String[]> container = new ArrayList<>();

        while (sc.hasNextLine()) {
            String currentLine = sc.nextLine();
            String[] temp = currentLine.split(" ");
            container.add(temp);
        }


        for (int i = 0; i < container.size(); i++) {
            for (int j = 0; j < container.get(i).length; j++) {
                // if string is time
                if (j == 2) {
                    continue;
                }
                String currentLatLong = container.get(i)[j];
                // shorten currentLatLong to 6 decimal places
                double value = Double.parseDouble(currentLatLong);
                String result = String.format("%.6f", value); // Result: "12.35"
                container.get(i)[j] = result;
            }
        }

        ArrayList<String[]> newList = new ArrayList<>();

        //remove null coordinates
        for (String[] s:container) {
            String[] currentList = s;
            if (currentList[0].charAt(0) == '0' || currentList[1].charAt(0) == '0') {
                continue;
            }
            newList.add(currentList);
        }

        //create and fill new list[][] with only valid coordinates and times
        String[][] n = new String[newList.size()][];
        for (int i = 0; i < n.length; i++) {
            n[i] = newList.get(i);
        }

        return n;
    }

    static double haversine(double lat1, double lon1,
                            double lat2, double lon2) {
        // distance between latitudes and longitudes
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        // convert to radians
        lat1 = Math.toRadians(lat1);
        lat2 = Math.toRadians(lat2);

        // apply formulae
        double a = Math.pow(Math.sin(dLat / 2), 2) +
                Math.pow(Math.sin(dLon / 2), 2) *
                        Math.cos(lat1) *
                        Math.cos(lat2);
        double rad = 6371;
        double c = 2 * Math.asin(Math.sqrt(a));
        return rad * c;
    }




    public static void main(String[] args) {
        String fp = "C:\\Users\\Jean\\Desktop\\shortenedCleanOutput.txt";
        ArrayList<String> d = getSessionsCalculatedLocalTimes(fp);
        for (String s:d) {
            System.out.println(s);
        }


    }

}
