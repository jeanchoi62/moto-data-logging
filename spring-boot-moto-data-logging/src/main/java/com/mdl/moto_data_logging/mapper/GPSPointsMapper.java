package com.mdl.moto_data_logging.mapper;

import com.mdl.moto_data_logging.dto.GPSPointsDTO;
import com.mdl.moto_data_logging.model.GPSPoints;

public class GPSPointsMapper {
    public static GPSPointsDTO mapToGPSPointDTO(GPSPoints gpsPoint) {
        return new GPSPointsDTO(
                gpsPoint.getId(),
                gpsPoint.getLatitude(),
                gpsPoint.getLongitude(),
                gpsPoint.getRecordedAt(),
                gpsPoint.getLapIdFk(),
                gpsPoint.getPointSequence()
        );
    }

    public static GPSPoints mapToGPSPoint(GPSPointsDTO gpsPointDTO) {
        return new GPSPoints(
                gpsPointDTO.getId(),
                gpsPointDTO.getLatitude(),
                gpsPointDTO.getLongitude(),   // was getLatitude()
                gpsPointDTO.getRecordedAt(),
                gpsPointDTO.getLapIdFk(),
                gpsPointDTO.getPointSequence()
        );
    }
}