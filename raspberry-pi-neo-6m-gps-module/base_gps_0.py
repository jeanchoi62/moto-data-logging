import sys
sys.path.append('/home/pi/moto-data-logging/venv/lib/python3.13/site-packages')
import serial
import pynmea2

port = "/dev/ttyAMA0"
ser = serial.Serial(port, baudrate=9600, timeout=20.0)

while True:
    try:
        newdata = ser.readline()
        n_data = newdata.decode('latin-1')
        if n_data[0:6] == '$GPRMC':
            newmsg = pynmea2.parse(n_data)
            lat = str(newmsg.latitude)
            lng = str(newmsg.longitude)
            recorded_at = newmsg.timestamp.strftime("%H:%M:%S")
            print(f"Latitude= {lat} Longitude={lng} Time={recorded_at}")
    except Exception as e:
        print(f"Error Type: {type(e).__name__} - Message: {e}")
        continue