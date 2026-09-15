package model;

import java.sql.*;
import java.time.LocalDate;

public class TrackDay {
    private Long trackDayId;
    private LocalDate trackDate;
    private String track;
    private String motorcycle;

    public static void getAllTrackDates() {
        String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
        String user = "postgres";
        String password = "postgres";


        // Use try-with-resources to ensure the connection closes automatically
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn != null) {

                // Querying a table
                String query = "SELECT track_date FROM track_days";
                PreparedStatement pstmt = conn.prepareStatement(query);

                try (ResultSet rs = pstmt.executeQuery()) {
                    while(rs.next()) {
                        Date dateValue = rs.getDate(1);
                        System.out.println(dateValue);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("SUCCESSFULLY DISCONNECTED FROM DB");
    }

    public static int getTrackDayId(Date date) {
        if (trackDayExists(date)) {
            String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
            String user = "postgres";
            String password = "postgres";

            try (Connection conn = DriverManager.getConnection(url, user, password)) {
                if (conn!=null){
                    String sql = "SELECT track_day_id FROM track_days WHERE track_date = ?";
                    PreparedStatement pstmt = conn.prepareStatement(sql);
                    pstmt.setDate(1, date);

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            int id = rs.getInt("track_day_id"); // Retrieve the ID
                            System.out.println("Found ID: " + id);
                            return id;
                        }
                    }

                } else {
                    System.out.println("in try catch, no rows");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
        return -99;
    }



    public static boolean trackDayExists(Date date) {
        String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
        String user = "postgres";
        String password = "postgres";


        // Use try-with-resources to ensure the connection closes automatically
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn != null) {

                // Querying a table
                String query = "SELECT EXISTS(SELECT 1 FROM track_days WHERE track_date = ?)";
                PreparedStatement pstmt = conn.prepareStatement(query);
                pstmt.setDate(1, date);


                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        boolean exists = rs.getBoolean(1);
                        if (exists) {
                            System.out.println("track date " + date + " exists!");
                            return true;
                        } else {
                            System.out.println("NO TRACK DATE EXISTS (but table exists)");
                            return false;
                        }

                    } else {
                        System.out.println("in try catch... no date exists");
                        return false;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("SUCCESSFULLY DISCONNECTED FROM DB");
        return false;
    }

    public static void newTrackDay (Date date, String track, String motorcycle) {
        String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
        String user = "postgres";
        String password = "postgres";

        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn!=null){
                String sql = "INSERT INTO track_days(track_date, track, motorcycle) VALUES (?, ?, ?)";
                PreparedStatement pstmt = conn.prepareStatement(sql);

                pstmt.setDate(1, date);
                pstmt.setString(2, track);
                pstmt.setString(3, motorcycle);

                int rowsInserted = pstmt.executeUpdate();
                System.out.println("rows inserted: " + rowsInserted);

            } else {
                System.out.println("in try catch, no rows");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        Date birthdate = Date.valueOf("1993-02-15");
        trackDayExists(birthdate);
    }


}
