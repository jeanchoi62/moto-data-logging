import axios from "axios";

const rest_api_laps = 'http://localhost:8080/api/laps';
export const listLaps = () => axios.get(rest_api_laps);