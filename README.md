# Hospital Management System

A JavaFX + MySQL hospital portal with synchronized multi-role workflows.

## Core capabilities

- Role-based access for `ADMIN`, `RECEPTIONIST`, `DOCTOR`, `NURSE`, `LAB_TECHNICIAN`, `PHARMACIST`, and `BILLING_OFFICER`
- Full patient journey orchestration: triage -> consultation -> lab -> pharmacy -> billing -> discharge
- Real-time operational queue with claim/start/complete actions per role
- Clinical + operational tables for visits, care tasks, lab orders, prescriptions, invoices, and payments

## Requirements

- Java 11+
- JavaFX SDK
- MySQL Server
- MySQL Connector/J

## Setup

1. Run `database/schema.sql` in MySQL (creates all tables, view, and seed data)
2. Update credentials in `src/config/DatabaseConfig.java`
3. Add JavaFX and MySQL Connector/J to your classpath
4. Run `app.Main`

## Seed users

All seed users use password: `admin123`

- Admin: `admin`
- Reception: `reception`
- Doctors: `doctor1`, `doctor2`
- Nurse: `nurse1`
- Lab Technician: `labtech1`
- Pharmacist: `pharma1`
- Billing Officer: `billing1`

## Workflow synchronization

When a receptionist schedules an appointment, the system automatically initializes a visit and triage task. Completing a task automatically creates the next role's task and updates visit/appointment state.
