import sys
sys.path.append('/home/pi/moto-data-logging/venv/lib/python3.13/site-packages')
import serial
import pynmea2

while True:
        port="/dev/ttyAMA0"
        try:
            ser=serial.Serial(port, baudrate=9600, timeout=20.0)
            dataout=pynmea2.NMEAStreamReader()
            newdata=ser.readline()
            n_data = newdata.decode('latin-1')
            if n_data[0:6] == '$GPRMC':
                newmsg=pynmea2.parse(n_data)
                lat=str(newmsg.latitude)
                lng=str(newmsg.longitude)
                print(f"Latitude= {lat} Longitude={lng}")
        except Exception as e:
            print(f"Error Type: {type(e).__name__} - Message: {e}")
            continue;
        
        
        


