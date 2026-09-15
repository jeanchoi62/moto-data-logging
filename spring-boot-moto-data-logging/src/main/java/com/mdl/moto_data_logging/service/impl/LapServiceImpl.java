package com.mdl.moto_data_logging.service.impl;
import com.mdl.moto_data_logging.dto.LapDTO;
import com.mdl.moto_data_logging.exception.ResourceNotFoundException;
import com.mdl.moto_data_logging.mapper.LapMapper;
import com.mdl.moto_data_logging.mapper.TrackDayMapper;
import com.mdl.moto_data_logging.model.Lap;
import com.mdl.moto_data_logging.model.TrackDay;
import com.mdl.moto_data_logging.repositories.LapsRepo;
import com.mdl.moto_data_logging.service.LapService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class LapServiceImpl implements LapService{
    private LapsRepo lapsRepo;

    @Override
    public LapDTO createLap(LapDTO lapDTO) {
        Lap lap = LapMapper.mapToLap(lapDTO);
        Lap savedLap = lapsRepo.save(lap);
        return LapMapper.mapToLapDTO(savedLap);
    }

    @Override
    public LapDTO getLapById(Long lapId) {
        Lap lap = lapsRepo.findById(lapId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Lap does not exist with given id: " + lapId));
        return LapMapper.mapToLapDTO(lap);
    }

    @Override
    public List<LapDTO> getAllLaps() {
        List<Lap> laps = lapsRepo.findAll();
        return laps.stream().map((lap -> LapMapper.mapToLapDTO(lap)))
                .collect(Collectors.toList());
    }
}
