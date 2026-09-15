package com.mdl.moto_data_logging.controller;
import com.mdl.moto_data_logging.dto.TrackDayDTO;
import com.mdl.moto_data_logging.model.TrackDay;
import com.mdl.moto_data_logging.repositories.TrackDaysRepo;
import com.mdl.moto_data_logging.service.TrackDayService;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@CrossOrigin("*")
@AllArgsConstructor
@RestController
@RequestMapping("/api/trackdays")
public class TrackDayController {

    private TrackDayService trackDayService;

    @PostMapping
    public ResponseEntity<TrackDayDTO> createTrackDay(@RequestBody TrackDayDTO trackDayDTO) {
        TrackDayDTO savedTrackDay = trackDayService.createTrackDay(trackDayDTO);
        return new ResponseEntity<>(savedTrackDay, HttpStatus.CREATED);
    }

    @GetMapping("{id}")
    public ResponseEntity<TrackDayDTO> getTrackDayById(@PathVariable("id") Long trackDayId) {
        TrackDayDTO trackDayDTO = trackDayService.getTrackDayById(trackDayId);
        return ResponseEntity.ok(trackDayDTO);
    }


    @GetMapping
    public ResponseEntity<List<TrackDayDTO>> getAllTrackDays() {
        List<TrackDayDTO> trackDays = trackDayService.getAllTrackDays();
        return ResponseEntity.ok(trackDays);
    }
}
