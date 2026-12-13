package dev.tutorslot;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

interface Bookings extends JpaRepository<Booking, Long> {
  interface Seats {
    Long getClassId();

    long getTotal();
  }

  @Query(
      "select b.lesson.id as classId,count(b) as total from Booking b where b.lesson.id in :ids"
          + " group by b.lesson.id")
  List<Seats> counts(@Param("ids") Collection<Long> ids);

  long countByLessonId(long id);

  List<Booking> findByStudentId(long user);

  Optional<Booking> findByLessonIdAndStudentId(long id, long student);

  Optional<Booking> findByIdAndLessonId(long bookingId, long classId);

  @Query(
      "select b from Booking b join fetch b.student where b.lesson.id=:id order by b.bookedAt,b.id")
  List<Booking> roster(@Param("id") long id);
}
