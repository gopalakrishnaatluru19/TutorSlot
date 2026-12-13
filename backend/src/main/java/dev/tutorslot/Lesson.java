package dev.tutorslot;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tutor_class")
class Lesson {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "tutor_id")
  Account tutor;

  String title;
  String topic;
  String description;
  Instant startsAt;
  int durationMinutes;
  int capacity;
  String assignmentTitle;
  String assignmentBody;

  public Long getId() {
    return id;
  }

  String phase(Instant now) {
    if (now.isBefore(startsAt)) return "UPCOMING";
    return now.isBefore(startsAt.plusSeconds(60L * durationMinutes)) ? "IN_PROGRESS" : "COMPLETED";
  }
}
