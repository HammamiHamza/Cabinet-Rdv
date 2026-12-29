package com.cabinet.rdv.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /** Médecin associé à ce compte (rôle DOCTOR). */
    @ManyToOne(fetch = FetchType.EAGER)
    private Doctor doctor;

    /** Dossier patient associé à ce compte (rôle PATIENT). */
    @OneToOne(fetch = FetchType.EAGER)
    private Patient patient;
}
