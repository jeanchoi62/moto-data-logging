package com.mdl.moto_data_logging.dto;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LapDTO {

    private Long lapId;
    private LocalTime lapStartTime;
    private LocalTime lapEndTime;
    private Long lapTime;
    private Long sessionIdFk;
}