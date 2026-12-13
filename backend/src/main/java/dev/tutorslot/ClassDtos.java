package dev.tutorslot;

import jakarta.validation.constraints.*;
import java.time.Instant;

final class ClassDtos {
  private ClassDtos() {}

  record NewClass(
      @NotBlank @Size(max = 100) String title,
      @NotBlank @Size(max = 30) String topic,
      @NotBlank @Size(max = 800) String description,
      @NotNull Instant startsAt,
      @Min(10) @Max(480) int durationMinutes,
      @Min(1) @Max(100) int capacity) {}

  record Assignment(
      @NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 3000) String instructions) {}

  record Mark(@NotNull Booking.Attendance attendance) {}

  record MyBooking(long id, String attendance, Instant completedAt) {}

  record ClassView(
      long id,
      String title,
      String topic,
      String description,
      String tutor,
      Instant startsAt,
      int durationMinutes,
      int capacity,
      long booked,
      String phase,
      MyBooking mine,
      Assignment assignment) {}

  record RosterEntry(
      long bookingId,
      String name,
      String email,
      Instant bookedAt,
      String attendance,
      Instant completedAt) {}
}
