package com.mdl.moto_data_logging.model;
import jakarta.persistence.*;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Data
@Table(name="laps")
public class Lap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lap_id")
    private Long lapId;

    @Column(name = "lap_start_time")
    private LocalTime lapStartTime;

    @Column(name = "lap_end_time")
    private LocalTime lapEndTime;

    @Column(name = "lap_time", insertable = false, updatable = false)
    private Long lapTime;

    @Column(name = "session_id_fk")
    private Long sessionIdFk;

    @Column(name = "id", insertable = false, updatable = false)
    private Long id;
}













//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @Column(name = "lap_start_time")
//    private LocalTime lapStartTime;
//
//    @Column(name="lap_end_time")
//    private LocalTime lapEndTime;
//
//    @Column(name="lap_time")
//    private Long lapTime;
//
//    @Column(name="session_id_fk")
//    private Long sessionIdFk;

