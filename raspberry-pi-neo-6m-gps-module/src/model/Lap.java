package model;

import java.io.File;
import java.io.FileNotFoundException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Time;
import java.time.Duration;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Scanner;

public class Lap {
    private Long id;
    private LocalTime lapStartTime;
    private LocalTime lapEndTime;
    private Long lapTime;
    private Long sessionId; //fk

    public void createLap(LocalTime lapStartTime, LocalTime lapEndTime, long sessionId) {
        String url = "jdbc:postgresql://localhost:5432/moto_data_logging";
        String user = "postgres";
        String password = "postgres";

        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            if (conn!=null){
                String sql = "INSERT INTO laps(lap_start_time, lap_end_time, lap_time, session_id) VALUES (?, ?, ?, ?)";
                PreparedStatement pstmt = conn.prepareStatement(sql);

                pstmt.setTime(1, Time.valueOf(lapStartTime));
                pstmt.setTime(2, Time.valueOf(lapEndTime));
                Duration duration = Duration.between(lapStartTime, lapEndTime);
                pstmt.setLong(3, duration.toSeconds());
                pstmt.setLong(4, sessionId);

                int rowsInserted = pstmt.executeUpdate();

            } else {
                System.out.println("in try catch, no rows");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }






}
