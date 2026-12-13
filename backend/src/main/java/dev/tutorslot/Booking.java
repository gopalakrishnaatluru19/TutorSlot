package dev.tutorslot;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "booking")
class Booking {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "class_id")
  Lesson lesson;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "student_id")
  Account student;

  Instant bookedAt;

  @Enumerated(EnumType.STRING)
  Attendance attendance = Attendance.UNMARKED;

  Instant completedAt;

  enum Attendance {
    UNMARKED,
    PRESENT,
    ABSENT
  }
}
