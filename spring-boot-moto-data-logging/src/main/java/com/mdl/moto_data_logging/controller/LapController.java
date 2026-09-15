package com.mdl.moto_data_logging.controller;
import com.mdl.moto_data_logging.dto.LapDTO;
import com.mdl.moto_data_logging.dto.SessionDTO;
import com.mdl.moto_data_logging.dto.TrackDayDTO;
import com.mdl.moto_data_logging.model.Lap;
import com.mdl.moto_data_logging.repositories.LapsRepo;
import com.mdl.moto_data_logging.service.LapService;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@CrossOrigin("*")
@AllArgsConstructor
@RestController
@RequestMapping("/api/laps")
public class LapController {

    private LapService lapService;

    @PostMapping
    public ResponseEntity<LapDTO> createLap(@RequestBody LapDTO lapDTO) {
        LapDTO savedLap = lapService.createLap(lapDTO);
        return new ResponseEntity<>(savedLap, HttpStatus.CREATED);
    }

    @GetMapping("{id}")
    public ResponseEntity<LapDTO> getLapById(@PathVariable("id") Long lapId) {
        LapDTO lapDTO = lapService.getLapById(lapId);
        return ResponseEntity.ok(lapDTO);
    }


    @GetMapping
    public ResponseEntity<List<LapDTO>> getAllLaps() {
        List<LapDTO> laps = lapService.getAllLaps();
        return ResponseEntity.ok(laps);
    }


}
