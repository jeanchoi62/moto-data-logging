#base_gps_outputs.py

import sys
sys.path.append('/home/pi/moto-data-logging/venv/lib/python3.13/site-packages')
import os
from datetime import datetime
import serial
import pynmea2

now = datetime.now()

# mdl_data/<year>_<month>_<day>/ next to this script (created automatically if missing)
base_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "mdl_data")
data_dir = os.path.join(base_dir, now.strftime("%Y_%m_%d"))
os.makedirs(data_dir, exist_ok=True)

# New file for each run, named by start time
filename = now.strftime("session_%Y-%m-%d_%H-%M-%S.txt")
filepath = os.path.join(data_dir, filename)

port = "/dev/ttyAMA0"
ser = serial.Serial(port, baudrate=9600, timeout=20.0)

with open(filepath, "w") as f:
    while True:
        try:
            newdata = ser.readline()
            n_data = newdata.decode('latin-1')
            if n_data[0:6] == '$GPRMC':
                newmsg = pynmea2.parse(n_data)
                if newmsg.status != 'A':   # skip lines with no valid GPS fix
                    continue
                lat = str(newmsg.latitude)
                lng = str(newmsg.longitude)
                recorded_at = newmsg.timestamp.strftime("%H:%M:%S")
                f.write(f"{lat} {lng} {recorded_at}\n")
                f.flush()   # write to disk immediately so power loss doesn't lose data
        except Exception as e:
            print(f"Error Type: {type(e).__name__} - Message: {e}")
            continue