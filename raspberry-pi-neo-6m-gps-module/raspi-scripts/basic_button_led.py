import sys
import time
from gpiozero import Button 
from RPLCD.i2c import CharLCD

lcd = CharLCD(
	i2c_expander='PCF8574',
	address=0x27,
	port=1,
	cols=16,
	rows=2,
	backlight_enabled=True,
)

button = Button(17)
print("button pressed first time")
lcd.clear()
lcd.write_string("button pressed ft")

button.wait_for_press()
print("Button pressed second time")

time.sleep(0.5)



try: 
	while True: 
		if button.is_pressed:
			print("button pressed again. program ending.")
			lcd.clear()
			lcd.write_string("ending program!")
			time.sleep(1)
			lcd.clear()
			lcd.backlight_enabled=False
			sys.exit()

	print("inside loop. program running")
	time.sleep(0.1)

except KeyboardInterrupt:
	print("\nProgram forced via keyboard")

