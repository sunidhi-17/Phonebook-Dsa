# Futuristic Java Phonebook (DSA)

A standalone, dependency-light (pure Java) Phonebook Management System built to demonstrate core Data Structures and Algorithms (DSA) without relying on heavy backend frameworks like Spring Boot. This project features a custom-built HTTP server in Java and a state-of-the-art, interactive Glassmorphism frontend using vanilla HTML, CSS, and JavaScript.

## Features

- **Custom HTTP Server:** Built entirely from scratch using Java's `com.sun.net.httpserver.HttpServer`.
- **Core Algorithms Implemented Manually:** 
  - **HashMap** for O(1) exact lookups (by ID, Phone, Name).
  - **Merge Sort** for initial alphabetical bulk ordering.
  - **Binary Search** for O(log n) sorted insertions.
- **Strict Data Validation:** Enforces specific formats (+91 phone numbers and @gmail.com email addresses).
- **Futuristic Frontend Dashboard:**
  - Interactive "connected-node" particle background.
  - 3D-tilt holographic contact cards.
  - Smooth DOM entry/exit animations (`slideIn`/`slideOut`).
  - Dynamic visual progress ring for tracking total contacts.
  - Neon glow styling, Aurora gradients, and advanced Glassmorphism CSS techniques.

## Technologies Used

- **Backend:** Java (JDK 11+)
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (ES6+)
- **Dependencies:** Google Gson (for JSON parsing/serialization)

## Directory Structure

```text
phonebook-java/
├── src/
│   ├── Main.java               # Application entry point, starts the HTTP server
│   ├── Phonebook.java          # Core data structures and algorithms (MergeSort, BinarySearch, Maps)
│   └── PhonebookAPI.java       # Custom HTTP request handlers (Routing & Validation)
├── public/                     # Static frontend files served by the custom backend
│   ├── index.html
│   ├── style.css
│   └── app.js
└── lib/                        # External libraries
    └── gson-2.10.1.jar         # Used for parsing HTTP JSON requests/responses
```

## How to Run

1. **Prerequisites:** Make sure you have the Java Development Kit (JDK) installed on your system.
2. **Clone the repository:**
   ```bash
   git clone https://github.com/sunidhi-17/Phonebook-Dsa.git
   cd Phonebook-Dsa
   ```
3. **Compile the Java source code:**
   ```bash
   javac -cp "lib/gson-2.10.1.jar" -d out src/*.java
   ```
   *(Note: On Windows, use a semicolon `;` instead of a colon `:` in the `-cp` string).*

4. **Start the server:**
   ```bash
   java -cp "out:lib/gson-2.10.1.jar" Main
   ```
   *(Note: On Windows, use `java -cp "out;lib/gson-2.10.1.jar" Main`).*

5. **Access the application:**
   Open your web browser and navigate to `http://localhost:3000`.
