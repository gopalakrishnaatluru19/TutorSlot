package dev.tutorslot;

import jakarta.persistence.*;

@Entity
@Table(name = "app_user")
class Account {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  String name;
  String email;
  String passwordHash;

  @Enumerated(EnumType.STRING)
  Role role;

  enum Role {
    STUDENT,
    TUTOR
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getEmail() {
    return email;
  }
}
