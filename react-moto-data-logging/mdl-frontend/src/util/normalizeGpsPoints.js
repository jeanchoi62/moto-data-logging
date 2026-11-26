export const normalizeGpsPoints = (rows) =>
  rows
    .map((row) => {
      const lat = Number(row.latitude);
      const lng = Number(row.longitude);
      const date = new Date(row.recordedAt);

      if (Number.isNaN(date.getTime())) return null;

      // "2026-06-14T08:18:23.456Z" -> "08:18:23" (UTC)
      const time = date.toISOString().slice(11, 19);

      // Ignore invalid GPS coordinates and malformed times
      if (
        !Number.isFinite(lat) ||
        !Number.isFinite(lng) ||
        lat === 0 ||
        lng === 0 ||
        lat < -90 ||
        lat > 90 ||
        lng < -180 ||
        lng > 180 ||
        !/^\d{2}:\d{2}:\d{2}$/.test(time)
      ) {
        return null;
      }

      return { lat, lng, time };
    })
    .filter(Boolean);