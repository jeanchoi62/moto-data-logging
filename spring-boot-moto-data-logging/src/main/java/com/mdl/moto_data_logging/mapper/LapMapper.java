package com.mdl.moto_data_logging.mapper;
import com.mdl.moto_data_logging.dto.LapDTO;
import com.mdl.moto_data_logging.model.Lap;

public class LapMapper {
    public static LapDTO mapToLapDTO(Lap lap) {
        return new LapDTO(
                lap.getId(),
                lap.getLapStartTime(),
                lap.getLapEndTime(),
                lap.getLapTime(),
                lap.getSessionIdFk()
        );
    }

    public static Lap mapToLap(LapDTO lapDTO) {
        return new Lap(
                lapDTO.getLapId(),
                lapDTO.getLapStartTime(),
                lapDTO.getLapEndTime(),
                lapDTO.getLapTime(),
                lapDTO.getSessionIdFk()
        );
    }
}
