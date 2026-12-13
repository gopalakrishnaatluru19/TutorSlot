package dev.tutorslot;

import static dev.tutorslot.Account.Role.*;
import static dev.tutorslot.ClassDtos.*;

import java.time.Clock;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional(readOnly = true)
public class ClassService {
  private final Accounts accounts;
  private final Lessons lessons;
  private final Bookings bookings;
  private final Clock clock;

  ClassService(Accounts accounts, Lessons lessons, Bookings bookings, Clock clock) {
    this.accounts = accounts;
    this.lessons = lessons;
    this.bookings = bookings;
    this.clock = clock;
  }

  public List<ClassView> list(Viewer v) {
    var rows = lessons.catalog(v.role() == STUDENT, v.id());
    if (rows.isEmpty()) return List.of();
    var seats =
        bookings.counts(rows.stream().map(c -> c.id).toList()).stream()
            .collect(Collectors.toMap(Bookings.Seats::getClassId, Bookings.Seats::getTotal));
    var mine =
        bookings.findByStudentId(v.id()).stream()
            .collect(Collectors.toMap(b -> b.lesson.getId(), Function.identity()));
    return rows.stream()
        .map(c -> view(c, v, seats.getOrDefault(c.id, 0L), mine.get(c.id)))
        .toList();
  }

  @Transactional
  public ClassView create(Viewer v, NewClass input) {
    v.requireRole(TUTOR);
    if (!input.startsAt().isAfter(clock.instant()))
      throw ApiError.bad("Choose a future start time");
    var c = new Lesson();
    c.tutor = accounts.getReferenceById(v.id());
    c.title = input.title().strip();
    c.topic = input.topic().strip();
    c.description = input.description().strip();
    c.startsAt = input.startsAt();
    c.durationMinutes = input.durationMinutes();
    c.capacity = input.capacity();
    return view(lessons.save(c), v, 0, null);
  }

  // Every operation affecting seat availability locks the same class row first.
  // READ COMMITTED gives the subsequent count a fresh snapshot after any wait.
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public MyBooking book(Viewer v, long id) {
    v.requireRole(STUDENT);
    var c = lock(id);
    upcoming(c);
    if (bookings.findByLessonIdAndStudentId(id, v.id()).isPresent())
      throw ApiError.conflict("ALREADY_BOOKED", "You already booked this class");
    if (bookings.countByLessonId(id) >= c.capacity)
      throw ApiError.conflict("CLASS_FULL", "Class full");
    var b = new Booking();
    b.lesson = c;
    b.student = accounts.getReferenceById(v.id());
    b.bookedAt = clock.instant();
    return summary(bookings.saveAndFlush(b));
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public void cancel(Viewer v, long id) {
    v.requireRole(STUDENT);
    upcoming(lock(id));
    bookings.findByLessonIdAndStudentId(id, v.id()).ifPresent(bookings::delete);
  }

  public List<RosterEntry> roster(Viewer v, long id) {
    owner(v, lessons.findById(id).orElseThrow(ApiError::missing));
    return bookings.roster(id).stream()
        .map(
            b ->
                new RosterEntry(
                    b.id,
                    b.student.getName(),
                    b.student.getEmail(),
                    b.bookedAt,
                    b.attendance.name(),
                    b.completedAt))
        .toList();
  }

  @Transactional
  public void mark(Viewer v, long id, long booking, Mark input) {
    var c = lock(id);
    owner(v, c);
    ended(c);
    var b = bookings.findByIdAndLessonId(booking, id).orElseThrow(ApiError::missing);
    b.attendance = input.attendance();
  }

  @Transactional
  public void assign(Viewer v, long id, Assignment input) {
    var c = lock(id);
    owner(v, c);
    ended(c);
    if (c.assignmentTitle != null)
      throw ApiError.conflict("ALREADY_SHARED", "A practice assignment has already been shared");
    c.assignmentTitle = input.title().strip();
    c.assignmentBody = input.instructions().strip();
  }

  @Transactional
  public void complete(Viewer v, long id) {
    v.requireRole(STUDENT);
    var c = lock(id);
    var b = bookings.findByLessonIdAndStudentId(id, v.id()).orElseThrow(ApiError::denied);
    if (c.assignmentTitle == null)
      throw ApiError.conflict("NO_ASSIGNMENT", "No assignment has been shared");
    if (b.completedAt == null) b.completedAt = clock.instant();
  }

  private Lesson lock(long id) {
    return lessons.lockById(id).orElseThrow(ApiError::missing);
  }

  private void owner(Viewer v, Lesson c) {
    v.requireRole(TUTOR);
    if (c.tutor.getId() != v.id()) throw ApiError.denied();
  }

  private void upcoming(Lesson c) {
    if (!c.phase(clock.instant()).equals("UPCOMING"))
      throw ApiError.conflict("BOOKING_CLOSED", "Booking has closed");
  }

  private void ended(Lesson c) {
    if (!c.phase(clock.instant()).equals("COMPLETED"))
      throw ApiError.conflict("CLASS_NOT_ENDED", "Available after class ends");
  }

  private MyBooking summary(Booking b) {
    return new MyBooking(b.id, b.attendance.name(), b.completedAt);
  }

  private ClassView view(Lesson c, Viewer v, long count, Booking b) {
    var work =
        (b != null || c.tutor.getId() == v.id()) && c.assignmentTitle != null
            ? new Assignment(c.assignmentTitle, c.assignmentBody)
            : null;
    return new ClassView(
        c.id,
        c.title,
        c.topic,
        c.description,
        c.tutor.getName(),
        c.startsAt,
        c.durationMinutes,
        c.capacity,
        count,
        c.phase(clock.instant()),
        b == null ? null : summary(b),
        work);
  }
}
