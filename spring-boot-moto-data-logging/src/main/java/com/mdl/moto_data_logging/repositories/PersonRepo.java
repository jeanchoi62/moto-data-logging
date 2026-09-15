package com.mdl.moto_data_logging.repositories;

import com.mdl.moto_data_logging.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonRepo extends JpaRepository<Person,Long> {
}
