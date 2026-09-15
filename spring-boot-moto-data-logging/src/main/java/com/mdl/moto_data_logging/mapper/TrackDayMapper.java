package com.mdl.moto_data_logging.mapper;

import com.mdl.moto_data_logging.dto.TrackDayDTO;
import com.mdl.moto_data_logging.model.TrackDay;

public class TrackDayMapper {
    public static TrackDayDTO mapToTrackDayDTO(TrackDay trackDay) {
        return new TrackDayDTO(
                trackDay.getTrackDayId(),
                trackDay.getTrackDate(),
                trackDay.getTrack(),
                trackDay.getMotorcycle()
        );
    }

    public static TrackDay mapToTrackDay(TrackDayDTO trackDayDTO) {
        return new TrackDay(
                trackDayDTO.getTrackDayId(),
                trackDayDTO.getTrackDate(),
                trackDayDTO.getTrack(),
                trackDayDTO.getMotorcycle()
        );
    }
}
