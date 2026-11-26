import sys
sys.path.append('/home/pi/moto-data-logging/venv/lib/python3.13/site-packages')
import serial
import pynmea2
from RPLCD.i2c import CharLCD
import time

lcd = CharLCD(
	i2c_expander='PCF8574',
	address=0x27,
	port=1,
	cols=16,
	rows=2,
	backlight_enabled=True,
)

while True:
	port="/dev/ttyAMA0"
	ser=serial.Serial(port, baudrate=9600, timeout=20.0)
	dataout=pynmea2.NMEAStreamReader()
	newdata=ser.readline()
	n_data = newdata.decode('latin-1')
	if n_data[0:6] == '$GPRMC':
		newmsg=pynmea2.parse(n_data)
		lat=str(newmsg.latitude)
		lng=str(newmsg.longitude)
		print(f"Latitude= {lat} Longitude={lng}")
		lcd.clear()
		lcd.write_string(lng)
		time.sleep(1)
		lcd.clear()
	

