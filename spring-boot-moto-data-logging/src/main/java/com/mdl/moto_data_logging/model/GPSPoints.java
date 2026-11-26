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
@Table(name="gps_points")
public class GPSPoints {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name="longitude")
    private Double longitude;

    @Column(name="recorded_at")
    private LocalTime recordedAt;

    @Column(name="fk_lap_id")
    private Long lapIdFk;

    @Column(name="point_sequence")
    private Long pointSequence;
}
