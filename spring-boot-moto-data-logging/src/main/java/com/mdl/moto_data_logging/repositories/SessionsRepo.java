package com.mdl.moto_data_logging.repositories;
import com.mdl.moto_data_logging.model.Session;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionsRepo extends JpaRepository<Session,Long> {
}
