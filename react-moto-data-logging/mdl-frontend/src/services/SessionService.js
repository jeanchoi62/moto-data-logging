import axios from "axios";

const rest_api_sessions = 'http://localhost:8080/api/sessions';
export const listSessions = () => axios.get(rest_api_sessions);