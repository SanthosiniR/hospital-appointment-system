package com.hospital.appointment.config;

import com.hospital.appointment.model.Department;
import com.hospital.appointment.model.Doctor;
import com.hospital.appointment.model.User;
import com.hospital.appointment.repository.DepartmentRepository;
import com.hospital.appointment.repository.DoctorRepository;
import com.hospital.appointment.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/** Runs when the app starts: creates the first admin and (optionally) sample data. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final BCryptPasswordEncoder encoder;

    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean seedSampleData;

    public DataSeeder(UserRepository userRepository, DepartmentRepository departmentRepository,
                      DoctorRepository doctorRepository, BCryptPasswordEncoder encoder,
                      @Value("${app.admin.name:Admin}") String adminName,
                      @Value("${app.admin.email:}") String adminEmail,
                      @Value("${app.admin.password:}") String adminPassword,
                      @Value("${app.seed.sample-data:true}") boolean seedSampleData) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.encoder = encoder;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.seedSampleData = seedSampleData;
    }

    @Override
    public void run(String... args) {
        createFirstAdmin();

        if (seedSampleData && departmentRepository.count() == 0) {
            Department general = departmentRepository.save(new Department("General Medicine"));
            Department cardiology = departmentRepository.save(new Department("Cardiology"));
            Department pediatrics = departmentRepository.save(new Department("Pediatrics"));
            Department orthopedics = departmentRepository.save(new Department("Orthopedics"));

            addDoctor("Dr. Priya Sharma", "doctor1@hospital.com", general);
            addDoctor("Dr. Arun Kumar", "doctor2@hospital.com", cardiology);
            addDoctor("Dr. Meena Iyer", "doctor3@hospital.com", pediatrics);
            addDoctor("Dr. Karthik Raj", "doctor4@hospital.com", orthopedics);
            System.out.println("Sample departments and doctors added (sample doctor password: doctor123).");
        }
    }

    // There is no built-in admin password. The first admin comes from environment variables.
    private void createFirstAdmin() {
        if (userRepository.existsByRole("ADMIN")) {
            return; // an admin already exists
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            System.out.println("WARNING: No admin exists yet. Stop the app and start it again with "
                    + "ADMIN_EMAIL and ADMIN_PASSWORD set (see README).");
            return;
        }
        if (adminPassword.length() < 8) {
            System.out.println("WARNING: ADMIN_PASSWORD must be at least 8 characters. Admin was not created.");
            return;
        }
        userRepository.save(new User(adminName, adminEmail.trim().toLowerCase(), encoder.encode(adminPassword), "ADMIN"));
        System.out.println("Admin account created for " + adminEmail.trim().toLowerCase());
    }

    private void addDoctor(String name, String email, Department department) {
        User user = userRepository.save(new User(name, email, encoder.encode("doctor123"), "DOCTOR"));
        doctorRepository.save(new Doctor(user, department));
    }
}
