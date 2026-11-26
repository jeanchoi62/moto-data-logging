
package com.mdl.moto_data_logging.controller;

import com.mdl.moto_data_logging.dto.GPSPointsDTO;
import com.mdl.moto_data_logging.service.GPSPointsService;

import lombok.AllArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin("*")
@AllArgsConstructor
@RestController
@RequestMapping("/api/gpspoints")
public class GPSPointsController {

    private final GPSPointsService gpsPointsService;

    @PostMapping
    public ResponseEntity<GPSPointsDTO> createGPSPoint(
            @RequestBody GPSPointsDTO gpsPointsDTO) {

        GPSPointsDTO savedGPSPoint =
                gpsPointsService.createGPSPoint(gpsPointsDTO);

        return new ResponseEntity<>(savedGPSPoint, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<GPSPointsDTO> getGPSPointById(
            @PathVariable Long id) {

        GPSPointsDTO gpsPointsDTO =
                gpsPointsService.getGPSPointById(id);

        return ResponseEntity.ok(gpsPointsDTO);
    }

    @GetMapping
    public ResponseEntity<List<GPSPointsDTO>> getAllGPSPoints() {

        List<GPSPointsDTO> gpsPoints =
                gpsPointsService.getAllGPSPoints();

        return ResponseEntity.ok(gpsPoints);
    }

    // Get GPS points belonging to a specific lap
    @GetMapping("/lap/{lapId}")
    public ResponseEntity<List<GPSPointsDTO>> getGPSPointsByLapId(
            @PathVariable Long lapId) {

        List<GPSPointsDTO> gpsPoints =
                gpsPointsService.getGPSPointsByLapId(lapId);

        return ResponseEntity.ok(gpsPoints);
    }
}
