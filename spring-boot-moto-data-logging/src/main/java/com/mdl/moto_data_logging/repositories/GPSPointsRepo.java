package com.mdl.moto_data_logging.repositories;
import com.mdl.moto_data_logging.model.GPSPoints;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GPSPointsRepo extends JpaRepository<GPSPoints, Long> {
    List<GPSPoints> findByLapIdFk(Long lapId);
}