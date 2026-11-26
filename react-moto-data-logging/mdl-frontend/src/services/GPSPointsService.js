import axios from "axios";

const API_URL = 'http://localhost:8080/api/gpspoints'
 


export const listGpsPointsByLapId = (lapId) => {
    return axios.get(`${API_URL}/lap/${lapId}`);
};