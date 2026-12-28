# College Management System

A standalone Java 17 console application for managing students, fees, marks and staff payroll. It runs in Windows CMD, PowerShell or any terminal with a JDK installed. Records are stored in local UTF-8 text files.

## Features

- **Admin** — add, edit, delete and search students; assess and collect fees; search transactions and view dues; enter marks and find backlogs; manage staff and process salary receipts.
- **Student** — sign in, view personal details, marks, payment history and dues, and change password.
- **Staff** — sign in, view personal details, salary history and individual receipts.
- **Storage** — linked lists in memory, validated inputs, explicit saves, and a recoverable file journal.

## Requirements

- JDK 17 or later
- A terminal

## Run locally

Open CMD in the project directory and run

```cmd
javac CollegeManagementSystem.java
java CollegeManagementSystem
```

The program reads and writes the `data` directory. To keep a separate set of records, use

```cmd
java CollegeManagementSystem my-data
```

A new directory starts with the default administrator account. Select **Save changes** from the dashboard to persist edits.

## Demo accounts

| Role | ID | Password |
| --- | --- | --- |
| Admin | admin | admin123 |
| Student | S101 or S102 | student123 |
| Staff | E101 or E102 | staff123 |

All bundled records are fictional. Passwords are stored as readable text for this academic demonstration. Do not use real personal information or production credentials.

## Example session

```text
========== College Management System ==========
1. Admin login
2. Student login
3. Staff login
4. Exit
Choice: 1
Admin ID: admin
Password: admin123
Login successful.
```

## Business rules

- Student and staff IDs must be unique. Student contact numbers contain exactly 10 digits.
- Fees are assessed separately for bus, library, laboratory and exam. Payments must be positive and cannot exceed the outstanding category balance.
- Marks range from 0 to 100. Scores below 40 are backlogs. A subject can be entered once per student and semester.
- Monthly payroll uses basic salary, HRA at 20% of basic, TA at 5%, TDS at 10%, and loss of pay based on a 30-day month. Net salary is basic plus HRA and TA minus TDS and loss of pay.
- Records with associated financial or marks history cannot be deleted. Salary receipts are unique per staff member and month.

## Project layout

```text
CollegeManagementSystem.java  Standalone CMD application
src/
  Main.java                   Modular Swing entry point
  model/                      Student, staff, fees, marks and salary records
  repository/                 Text storage and snapshot recovery
  service/                    Business logic and validation
  ui/                         Swing screens
test/
  OperationsTest.java         Modular business-logic tests
  Seed.java                   Fictional data generator
tests/
  ConsoleSmokeTest.java       Standalone console test
data/                         Fictional demonstration records
build.ps1                     Optional modular build and test
run.ps1                       Optional modular Swing launcher
.github/workflows/java.yml    Automated Java checks
```

The standalone CMD program is the primary entry point. The modular Swing implementation is included for reference and can be built separately. Both versions use the same text-file format. Run one version at a time against a data directory.

## Optional modular version

From PowerShell, run

```powershell
.\build.ps1 -Test
.\run.ps1
```

To compile and run the modular version directly in CMD

```cmd
javac -d out -sourcepath src src\Main.java
java -cp out Main
```

The modular tests can also be compiled with `build.ps1 -Test`. The console test instructions below apply to the standalone application.

## Text files

| File | Contents |
| --- | --- |
| studentlist.txt | Student profiles and login details |
| studentfee.txt | Fee assessments and payment transactions |
| MarksDetails.txt | Subject marks by student and semester |
| staff.txt | Staff profiles and login details |
| receipt.txt | Salary receipts |
| validate.txt | Administrator login |
| studentids.txt | Derived student ID list |
| recordcount.txt | Derived counts and latest transaction ID |

The references also call these files `details.txt`, `payments.txt`, `marks_details.txt` and `salinfo.txt`. The application uses the canonical names above. Values are tab-separated with backslash escaping, and monetary amounts are integer cents. A prepared journal is replayed after an interrupted save. Back up the data folder and use one application instance per data folder.

## Run the test

```cmd
javac -d .test-bin CollegeManagementSystem.java tests\ConsoleSmokeTest.java
java -cp .test-bin ConsoleSmokeTest
```

The test uses a temporary data directory and checks login, student creation, payments, marks, payroll, saving and reopening.
