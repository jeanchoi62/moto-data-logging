
from datetime import datetime, timedelta

# Files
input_file = "njmp_1_session_1.txt"
output_file = "new_njmp_1_session_1.txt"

# ENTER YOUR NEW START TIME HERE
new_start_time = "10:47:12"

# Read input file
with open(input_file, "r") as f:
    lines = f.readlines()

# Find the first valid timestamp
first_old_time = None

for line in lines:
    parts = line.split()

    if len(parts) == 3:
        first_old_time = datetime.strptime(
            parts[2], "%H:%M:%S"
        )
        break

if first_old_time is None:
    raise ValueError("No valid timestamps found in input file.")

# Convert requested start time
new_start = datetime.strptime(
    new_start_time, "%H:%M:%S"
)

# Calculate time difference
time_difference = new_start - first_old_time

# Update all timestamps
with open(output_file, "w") as f:
    for line in lines:
        parts = line.split()

        if len(parts) == 3:
            old_time = datetime.strptime(
                parts[2], "%H:%M:%S"
            )

            new_time = old_time + time_difference

            f.write(
                f"{parts[0]} {parts[1]} "
                f"{new_time.strftime('%H:%M:%S')}\n"
            )
        else:
            f.write(line)

print("Updated file saved as:", output_file)
print("New starting time:", new_start_time)
