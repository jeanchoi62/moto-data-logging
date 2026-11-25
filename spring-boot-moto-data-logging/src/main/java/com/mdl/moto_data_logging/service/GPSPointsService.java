package com.mdl.moto_data_logging.service;
import com.mdl.moto_data_logging.dto.GPSPointsDTO;
import java.util.List;

public interface GPSPointsService {
    GPSPointsDTO createGPSPoint(GPSPointsDTO gpsPointsDTO);
    GPSPointsDTO getGPSPointById(Long id);
    List<GPSPointsDTO> getAllGPSPoints();
    List<GPSPointsDTO> getGPSPointsByLapId(Long LapId);
}
