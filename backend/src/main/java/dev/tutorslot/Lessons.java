package dev.tutorslot;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

interface Lessons extends JpaRepository<Lesson, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from Lesson c where c.id=:id")
  Optional<Lesson> lockById(@Param("id") long id);

  @Query(
      "select c from Lesson c join fetch c.tutor where :student=true or c.tutor.id=:user order by"
          + " c.startsAt")
  List<Lesson> catalog(@Param("student") boolean student, @Param("user") long user);
}
