package com.mdl.moto_data_logging.repositories;
import com.mdl.moto_data_logging.model.Lap;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LapsRepo extends JpaRepository<Lap, Long>{
}
