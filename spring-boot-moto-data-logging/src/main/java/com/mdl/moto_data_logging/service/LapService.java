package com.mdl.moto_data_logging.service;
import com.mdl.moto_data_logging.dto.LapDTO;
import java.util.List;

public interface LapService {
    LapDTO createLap(LapDTO lapDTO);
    LapDTO getLapById(Long lapId);
    List<LapDTO> getAllLaps();


}
