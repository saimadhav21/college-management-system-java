# College Management System

A Java 17 console application for student records, fees, marks and staff payroll. The program runs in CMD and stores records in local text files.

## Run in CMD

Install JDK 17 or later and open CMD in the project folder.

```cmd
javac Main.java
java Main
```

The Java compiler finds the imported package sources automatically. Compilation creates generated .class files, which are excluded from Git. To keep the source folders clean, you can instead run `javac -d out Main.java` and `java -cp out Main`. The program reads and writes the `data` folder. Use `java Main my-data` to select a separate data directory.

## Demo accounts

| Role | ID | Password |
| --- | --- | --- |
| Admin | admin | admin123 |
| Student | S101 or S102 | student123 |
| Staff | E101 or E102 | staff123 |

The bundled records are fictional. Passwords are readable in the local text files, so use demonstration data and credentials only.

## Project structure

```text
CollegeManagementSystem/
├── Main.java
├── Admin/
│   ├── AdminFeeManagement.java
│   ├── AdminHomeScreen.java
│   ├── AdminLogin.java
│   ├── AdminMarksManagement.java
│   ├── AdminStaffManagement.java
│   └── AdminStudentManagement.java
├── Student/
│   ├── StudentFeeDetails.java
│   ├── StudentHomeScreen.java
│   ├── StudentLogin.java
│   ├── StudentMarksDetails.java
│   └── StudentProfile.java
├── Staff/
│   ├── SalaryManagement.java
│   ├── StaffDetails.java
│   ├── StaffHomeScreen.java
│   ├── StaffLogin.java
│   └── StaffManagement.java
├── FeeManagement/
│   ├── DisplayDues.java
│   ├── MakePayment.java
│   ├── PaymentRecord.java
│   └── ViewPaymentHistory.java
├── Database/
│   ├── DatabaseConnection.java
│   ├── BaseRepository.java
│   ├── Snapshot.java
│   ├── FeeRepository.java
│   ├── MarksRepository.java
│   ├── StaffRepository.java
│   └── StudentRepository.java
├── Models/
│   ├── Category.java
│   ├── FeeAccount.java
│   ├── Marks.java
│   ├── Payment.java
│   ├── Salary.java
│   ├── Staff.java
│   └── Student.java
├── Utils/
│   ├── Console.java
│   ├── Constants.java
│   ├── FileHandler.java
│   └── Validation.java
├── data/
├── tests/
└── README.md
```

The `Database` package contains text-file repositories and a file connection class. No database server or database library is used. Records are held in linked lists and saved from the dashboard.

## Features

- Admin manages students, fee assessments and payments, marks and backlogs, staff and salary receipts.
- Students view their profile, marks, payments and dues and can change their password.
- Staff view their profile, salary history and individual receipts.
- IDs are unique, contact numbers contain 10 digits, marks range from 0 to 100, and payments cannot exceed the outstanding category balance.
- Marks below 40 are backlogs. Payroll uses HRA of 20% of basic, TA of 5%, TDS of 10%, and loss of pay based on a 30-day month.

## Storage

| File | Purpose |
| --- | --- |
| studentlist.txt | Student profiles and login details |
| studentfee.txt | Fee assessments and transactions |
| MarksDetails.txt | Subject marks |
| staff.txt | Staff profiles and login details |
| receipt.txt | Salary receipts |
| validate.txt | Administrator login |
| studentids.txt | Derived student IDs |
| recordcount.txt | Derived counts and latest transaction ID |

The reference documents also use `details.txt` for students, `payments.txt` for fees, `marks_details.txt` for marks and `salinfo.txt` for salaries. This application uses the canonical names above. Files are UTF-8, tab-separated, with monetary values in cents. An interrupted prepared save is replayed on startup. Use one application instance per data directory and keep backups.

## Tests

```cmd
javac -Xprefer:source -d .test-bin -sourcepath . Main.java tests\ConsoleSmokeTest.java tests\RepositoryTest.java
java -cp .test-bin ConsoleSmokeTest
java -cp .test-bin RepositoryTest
```

Tests use temporary data directories. GitHub Actions compiles and runs them on Java 17.
