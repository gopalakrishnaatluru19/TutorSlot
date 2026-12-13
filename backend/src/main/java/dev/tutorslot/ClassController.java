package dev.tutorslot;

import static dev.tutorslot.ClassDtos.*;
import static dev.tutorslot.Viewer.require;
import static org.springframework.http.HttpStatus.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/classes")
class ClassController {
  private final ClassService service;

  ClassController(ClassService service) {
    this.service = service;
  }

  @GetMapping
  List<ClassView> list(HttpServletRequest r) {
    return service.list(require(r));
  }

  @PostMapping
  @ResponseStatus(CREATED)
  ClassView create(@Valid @RequestBody NewClass input, HttpServletRequest r) {
    return service.create(require(r), input);
  }

  @PostMapping("/{id}/bookings")
  @ResponseStatus(CREATED)
  MyBooking book(@PathVariable long id, HttpServletRequest r) {
    return service.book(require(r), id);
  }

  @DeleteMapping("/{id}/bookings/me")
  @ResponseStatus(NO_CONTENT)
  void cancel(@PathVariable long id, HttpServletRequest r) {
    service.cancel(require(r), id);
  }

  @GetMapping("/{id}/roster")
  List<RosterEntry> roster(@PathVariable long id, HttpServletRequest r) {
    return service.roster(require(r), id);
  }

  @PutMapping("/{id}/roster/{bookingId}")
  @ResponseStatus(NO_CONTENT)
  void mark(
      @PathVariable long id,
      @PathVariable long bookingId,
      @Valid @RequestBody Mark input,
      HttpServletRequest r) {
    service.mark(require(r), id, bookingId, input);
  }

  @PostMapping("/{id}/assignment")
  @ResponseStatus(CREATED)
  void assign(@PathVariable long id, @Valid @RequestBody Assignment input, HttpServletRequest r) {
    service.assign(require(r), id, input);
  }

  @PutMapping("/{id}/assignment/completion")
  @ResponseStatus(NO_CONTENT)
  void complete(@PathVariable long id, HttpServletRequest r) {
    service.complete(require(r), id);
  }
}
