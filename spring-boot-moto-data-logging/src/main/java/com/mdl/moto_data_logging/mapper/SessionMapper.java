package com.mdl.moto_data_logging.mapper;
import com.mdl.moto_data_logging.dto.SessionDTO;
import com.mdl.moto_data_logging.model.Session;

public class SessionMapper {
    public static SessionDTO mapToSessionDTO(Session session) {
        return new SessionDTO(
                session.getSessionId(),
                session.getTrackDayIdFk()
        );
    }

    public static Session mapToSession(SessionDTO sessionDTO) {
        return new Session(
                sessionDTO.getSessionId(),
                sessionDTO.getTrackDayIdFk()
        );
    }
}
