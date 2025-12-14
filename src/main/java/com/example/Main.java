package com.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Scanner;

public class Main{

    public static void main(String[] args) {
        if (isDevMode(args)) {
            DevDatabaseInitializer.start();
        }
        new Main().run();
    }

    public void run() {
        // Resolve DB settings with precedence: System properties -> Environment variables
        String jdbcUrl = resolveConfig("APP_JDBC_URL", "APP_JDBC_URL");
        String dbUser = resolveConfig("APP_DB_USER", "APP_DB_USER");
        String dbPass = resolveConfig("APP_DB_PASS", "APP_DB_PASS");

        if (jdbcUrl == null || dbUser == null || dbPass == null) {
            throw new IllegalStateException(
                    "Missing DB configuration. Provide APP_JDBC_URL, APP_DB_USER, APP_DB_PASS " +
                            "as system properties (-Dkey=value) or environment variables.");
        }

        try (Connection connection = DriverManager.getConnection(jdbcUrl, dbUser, dbPass)) {
            Scanner scanner = new Scanner(System.in);
            
            System.out.print("Username: ");
            String username = scanner.nextLine();
            System.out.print("Password: ");
            String password = scanner.nextLine();
            
            if (!validateLogin(connection, username, password)) {
                System.out.println("Invalid username or password");
                scanner.close();
                return;
            }
            
            boolean running = true;
            while (running) {
                System.out.println("\n=== Menu ===");
                System.out.println("1) List moon missions");
                System.out.println("2) Get a moon mission by mission_id");
                System.out.println("3) Count missions for a given year");
                System.out.println("4) Create an account");
                System.out.println("5) Update an account password");
                System.out.println("6) Delete an account");
                System.out.println("0) Exit");
                System.out.print("Choose an option: ");

                String choice = scanner.nextLine();

                switch (choice) {
                    case "1":
                        listMoonMissions(connection);
                        break;
                    case "2":
                        getMoonMissionById(connection, scanner);
                        break;
                    case "3":
                        countMissionsForYear(connection, scanner);
                        break;
                    case "4":
                        createAccount(connection, scanner);
                        break;
                    case "5":
                        updateAccountPassword(connection, scanner);
                        break;
                    case "6":
                        deleteAccount(connection, scanner);
                        break;
                    case "0":
                        running = false;
                        System.out.println("Exiting...");
                        break;
                    default:
                        System.out.println("Invalid choice. Try again.");
                }
            }

            scanner.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }



    private boolean validateLogin(Connection connection, String username, String password) throws SQLException {
        String sql = "SELECT 1 FROM account WHERE name = ? AND password = ?";
        try (var stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            try (var rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
 
    private void listMoonMissions(Connection connection) throws SQLException {
        String sql = "SELECT spacecraft FROM moon_mission";
        try (var stmt = connection.createStatement();
             var rs = stmt.executeQuery(sql)) {
            System.out.println("\n=== Moon Missions ===");
            while (rs.next()) {
                System.out.println("- " + rs.getString("spacecraft"));
            }
        }
    }

    private void getMoonMissionById(Connection connection, Scanner scanner) throws SQLException {
        System.out.print("Enter mission_id: ");
        long missionId = Long.parseLong(scanner.nextLine());
        
        String sql = "SELECT mission_id, spacecraft, YEAR(launch_date) as launch_year FROM moon_mission WHERE mission_id = ?";
        try (var stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, missionId);
            try (var rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("\n=== Mission Details ===");
                    System.out.println("Mission ID: " + rs.getLong("mission_id"));
                    System.out.println("Spacecraft: " + rs.getString("spacecraft"));
                    System.out.println("Launch Year: " + rs.getInt("launch_year"));
                } else {
                    System.out.println("Mission not found.");
                }
            }
        }
    }

    private void countMissionsForYear(Connection connection, Scanner scanner) throws SQLException {
        System.out.print("Enter year: ");
        int year = Integer.parseInt(scanner.nextLine());
        
        String sql = "SELECT COUNT(*) as count FROM moon_mission WHERE YEAR(launch_date) = ?";
        try (var stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, year);
            try (var rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int count = rs.getInt("count");
                    System.out.println("Number of missions in " + year + ": " + count + " missions");
                }
            }
        }
    }

    private void createAccount(Connection connection, Scanner scanner) throws SQLException {
        System.out.print("Enter first name: ");
        String firstName = scanner.nextLine();
        System.out.print("Enter last name: ");
        String lastName = scanner.nextLine();
        System.out.print("Enter SSN: ");
        String ssn = scanner.nextLine();
        System.out.print("Enter password: ");
        String password = scanner.nextLine();
        
        String name = firstName.substring(0, Math.min(3, firstName.length())) +
                      lastName.substring(0, Math.min(3, lastName.length()));
        
        String sql = "INSERT INTO account(name, first_name, last_name, ssn, password) VALUES (?, ?, ?, ?, ?)";
        try (var stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, name);
            stmt.setString(2, firstName);
            stmt.setString(3, lastName);
            stmt.setString(4, ssn);
            stmt.setString(5, password);
            stmt.executeUpdate();
            System.out.println("Account created successfully");
        }
    }

    private void updateAccountPassword(Connection connection, Scanner scanner) throws SQLException {
        System.out.print("Enter user_id: ");
        long userId = Long.parseLong(scanner.nextLine());
        System.out.print("Enter new password: ");
        String newPassword = scanner.nextLine();
        
        String sql = "UPDATE account SET password = ? WHERE user_id = ?";
        try (var stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, newPassword);
            stmt.setLong(2, userId);
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Password updated successfully");
            } else {
                System.out.println("User not found.");
            }
        }
    }

    private void deleteAccount(Connection connection, Scanner scanner) throws SQLException {
        System.out.print("Enter user_id: ");
        long userId = Long.parseLong(scanner.nextLine());
        
        String sql = "DELETE FROM account WHERE user_id = ?";
        try (var stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Account deleted successfully");
            } else {
                System.out.println("User not found.");
            }
        }
    }

    /**
     * Determines if the application is running in development mode based on system properties,
     * environment variables, or command-line arguments.
     *
     * @param args an array of command-line arguments
     * @return {@code true} if the application is in development mode; {@code false} otherwise
     */
    private static boolean isDevMode(String[] args) {
        if (Boolean.getBoolean("devMode"))  //Add VM option -DdevMode=true
            return true;
        if ("true".equalsIgnoreCase(System.getenv("DEV_MODE")))  //Environment variable DEV_MODE=true
            return true;
        return Arrays.asList(args).contains("--dev"); //Argument --dev
    }

    /**
     * Reads configuration with precedence: Java system property first, then environment variable.
     * Returns trimmed value or null if neither source provides a non-empty value.
     */
    private static String resolveConfig(String propertyKey, String envKey) {
        String v = System.getProperty(propertyKey);
        if (v == null || v.trim().isEmpty()) {
            v = System.getenv(envKey);
        }
        return (v == null || v.trim().isEmpty()) ? null : v.trim();
    }
}
