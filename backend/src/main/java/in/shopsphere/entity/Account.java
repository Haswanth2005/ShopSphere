package in.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class Account {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String name, email, password;
  private boolean active = true;

  public Account(String name, String email, String hash) {
    this.name = name;
    this.email = email;
    password = hash;
  }
}
