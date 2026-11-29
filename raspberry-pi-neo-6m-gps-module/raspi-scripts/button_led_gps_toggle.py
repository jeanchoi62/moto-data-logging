#button_led_gps_toggle.py

import subprocess
import sys
import threading
import time
from pathlib import Path

from gpiozero import Button
from RPLCD.i2c import CharLCD

# Script to start/stop with the button. Change this to your own script.
SCRIPT_PATH = Path(__file__).with_name("base_gps_outputs.py")

RESTART_DELAY = 2  # seconds to wait before restarting after an unexpected stop

lcd = CharLCD(
    i2c_expander='PCF8574',
    address=0x27,
    port=1,
    cols=16,
    rows=2,
    backlight_enabled=True,
)

# bounce_time ignores contact bounce so one press = one toggle
button = Button(17, bounce_time=0.05)

process = None
want_running = False                    # True from "start" press until "stop" press
toggle_requested = threading.Event()    # set by the button, handled by the main loop


def show(line1, line2=""):
    lcd.clear()
    lcd.write_string(line1[:16])
    if line2:
        lcd.cursor_pos = (1, 0)
        lcd.write_string(line2[:16])


def is_running():
    return process is not None and process.poll() is None


def start_script():
    global process
    process = subprocess.Popen([sys.executable, str(SCRIPT_PATH)])
    print("script started")
    show("Session running", "Press to stop")


def stop_script():
    global process
    if process is not None:
        process.terminate()
        try:
            process.wait(timeout=3)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()
    process = None
    print("script stopped")
    show("Press to start", "new session")


def on_press():
    # Only signal the main loop; it does all the start/stop work
    toggle_requested.set()


button.when_pressed = on_press

show("MOTO DATA LOGGING")

restart_at = None  # time at which to restart after a crash

try:
    while True:
        if toggle_requested.is_set():
            toggle_requested.clear()
            print("button pressed: ", end="")
            if want_running:
                want_running = False
                restart_at = None
                stop_script()
            else:
                want_running = True
                restart_at = None
                start_script()

        elif want_running and not is_running():
            # Script died but nobody pressed stop -> restart it after a short delay
            if restart_at is None:
                code = process.returncode if process is not None else None
                print(f"script exited unexpectedly (code {code}), restarting...")
                show("Unexpected quit", "Restarting...")
                restart_at = time.monotonic() + RESTART_DELAY
            elif time.monotonic() >= restart_at:
                restart_at = None
                start_script()

        time.sleep(0.1)
except KeyboardInterrupt:
    pass
finally:
    if is_running():
        process.terminate()
    lcd.clear()
    lcd.backlight_enabled = False