package com.mdl.moto_data_logging.service.impl;

import com.mdl.moto_data_logging.dto.TrackDayDTO;
import com.mdl.moto_data_logging.exception.ResourceNotFoundException;
import com.mdl.moto_data_logging.mapper.TrackDayMapper;
import com.mdl.moto_data_logging.model.TrackDay;
import com.mdl.moto_data_logging.repositories.TrackDaysRepo;
import com.mdl.moto_data_logging.service.TrackDayService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class TrackDayServiceImpl implements TrackDayService {
    private TrackDaysRepo trackDaysRepo;

    @Override
    public TrackDayDTO createTrackDay(TrackDayDTO trackDayDTO) {
        TrackDay trackDay = TrackDayMapper.mapToTrackDay(trackDayDTO);
        TrackDay savedTrackDay = trackDaysRepo.save(trackDay);
        return TrackDayMapper.mapToTrackDayDTO(savedTrackDay);
    }

    @Override
    public TrackDayDTO getTrackDayById(Long trackDayId) {
        TrackDay trackDay = trackDaysRepo.findById(trackDayId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Track Day does not exist with given id: " + trackDayId));
        return TrackDayMapper.mapToTrackDayDTO(trackDay);
    }

    @Override
    public List<TrackDayDTO> getAllTrackDays() {
        List<TrackDay> trackDays = trackDaysRepo.findAll();
        return trackDays.stream().map((trackDay -> TrackDayMapper.mapToTrackDayDTO(trackDay)))
                .collect(Collectors.toList());
    }
}
