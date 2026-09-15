package com.mdl.moto_data_logging.repositories;

import com.mdl.moto_data_logging.model.TrackDay;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackDaysRepo extends JpaRepository<TrackDay, Long> {
}
