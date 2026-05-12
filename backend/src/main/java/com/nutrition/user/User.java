package com.nutrition.user;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@Entity
@Table(name="users")
public class User {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true, length=50)
    private String email;
    @Column(nullable=false)
    private String passwordHash;
    @Column(nullable=false, length=50)
    private String displayName;
    @Column(nullable=false, length=50)
    private String timezone;
    @Column(nullable=false, updatable=false) @CreationTimestamp
    private Instant createdAt;
    @Column(nullable=false) @UpdateTimestamp
    private Instant updatedAt;
}
