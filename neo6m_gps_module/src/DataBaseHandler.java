import model.Lap;
import model.Session;
import model.TrackDay;

import java.sql.Date;
import java.time.LocalTime;
import java.util.ArrayList;


public class DataBaseHandler {

    public void run() {
//        Scanner scanner = new Scanner(System.in);
//        System.out.println("What is the file path of the track data you'd like to add?");
//        String filePath = scanner.nextLine();
//        // verify valid filePath
//        System.out.println("You entered: " + filePath);
//        System.out.println("What is the start Latitude coordinate?");
//        double startLat = Double.valueOf(scanner.nextLine());
//        //verify valid startLat
//        System.out.println("You entered: " + startLat);
//        System.out.println("What is the start Longitutde coordinate?");
//        double startLong = Double.valueOf(scanner.nextLine());
//        //verify valid startLong
//        System.out.println("You entered: " + startLong);
//        scanner.close();

        Date date = Date.valueOf("1993-02-15");
        String motorcyle = "Honda CBR250r";
        String track = "VIR";
        String fp = "C:\\Users\\Jean\\Desktop\\output.txt";


        // get trackdayid or create track day
        TrackDay t = new TrackDay();
        int trackDayId = 0;
        if (t.trackDayExists(date)) {
            trackDayId = t.getTrackDayId(date);
        } else {
            t.newTrackDay(date, track, motorcyle);
            trackDayId = t.getTrackDayId(date);
        }

        // create new session with track_day_id
        Session s = new Session();
        s.newSession(trackDayId);
        long sessionId = s.getSessionId();
        // calculate lap times from a single session
        ArrayList<LocalTime[]> loflStartEndLocalTimes = new ArrayList<>();
        loflStartEndLocalTimes = s.calculateStartEndInLocalTime(fp);


        // create and add new lap times with sessionid
        for (LocalTime[] ll : loflStartEndLocalTimes) {
            LocalTime[] currentStartAndEnd = ll;
            LocalTime startLocalTime = currentStartAndEnd[0];
            LocalTime endLocalTime = currentStartAndEnd[1];

            Lap lap = new Lap();
            lap.createLap(startLocalTime, endLocalTime, sessionId);
        }

    }

}
