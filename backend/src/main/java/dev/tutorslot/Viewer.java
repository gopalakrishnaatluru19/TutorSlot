package dev.tutorslot;

import jakarta.servlet.http.HttpServletRequest;
import java.io.Serializable;

record Viewer(long id, String name, String email, Account.Role role) implements Serializable {
  static Viewer require(HttpServletRequest req) {
    var session = req.getSession(false);
    if (session == null || !(session.getAttribute("viewer") instanceof Viewer viewer))
      throw ApiError.login("Sign in to continue");
    return viewer;
  }

  void requireRole(Account.Role required) {
    if (role != required) throw ApiError.denied();
  }
}
