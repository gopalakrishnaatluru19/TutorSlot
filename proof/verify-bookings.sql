-- Select and execute each statement separately in pgAdmin Query Tool.
WITH target AS (
  SELECT c.id,c.title,c.capacity FROM tutor_class c JOIN app_user t ON t.id=c.tutor_id
  WHERE c.title LIKE 'Java Basics%' AND t.email='mira@tutorslot.test'
  ORDER BY c.id DESC LIMIT 1
)
SELECT c.id AS class_id, c.title, c.capacity, count(b.id) AS saved_bookings,
       count(DISTINCT b.student_id) AS distinct_students, c.capacity-count(b.id) AS seats_left
FROM target c LEFT JOIN booking b ON b.class_id=c.id
GROUP BY c.id,c.title,c.capacity;

WITH target AS (
  SELECT c.id FROM tutor_class c JOIN app_user t ON t.id=c.tutor_id
  WHERE c.title LIKE 'Java Basics%' AND t.email='mira@tutorslot.test'
  ORDER BY c.id DESC LIMIT 1
)
SELECT b.id AS booking_id, s.name AS student, s.email, b.booked_at, b.attendance
FROM target t JOIN booking b ON b.class_id=t.id JOIN app_user s ON s.id=b.student_id
ORDER BY b.booked_at,b.id;
