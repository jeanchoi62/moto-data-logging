package com.mdl.moto_data_logging.controller;
import com.mdl.moto_data_logging.dto.SessionDTO;
import com.mdl.moto_data_logging.dto.TrackDayDTO;
import com.mdl.moto_data_logging.model.Session;
import com.mdl.moto_data_logging.repositories.SessionsRepo;
import com.mdl.moto_data_logging.service.SessionService;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@CrossOrigin("*")
@AllArgsConstructor
@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private SessionService sessionService;

    //add session to DB
    @PostMapping
    public ResponseEntity<SessionDTO> createSession(@RequestBody SessionDTO sessionDTO) {
        SessionDTO savedSession = sessionService.createSession(sessionDTO);
        return new ResponseEntity<>(savedSession, HttpStatus.CREATED);
    }

    @GetMapping("{id}")
    public ResponseEntity<SessionDTO> getSessionById(@PathVariable("id") Long sessionId) {
        SessionDTO sessionDTO = sessionService.getSessionById(sessionId);
        return ResponseEntity.ok(sessionDTO);
    }

    @GetMapping
    public ResponseEntity<List<SessionDTO>> getAllSessions() {
        List<SessionDTO> sessions = sessionService.getAllSessions();
        return ResponseEntity.ok(sessions);
    }


}
