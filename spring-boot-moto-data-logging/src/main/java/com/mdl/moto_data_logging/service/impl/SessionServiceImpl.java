package com.mdl.moto_data_logging.service.impl;
import com.mdl.moto_data_logging.dto.SessionDTO;
import com.mdl.moto_data_logging.exception.ResourceNotFoundException;
import com.mdl.moto_data_logging.mapper.SessionMapper;
import com.mdl.moto_data_logging.model.Session;
import com.mdl.moto_data_logging.repositories.SessionsRepo;
import com.mdl.moto_data_logging.service.SessionService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class SessionServiceImpl  implements SessionService{

    private SessionsRepo sessionsRepo;

    @Override
    public SessionDTO createSession(SessionDTO sessionDTO) {
        Session session = SessionMapper.mapToSession(sessionDTO);
        Session savedSession = sessionsRepo.save(session);
        return SessionMapper.mapToSessionDTO(savedSession);
    }

    @Override
    public SessionDTO getSessionById(Long sessionId) {
        Session session = sessionsRepo.findById(sessionId)
                .orElseThrow(() ->
                    new ResourceNotFoundException("Session does not exist with given session id" + sessionId));
        return SessionMapper.mapToSessionDTO(session);
    }

    @Override
    public List<SessionDTO> getAllSessions() {
        List<Session> sessions = sessionsRepo.findAll();
        return sessions.stream().map((session -> SessionMapper.mapToSessionDTO(session)))
                .collect(Collectors.toList());
    }
}
