package com.mdl.moto_data_logging.model;
import jakarta.persistence.*;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Data
@Table(name="track_days")
public class TrackDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long trackDayId;

    @Column(name = "track_date")
    private LocalDate trackDate;

    @Column(name = "track")
    private String track;

    @Column(name = "motorcycle")
    private String motorcycle;
}
