
package com.mdl.moto_data_logging.mapper;

import com.mdl.moto_data_logging.dto.LapDTO;
import com.mdl.moto_data_logging.model.Lap;

public class LapMapper {

    public static LapDTO mapToLapDTO(Lap lap) {
        return new LapDTO(
                lap.getLapId(),
                lap.getLapStartTime(),
                lap.getLapEndTime(),
                lap.getLapTime(),
                lap.getSessionIdFk()
        );
    }

    public static Lap mapToLap(LapDTO lapDTO) {
        Lap lap = new Lap();

        lap.setLapId(lapDTO.getLapId());
        lap.setLapStartTime(lapDTO.getLapStartTime());
        lap.setLapEndTime(lapDTO.getLapEndTime());
        lap.setSessionIdFk(lapDTO.getSessionIdFk());

        return lap;
    }
}
