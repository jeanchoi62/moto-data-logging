import java.io.File;
import java.io.FileNotFoundException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Scanner;

public class DataToLapTimes {
    // data members of class
    String filePath;
    ArrayList<Integer> lapTimes;
    double startingLatitude;
    double startingLongitude;


    // parameterized constructor
    DataToLapTimes(String filePath, double startingLatitude, double startingLongitude) {
        // catch incorrect formatted filepath
        if (filePath == null || filePath.length() <= 2) {
            System.out.println("issue with file path name or formatting.. ");
        }

        this.filePath = filePath;
        this.startingLatitude = startingLatitude;
        this.startingLongitude = startingLongitude;
    }


    // setter method
    // use the file path to extract data and calculate lap times
    public void setSingleSession(String filePath) {
        this.filePath = filePath;
    }

    public void setLapTimes(String filePath) {
        this.lapTimes = getLapTimesInSeconds(filePath);
    }

    // getters
    public ArrayList<Integer> getLapTimes() {
        this.lapTimes = getLapTimesInSeconds(this.filePath);
        return this.lapTimes;
    }



    /* EXTRA METHODS - EXTRA METHODS - EXTRA METHODS - EXTRA METHODS - EXTRA METHODS - EXTRA METHODS - */
// TO DO: ask user for lat and long
    public static ArrayList<String> getLapTimes(String filePath) {
        ArrayList<String> l = getListOfLatLongTimes(filePath);
        String[][] container = shortenLatLong(l);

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




    public static ArrayList<String> getListOfLatLongTimes (String filePath) {
        File file = new File(filePath);

        Scanner sc = null;
        try {
            sc = new Scanner(file);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }

        ArrayList<String> rawDataStrings = new ArrayList<>();

        while (sc.hasNextLine()) {
            rawDataStrings.add(sc.nextLine());
        }

        return rawDataStrings;
    }

    public static String[][] shortenLatLong(ArrayList<String> l) {
        String[][] container=new String[l.size()][];
        int containerIndex = 0;
        for (String s:l) {
            String[] temp = s.split(" ");
            container[containerIndex] = temp;
            containerIndex++;
        }

        for (int i = 0; i < container.length; i++) {
            for (int j = 0; j < container[i].length; j++) {
                // if string is time
                if (j == 2) {
                    continue;
                }
                String currentLatLong = container[i][j];
                // shorten currentLatLong to 6 decimal places
                double value = Double.parseDouble(currentLatLong);
                String result = String.format("%.6f", value); // Result: "12.35"
                container[i][j] = result;
                // if string is time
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
            //System.out.println("(" + currentList[0] + ", " + currentList[1] + "),");
        }

        //fill new list with only valid coordinates and times
        String[][] n = new String[newList.size()][];
        for (int i = 0; i < n.length; i++) {
            n[i] = newList.get(i);
        }

        return n;
    }


    public static double returnLongestDistance(String[][] l) {
        double longest = 0.0;
        int prevIndex = 0;
        String time = "";

        for (int i = 1; i < l.length; i++) {
            if (haversine(Double.parseDouble(l[prevIndex][0]), Double.parseDouble(l[prevIndex][1]), Double.parseDouble(l[i][0]), Double.parseDouble(l[i][1])) > longest) {
                longest = haversine(Double.parseDouble(l[prevIndex][0]), Double.parseDouble(l[prevIndex][1]), Double.parseDouble(l[i][0]), Double.parseDouble(l[i][1]));
                time = l[i][2];
            }
            prevIndex++;
        }

        System.out.println("LONGEST DISTANCE:" + longest + ", " + time);



        return longest;
    }

    public static ArrayList<LocalTime[]> getLapStartAndEndInLocalTime(String filePath) {
        ArrayList<String> times = getLapTimes(filePath);

        if (times.isEmpty()) {
            System.out.println("No lap times. Not able to convert lap times to seconds");
            return null;
        }

        ArrayList<String> lapStartAndEndInLocalTime = new ArrayList<>();
        String prevTime = "";
        String currentTime = "";
        int prevHours = 0;
        int prevMinutes = 0;
        int prevSeconds = 0;
        int currentHours = 0;
        int currentMinutes = 0;
        int currentSeconds = 0;
        LocalTime startLocalTime = LocalTime.of(0,0,0);
        LocalTime currentLocalTime= LocalTime.of(0,0,0);;

        ArrayList<LocalTime[]> ll = new ArrayList<>();



        for (int i=0; i < times.size();i++) {
            String currentLap = times.get(i);
            String[] currentMinsAndSeconds = currentLap.split(":");
            LocalTime[] startEnd = new LocalTime[2];
            if (i==0) {
                prevTime = currentLap;
                prevHours = Integer.valueOf(currentMinsAndSeconds[0]);
                prevMinutes = Integer.valueOf(currentMinsAndSeconds[1]);
                prevSeconds = Integer.valueOf(currentMinsAndSeconds[2]);
                startLocalTime = LocalTime.of(prevHours, prevMinutes, prevSeconds);
                continue;
            }
            currentTime = currentLap;
            currentHours = Integer.valueOf(currentMinsAndSeconds[0]);
            currentMinutes = Integer.valueOf(currentMinsAndSeconds[1]);
            currentSeconds = Integer.valueOf(currentMinsAndSeconds[2]);
            currentLocalTime = LocalTime.of(currentHours, currentMinutes, currentSeconds);
            lapStartAndEndInLocalTime.add(prevTime + " " + currentTime);

            startEnd[0] = startLocalTime;
            startEnd[1] = currentLocalTime;
            ll.add(startEnd);
            prevTime = currentTime;
            startLocalTime = currentLocalTime;

        }



        return ll;


    }


    public static ArrayList<Integer> getLapTimesInSeconds(String filePath) {
        ArrayList<String> times = getLapTimes(filePath);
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
        for (Integer i:lapTimes) {
            System.out.println("LAP " + count + ": " + i);
            count++;
        }

        return lapTimes;
    }


    static double haversine(double lat1, double lon1,
                            double lat2, double lon2)
    {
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
//        String fp = "C:\\Users\\Jean\\Desktop\\output.txt";
//        String fpmac = "/Users/jeanmac/Desktop/output.txt";
//        //getLapTimesInSeconds(fpmac);
//        ArrayList<LocalTime[]> r = getLapStartAndEndInLocalTime(fp);
//        for (LocalTime[] l:r) {
//            for (int i = 0; i < l.length; i++) {
//                System.out.print(l[i] + ",,,,,,, ");
//            }
//            System.out.println();
//        }

        String fp2 = "C:\\Users\\Jean\\Desktop\\output.txt";
        ArrayList<Integer> ltimes = getLapTimesInSeconds(fp2);
        for (int d: ltimes) {
            System.out.println("LAP TIME: " + d);
        }

        ArrayList<LocalTime[]> ltimelist = getLapStartAndEndInLocalTime(fp2);
        for (LocalTime[] f: ltimelist) {
            for (int i = 0; i < f.length; i++) {
                System.out.println(f[i]);

            }
            System.out.println(", ");
        }


    }

}