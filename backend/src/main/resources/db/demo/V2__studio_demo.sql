-- Shared local demo password: TutorSlot123!
INSERT INTO app_user(name,email,role,password_hash)
SELECT name,login || '@tutorslot.test',role,'$2b$12$xuPxPEpm571JMRndx1irNeOtTMJVDCQ1JQ6eXEoaJakm6hG8mq/aC'
FROM (VALUES ('Mira Rao','mira','TUTOR'),('Asha Nair','asha','STUDENT'),('Ravi Shah','ravi','STUDENT'),
 ('Diya Das','diya','STUDENT'),('Ishan Roy','ishan','STUDENT'),('Neha Jain','neha','STUDENT'),('Arjun Sen','arjun','STUDENT')) s(name,login,role);
INSERT INTO tutor_class(tutor_id,title,topic,description,starts_at,duration_minutes,capacity)
SELECT u.id,s.title,s.topic,s.details,date_trunc('hour',now()) + s.hours * interval '1 hour',s.minutes,s.seats
FROM app_user u CROSS JOIN (VALUES
 ('Java Basics','Java','Work through types, loops and methods, then build a small number-guessing game together.',26,60,5),
 ('SQL Joins in Practice','SQL','Connect tables and write queries that answer real questions about your data.',49,75,8),
 ('React State Workshop','React','Build an interactive interface with components, events and state.',73,60,6),
 ('Thinking in Algorithms','Algorithms','Trace a search by hand and count how many comparisons it takes.',-26,45,5)
) s(title,topic,details,hours,minutes,seats) WHERE u.email='mira@tutorslot.test';
INSERT INTO booking(class_id,student_id) SELECT c.id,u.id FROM tutor_class c CROSS JOIN app_user u
WHERE (c.title='Java Basics' AND split_part(u.email,'@',1) IN ('diya','ishan','neha','arjun'))
   OR (c.title='Thinking in Algorithms' AND split_part(u.email,'@',1) IN ('asha','ravi'));
