package com.mdl.moto_data_logging.service;

import com.mdl.moto_data_logging.dto.TrackDayDTO;

import java.util.List;

public interface TrackDayService {
    TrackDayDTO createTrackDay(TrackDayDTO trackDayDTO);

    TrackDayDTO getTrackDayById(Long trackDayId);

    List<TrackDayDTO> getAllTrackDays();
}
