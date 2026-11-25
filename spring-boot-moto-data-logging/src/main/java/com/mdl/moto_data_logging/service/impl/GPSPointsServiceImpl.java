package com.mdl.moto_data_logging.service.impl;
import com.mdl.moto_data_logging.dto.GPSPointsDTO;
import com.mdl.moto_data_logging.exception.ResourceNotFoundException;
import com.mdl.moto_data_logging.mapper.GPSPointsMapper;
import com.mdl.moto_data_logging.mapper.TrackDayMapper;
import com.mdl.moto_data_logging.model.GPSPoints;
import com.mdl.moto_data_logging.model.TrackDay;
import com.mdl.moto_data_logging.repositories.GPSPointsRepo;
import com.mdl.moto_data_logging.service.GPSPointsService;
import lombok.AllArgsConstructor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class GPSPointsServiceImpl implements GPSPointsService {
    private GPSPointsRepo gpsPointsRepo;

    @Override
    public GPSPointsDTO createGPSPoint(GPSPointsDTO gpsPointsDTO) {
        GPSPoints gpsPoint = GPSPointsMapper.mapToGPSPoint(gpsPointsDTO);
        GPSPoints savedGPSPoint = gpsPointsRepo.save(gpsPoint);
        return GPSPointsMapper.mapToGPSPointDTO(savedGPSPoint);
    }

    @Override
    public GPSPointsDTO getGPSPointById(Long gpsId) {
        GPSPoints gpsPoints = gpsPointsRepo.findById(gpsId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("GPS point does not exist with given id: " + gpsId));
        return GPSPointsMapper.mapToGPSPointDTO(gpsPoints);
    }

    @Override
    public List<GPSPointsDTO> getAllGPSPoints() {
        List<GPSPoints> gpsPoints = gpsPointsRepo.findAll();
        return gpsPoints.stream().map((gpsPoint -> GPSPointsMapper.mapToGPSPointDTO(gpsPoint)))
                .collect(Collectors.toList());
    }

    @Override
    public List<GPSPointsDTO> getGPSPointsByLapId(Long lapId) {

        List<GPSPoints> gpsPoints = gpsPointsRepo.findAll();

        return gpsPoints.stream()
                .filter(gpsPoint -> gpsPoint.getLapIdFk().equals(lapId))
                .map(GPSPointsMapper::mapToGPSPointDTO)
                .collect(Collectors.toList());
    }


}
