
def main():
    print("Paste your GPS coordinates below.")
    print("Format: latitude longitude HH:MM:SS")
    lapfk = input("What is the FK_LAP_ID #?:")
    print("Press Enter twice when finished.\n")

    rows = []

    while True:
        line = input()

        if not line.strip():
            break

        parts = line.split()

        if len(parts) != 3:
            print(f"Invalid row (skipped): {line}")
            continue

        try:
            latitude = float(parts[0])
            longitude = float(parts[1])
            timestamp = parts[2]

            # Validate timestamp format
            from datetime import datetime
            datetime.strptime(timestamp, "%H:%M:%S")

            rows.append(
                f"({latitude}, {longitude}, '{timestamp}')"
            )

        except ValueError:
            print(f"Invalid row (skipped): {line}")

    print("\n--- CONVERTED SQL VALUES ---\n")
    print(f"INSERT INTO gps_points ( latitude, longitude, recorded_at, fk_lap_id, point_sequence ) SELECT data.latitude, data.longitude, data.recorded_at::TIME, {lapfk}, ROW_NUMBER() OVER () FROM ( VALUES")

    for i, row in enumerate(rows):
        ending = "," if i < len(rows) - 1 else ""
        print("    " + row + ending)


    print(") AS data(latitude, longitude, recorded_at);")


if __name__ == "__main__":
    main()
