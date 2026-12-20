# Hospital Appointment Booking System

A full-stack web application where patients book appointments with doctors, doctors manage their schedule, and an admin runs the hospital's departments and doctors.

## Screenshots

| Login | Book an appointment |
|-------|---------------------|
| ![Login](screenshots/login.png) | ![Book](screenshots/book.png) |

| My appointments | Admin dashboard |
|-----------------|-----------------|
| ![Appointments](screenshots/appointments.png) | ![Admin](screenshots/admin.png) |

## Tech stack

- **Backend:** Java 17, Spring Boot, Spring Data JPA (Hibernate), REST APIs, JWT authentication, BCrypt password hashing
- **Database:** MySQL / MariaDB
- **Frontend:** React (Vite), React Router, plain CSS

## Features

**Patient**
- Register (name, email, phone) and log in
- Find doctors by department and see only available doctors
- Pick a date and a free time slot, add a reason for the visit, and book
- Reschedule or cancel (up to 2 hours before the appointment)
- Upcoming and History tabs

**Doctor**
- See own appointments with the patient's phone and reason for the visit
- Mark an appointment completed once it has started, or cancel it before it starts

**Admin**
- Dashboard: available doctors, patients, upcoming and today's appointments
- Add departments and doctors
- Mark a doctor available / not available (for example on leave) or delete a doctor
- See all appointments

**Everyone:** change own password

**Booking rules**
- Role-based access: every API checks the user's role
- Double booking is blocked, and one patient cannot book two appointments at the same time
- Booking is allowed from today up to 7 days ahead, and past time slots cannot be booked
- Finished, cancelled and past appointments move to History (they stay in the database)
- A doctor with appointment records cannot be deleted, only marked not available

---

## How to run it

### 1. Requirements

- Java 17 or newer, Maven
- Node.js 18 or newer, npm
- MySQL or MariaDB running on port 3306

Arch Linux: `sudo pacman -S jdk17-openjdk maven nodejs npm mariadb`
Other systems: install the same tools with your package manager or installer.

### 2. Create the database and a user (once)

```bash
sudo mariadb -e "CREATE DATABASE IF NOT EXISTS hospital_db; CREATE USER IF NOT EXISTS 'hospital'@'localhost' IDENTIFIED BY 'hospital123'; GRANT ALL PRIVILEGES ON hospital_db.* TO 'hospital'@'localhost'; FLUSH PRIVILEGES;"
```

The tables are created automatically. The database user and password are set in
`backend/src/main/resources/application.properties`.

### 3. Start the backend

There is no built-in admin password. On the first run, choose an admin email and a password
(8 or more characters) with two environment variables:

```bash
cd backend
env ADMIN_EMAIL=you@example.com ADMIN_PASSWORD='YourStrongPassword' mvn spring-boot:run
```

After the admin exists, start it normally with `mvn spring-boot:run`.
It is ready when you see `Started HospitalApplication` (API on http://localhost:8080).

### 4. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

### 5. Logins

| Role | Email | Password |
|------|-------|----------|
| Admin | the `ADMIN_EMAIL` you set | the `ADMIN_PASSWORD` you set |
| Doctor (sample) | doctor1@hospital.com | doctor123 |
| Patient | register on the site | your own |

Sample departments and doctors are added on the first run only. Turn this off with
`app.seed.sample-data=false` in `application.properties`.

To start again with an empty database:

```bash
sudo mariadb -e "DROP DATABASE hospital_db; CREATE DATABASE hospital_db;"
```

### Quick test

1. Register a patient, find a doctor, and book a slot.
2. Open My Appointments, then try Reschedule.
3. Log in as `doctor1@hospital.com` and see the appointment with the patient's phone.
4. Log in as the admin, open Manage, and mark a doctor not available.

---

## Project structure

```
backend/src/main/java/com/hospital/appointment/
  model/        User, Department, Doctor, Appointment
  repository/   Spring Data JPA interfaces
  controller/   Auth, Department, Doctor, Appointment, User, Admin APIs
  security/     JwtUtil, AuthInterceptor, Access (role check), Slots (booking rules)
  config/       WebConfig (login check, CORS, BCrypt), DataSeeder
  dto/          request and response shapes
frontend/src/
  pages/        Login, Register, Doctors, Book, Reschedule, Appointments, Admin, Account
  components/   Navbar, SlotPicker
  api.js        one function that calls the backend
  AuthContext.jsx   keeps the logged-in user and token
```

## Database tables

- `users` (id, name, email, password hash, role, phone)
- `departments` (id, name)
- `doctors` (id, user_id, department_id, active)
- `appointments` (id, patient_id, doctor_id, appointment_date, appointment_time, reason, status)

## API list

| Method | URL | Who | What |
|--------|-----|-----|------|
| POST | /api/auth/register | anyone | register a patient |
| POST | /api/auth/login | anyone | login, returns a JWT token |
| PUT | /api/users/me/password | logged in | change own password |
| GET | /api/departments | logged in | list departments |
| POST | /api/departments | admin | add department |
| GET | /api/doctors?departmentId= | logged in | list doctors |
| GET | /api/doctors/{id} | logged in | one doctor |
| GET | /api/doctors/{id}/slots?date= | logged in | free and booked slots |
| POST | /api/doctors | admin | add doctor |
| PUT | /api/doctors/{id}/active?value= | admin | mark available / not available |
| DELETE | /api/doctors/{id} | admin | delete a doctor with no appointments |
| POST | /api/appointments | patient | book |
| GET | /api/appointments/my | logged in | upcoming appointments (admin sees all) |
| GET | /api/appointments/history | logged in | past, cancelled and completed appointments |
| PUT | /api/appointments/{id}/reschedule | patient | change date or time |
| PUT | /api/appointments/{id}/cancel | patient, doctor, admin | cancel (patients: up to 2 hours before) |
| PUT | /api/appointments/{id}/complete | doctor | mark completed (after it starts) |
| GET | /api/admin/stats | admin | dashboard numbers |

## How it works

1. **Login:** the backend checks the password with BCrypt and returns a JWT token.
2. **Every request:** the frontend sends the token in the `Authorization: Bearer ...` header.
3. **Access control:** `AuthInterceptor` reads the token and stores the user id and role.
   `Access.require(...)` in a controller then allows or blocks the action by role.
4. **Booking:** the backend checks the slot is valid, within 7 days, not in the past, and not already
   taken by the doctor or by the same patient, and only then saves it.
5. **Tables:** Hibernate creates them from the model classes (`ddl-auto=update`).

## Security notes

This is a learning project. The database password, JWT secret and sample doctor passwords in this
repository are demo values. Change them before any real use, and never commit real passwords.

## Troubleshooting

- **Cannot reach the server:** the backend is not running.
- **Connection refused / communications link failure:** the database is not running.
- **Access denied for user:** check `spring.datasource.username` and `password` in `application.properties`.
- **Port 8080 or 3306 already in use:** stop the other program, or change `server.port`
  (then also change `BASE_URL` in `frontend/src/api.js`).
- **Wrong Java version:** use Java 17 or newer.

## Ideas for the future

- Automated tests for the booking rules
- Email or SMS reminders
- Docker setup to start everything with one command
