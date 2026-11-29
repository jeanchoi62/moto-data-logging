import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SessionSqlGenerator {

    static class Lap {
        String start, end;
        int startSec, endSec;
    }

    static class GpsPoint {
        String lat, lon, time;
        int timeSec;
    }

    // Lap row: "  12     1:03.2  09:08:56  09:09:59"
    private static final Pattern LAP = Pattern.compile(
            "(?<![\\d:.])(\\d+)\\s+\\d+:\\d{2}\\.\\d\\s+(\\d{2}:\\d{2}:\\d{2})\\s+(\\d{2}:\\d{2}:\\d{2})");

    // GPS row: "39.3623 -75.0770 08:57:06"
    private static final Pattern GPS = Pattern.compile(
            "(?<![\\d:.])(-?\\d+\\.\\d+)\\s+(-?\\d+\\.\\d+)\\s+(\\d{2}:\\d{2}:\\d{2})");

    public static void main(String[] args) throws IOException {
        String path = args.length > 0 ? args[0] : "session_data_dump.txt";

        Scanner in = new Scanner(System.in);
        System.out.print("What is the session #? ");
        int session_num = Integer.parseInt(in.nextLine().trim());
        System.out.print("What is the starting lap num? ");
        int starting_lap_num = Integer.parseInt(in.nextLine().trim());

        String text = new String(Files.readAllBytes(Paths.get(path)));

        List<Lap> laps = new ArrayList<>();
        Matcher m = LAP.matcher(text);
        while (m.find()) {
            Lap lap = new Lap();
            lap.start = m.group(2);
            lap.end = m.group(3);
            lap.startSec = toSeconds(lap.start);
            lap.endSec = toSeconds(lap.end);
            laps.add(lap);
        }

        List<GpsPoint> points = new ArrayList<>();
        m = GPS.matcher(text);
        while (m.find()) {
            GpsPoint p = new GpsPoint();
            p.lat = m.group(1);   // kept as text to preserve full precision
            p.lon = m.group(2);
            p.time = m.group(3);
            p.timeSec = toSeconds(p.time);
            points.add(p);
        }

        StringBuilder sql = new StringBuilder();

        // ---- laps ----
        for (int i = 0; i < laps.size(); i++) {
            Lap lap = laps.get(i);
            sql.append(String.format(
                    "INSERT INTO laps (lap_id, lap_start_time, lap_end_time, session_id_fk) VALUES (%d, '%s', '%s', %d);%n",
                    starting_lap_num + i, lap.start, lap.end, session_num));
        }
        sql.append(System.lineSeparator());

        // ---- gps_points ----
        List<String> rows = new ArrayList<>();
        int skipped = 0;
        int[] lapPointCounts = new int[laps.size()];   // per-lap counter, so each lap restarts at 1
        for (GpsPoint p : points) {
            int lapIndex = -1;
            for (int i = 0; i < laps.size(); i++) {
                Lap lap = laps.get(i);
                boolean lastLap = (i == laps.size() - 1);
                if (p.timeSec >= lap.startSec
                        && (p.timeSec < lap.endSec || (lastLap && p.timeSec == lap.endSec))) {
                    lapIndex = i;
                    break;
                }
            }
            if (lapIndex < 0) {
                skipped++;
                continue;
            }
            lapPointCounts[lapIndex]++;
            int pointSequence = lapPointCounts[lapIndex];   // 1, 2, 3... within this lap
            rows.add(String.format("(%s, %s, '%s', %d)",
                    p.lat, p.lon, p.time, starting_lap_num + lapIndex));
        }

        sql.append("INSERT INTO gps_points (\n")
                .append("    latitude,\n")
                .append("    longitude,\n")
                .append("    recorded_at,\n")
                .append("    fk_lap_id\n")
                .append(")\n")
                .append("SELECT\n")
                .append("    data.latitude,\n")
                .append("    data.longitude,\n")
                .append("    data.recorded_at::TIME,\n")
                .append("    data.lap_id\n")
                .append("FROM (\n")
                .append("VALUES");

        System.out.println();
        System.out.println(sql);

        // One System.out.println() per row, e.g.
        // (39.36452938119482, -75.07432160008116, '09:17:02', 8, 1),
        for (int i = 0; i < rows.size(); i++) {
            boolean lastRow = (i == rows.size() - 1);
            System.out.println(rows.get(i) + (lastRow ? "" : ","));
        }

        System.out.println(") AS data(latitude, longitude, recorded_at, lap_id);");
    }

    static int toSeconds(String hms) {
        String[] p = hms.split(":");
        return Integer.parseInt(p[0]) * 3600 + Integer.parseInt(p[1]) * 60 + Integer.parseInt(p[2]);
    }
}