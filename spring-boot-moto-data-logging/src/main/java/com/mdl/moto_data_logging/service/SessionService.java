package com.mdl.moto_data_logging.service;
import com.mdl.moto_data_logging.dto.SessionDTO;
import java.util.List;

public interface SessionService {
    SessionDTO createSession(SessionDTO sessionDTO);
    SessionDTO getSessionById(Long sessionId);
    List<SessionDTO> getAllSessions();
}
