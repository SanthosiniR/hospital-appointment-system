package com.hospital.appointment.model;

import jakarta.persistence.*;

/** A doctor is a User (for login) plus a department. */
@Entity
@Table(name = "doctors")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    // false = doctor is not available (on leave). Hidden from patients, cannot be booked.
    @Column(columnDefinition = "boolean default true")
    private Boolean active = true;

    public Doctor() {}

    public Doctor(User user, Department department) {
        this.user = user;
        this.department = department;
        this.active = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    // Old rows without a value count as available
    public boolean isActive() { return active == null || active; }
    public void setActive(boolean active) { this.active = active; }
}
