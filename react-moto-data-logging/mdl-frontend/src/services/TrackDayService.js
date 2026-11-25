import axios from "axios";

const REST_API_BASE_URL = 'http://localhost:8080/api/trackdays';
export const listTrackDays = () => axios.get(REST_API_BASE_URL);
const rest_api_gpsPoints = 'http://localhost:8080/api/gpspoints';
export const getGpsPointsForTrackDay = () => axios.get(rest_api_gpsPoints);