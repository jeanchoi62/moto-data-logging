export const gpsRowsToLines = (rows) =>
  rows
    .map((row) => {
      const date = new Date(row.recordedAt);
      if (Number.isNaN(date.getTime())) return null;

      const time = date.toISOString().slice(11, 19); // HH:MM:SS (UTC)
      return `${row.latitude} ${row.longitude} ${time}`;
    })
    .filter(Boolean);