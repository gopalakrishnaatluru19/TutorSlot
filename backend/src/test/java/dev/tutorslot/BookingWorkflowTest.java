package dev.tutorslot;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.*;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BookingWorkflowTest {
  @LocalServerPort int port;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate sql;
  @Autowired DataSource database;
  final String run = UUID.randomUUID().toString();
  HttpClient tutor, asha, ravi;

  @BeforeEach
  void users() throws Exception {
    tutor = account("tutor", "TUTOR");
    asha = account("asha", "STUDENT");
    ravi = account("ravi", "STUDENT");
  }

  HttpClient account(String name, String role) throws Exception {
    String email = name + "." + run + "@test.invalid";
    sql.update(
        "insert into app_user(name,email,role,password_hash) values (?,?,?,?)",
        name,
        email,
        role,
        "$2b$12$xuPxPEpm571JMRndx1irNeOtTMJVDCQ1JQ6eXEoaJakm6hG8mq/aC");
    var client =
        HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .build();
    assertThat(
            call(client, "POST", "/auth/login", Map.of("email", email, "password", "TutorSlot123!"))
                .statusCode())
        .isEqualTo(200);
    return client;
  }

  HttpResponse<String> call(HttpClient client, String method, String path, Object data)
      throws Exception {
    var body =
        data == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data));
    var req =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api" + path))
            .timeout(Duration.ofSeconds(25))
            .header("Content-Type", "application/json")
            .header("X-TutorSlot", "1")
            .method(method, body)
            .build();
    return client.send(req, HttpResponse.BodyHandlers.ofString());
  }

  long create(int capacity) throws Exception {
    var res =
        call(
            tutor,
            "POST",
            "/classes",
            Map.of(
                "title",
                "Java Basics",
                "topic",
                "Java",
                "description",
                "Loops and methods",
                "startsAt",
                Instant.now().plusSeconds(86400).toString(),
                "durationMinutes",
                60,
                "capacity",
                capacity));
    assertThat(res.statusCode()).isEqualTo(201);
    return json.readTree(res.body()).path("id").asLong();
  }

  int count(long id) {
    return sql.queryForObject("select count(*) from booking where class_id=?", Integer.class, id);
  }

  @Test
  void simultaneousStudentsContendForOneRemainingSeat() throws Exception {
    long id = create(5);
    String path = "/classes/" + id + "/bookings";
    for (int i = 0; i < 4; i++)
      assertThat(call(account("seed" + i, "STUDENT"), "POST", path, null).statusCode())
          .isEqualTo(201);
    var pool = Executors.newFixedThreadPool(2);
    try (var blocker = database.getConnection()) {
      blocker.setAutoCommit(false);
      try (var row = blocker.prepareStatement("select id from tutor_class where id=? for update")) {
        row.setLong(1, id);
        row.executeQuery().close();
      }
      var first = pool.submit(() -> call(asha, "POST", path, null));
      var second = pool.submit(() -> call(ravi, "POST", path, null));
      // Release the class only after PostgreSQL observes both concurrent waiters.
      long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
      int waiting = 0;
      while (waiting < 2 && System.nanoTime() < deadline) {
        waiting =
            sql.queryForObject(
                """
                select count(*) from pg_stat_activity where datname=current_database()
                and wait_event_type='Lock' and lower(query) like '%tutor_class%'
                """,
                Integer.class);
        if (waiting < 2) Thread.sleep(20);
      }
      blocker.commit();
      assertThat(waiting)
          .as("both booking requests waited for the same row")
          .isGreaterThanOrEqualTo(2);
      var a = first.get(15, TimeUnit.SECONDS);
      var b = second.get(15, TimeUnit.SECONDS);
      assertThat(List.of(a.statusCode(), b.statusCode())).containsExactlyInAnyOrder(201, 409);
      var loser = a.statusCode() == 409 ? a : b;
      assertThat(json.readTree(loser.body()).path("code").asText()).isEqualTo("CLASS_FULL");
      assertThat(json.readTree(loser.body()).path("message").asText()).isEqualTo("Class full");
      assertThat(count(id)).isEqualTo(5);
      assertThat(
              json.readTree(call(tutor, "GET", "/classes/" + id + "/roster", null).body()).size())
          .isEqualTo(5);
      var winner = a.statusCode() == 201 ? asha : ravi;
      assertThat(json.readTree(call(winner, "POST", path, null).body()).path("code").asText())
          .isEqualTo("ALREADY_BOOKED");
      assertThat(call(winner, "DELETE", path + "/me", null).statusCode()).isEqualTo(204);
      assertThat(call(winner == asha ? ravi : asha, "POST", path, null).statusCode())
          .isEqualTo(201);
      assertThat(count(id)).isEqualTo(5);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void attendanceAndPracticeRespectOwnershipEnrollmentAndTime() throws Exception {
    long id = create(2);
    String path = "/classes/" + id;
    long booking =
        json.readTree(call(asha, "POST", path + "/bookings", null).body()).path("id").asLong();
    var mark = Map.of("attendance", "PRESENT");
    assertThat(call(asha, "GET", path + "/roster", null).statusCode()).isEqualTo(403);
    assertThat(call(account("another-tutor", "TUTOR"), "GET", path + "/roster", null).statusCode())
        .isEqualTo(403);
    assertThat(call(tutor, "PUT", path + "/roster/" + booking, mark).statusCode()).isEqualTo(409);
    sql.update("update tutor_class set starts_at=now()-interval '2 hours' where id=?", id);
    assertThat(call(asha, "DELETE", path + "/bookings/me", null).statusCode()).isEqualTo(409);
    assertThat(call(tutor, "PUT", path + "/roster/" + booking, mark).statusCode()).isEqualTo(204);
    assertThat(
            call(
                    tutor,
                    "POST",
                    path + "/assignment",
                    Map.of("title", "Loop practice", "instructions", "Print the even numbers."))
                .statusCode())
        .isEqualTo(201);
    assertThat(call(ravi, "PUT", path + "/assignment/completion", null).statusCode())
        .isEqualTo(403);
    assertThat(view(ravi, id).get("assignment").isNull()).isTrue();
    assertThat(view(asha, id).get("assignment").path("title").asText()).isEqualTo("Loop practice");
    assertThat(call(asha, "PUT", path + "/assignment/completion", null).statusCode())
        .isEqualTo(204);
    var entry = json.readTree(call(tutor, "GET", path + "/roster", null).body()).get(0);
    assertThat(entry.path("attendance").asText()).isEqualTo("PRESENT");
    assertThat(entry.path("completedAt").isTextual()).isTrue();
  }

  JsonNode view(HttpClient client, long id) throws Exception {
    for (var row : json.readTree(call(client, "GET", "/classes", null).body()))
      if (row.path("id").asLong() == id) return row;
    throw new AssertionError("Class missing from catalog");
  }
}
