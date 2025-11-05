import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

public class RailwayBookingSystem {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/railway_booking";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "880799@varma"; // Change to your MySQL password
    
    private Connection connection;
    private Scanner scanner;
    
    public RailwayBookingSystem() {
        scanner = new Scanner(System.in);
        initializeDatabaseConnection();
    }
    
    private void initializeDatabaseConnection() {
        try {
            // Load MySQL JDBC driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // Establish connection
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("Database connection established successfully!");
            
            // Check if tables exist, create them if not
            checkAndCreateTables();
            
        } catch (ClassNotFoundException e) {
            System.out.println("MySQL JDBC Driver not found. Please make sure you have the MySQL connector JAR in your classpath.");
            System.out.println("You can download it from: https://dev.mysql.com/downloads/connector/j/");
            System.exit(1);
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
            System.out.println("Please make sure:");
            System.out.println("1. MySQL server is running");
            System.out.println("2. Database 'railway_booking' exists");
            System.out.println("3. Username and password are correct");
            System.exit(1);
        }
    }
    
    private void checkAndCreateTables() {
        try {
            // Check if stations table exists
            DatabaseMetaData dbm = connection.getMetaData();
            ResultSet tables = dbm.getTables(null, null, "station", null);
            
            if (!tables.next()) {
                // Tables don't exist, create them
                createDatabaseSchema();
                insertSampleData();
                System.out.println("Database tables created and sample data inserted.");
            }
            tables.close();
        } catch (SQLException e) {
            System.out.println("Error checking database tables: " + e.getMessage());
        }
    }
    
    private void createDatabaseSchema() {
        try {
            Statement stmt = connection.createStatement();
            
            // Create stations table
            stmt.executeUpdate("CREATE TABLE station (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "code VARCHAR(10) UNIQUE NOT NULL, " +
                "name VARCHAR(100) NOT NULL)");
            
            // Create trains table
            stmt.executeUpdate("CREATE TABLE train (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "number VARCHAR(20) UNIQUE NOT NULL, " +
                "name VARCHAR(100) NOT NULL, " +
                "total_coaches INT DEFAULT 10)");
            
            // Create train stops table
            stmt.executeUpdate("CREATE TABLE train_stop (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "train_id INT NOT NULL, " +
                "station_id INT NOT NULL, " +
                "arr_time TIME, " +
                "dep_time TIME, " +
                "day_offset INT DEFAULT 0, " +
                "sequence_number INT NOT NULL, " +
                "fare_from_origin DECIMAL(10, 2) NOT NULL, " +
                "FOREIGN KEY (train_id) REFERENCES train(id), " +
                "FOREIGN KEY (station_id) REFERENCES station(id))");
            
            // Create coaches table
            stmt.executeUpdate("CREATE TABLE coach (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "train_id INT NOT NULL, " +
                "code VARCHAR(10) NOT NULL, " +
                "total_berths INT NOT NULL, " +
                "FOREIGN KEY (train_id) REFERENCES train(id))");
            
            // Create users table
            stmt.executeUpdate("CREATE TABLE user (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "name VARCHAR(100) NOT NULL, " +
                "email VARCHAR(100) UNIQUE NOT NULL, " +
                "phone VARCHAR(15))");
            
            // Create tickets table
            stmt.executeUpdate("CREATE TABLE ticket (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "pnr VARCHAR(15) UNIQUE NOT NULL, " +
                "train_id INT NOT NULL, " +
                "user_id INT NOT NULL, " +
                "from_station_id INT NOT NULL, " +
                "to_station_id INT NOT NULL, " +
                "travel_date DATE NOT NULL, " +
                "booking_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "total_fare DECIMAL(10, 2) NOT NULL, " +
                "status ENUM('CONFIRMED', 'WAITING', 'CANCELLED') DEFAULT 'CONFIRMED', " +
                "FOREIGN KEY (train_id) REFERENCES train(id), " +
                "FOREIGN KEY (user_id) REFERENCES user(id), " +
                "FOREIGN KEY (from_station_id) REFERENCES station(id), " +
                "FOREIGN KEY (to_station_id) REFERENCES station(id))");
            
            // Create booked berths table
            stmt.executeUpdate("CREATE TABLE ticket_berth (" +
                "id INT PRIMARY KEY AUTO_INCREMENT, " +
                "ticket_id INT NOT NULL, " +
                "coach_id INT NOT NULL, " +
                "berth_number INT NOT NULL, " +
                "FOREIGN KEY (ticket_id) REFERENCES ticket(id), " +
                "FOREIGN KEY (coach_id) REFERENCES coach(id))");
            
            stmt.close();
        } catch (SQLException e) {
            System.out.println("Error creating database tables: " + e.getMessage());
        }
    }
    
    private void insertSampleData() {
        try {
            Statement stmt = connection.createStatement();
            
            // Insert sample stations
            stmt.executeUpdate("INSERT INTO station (code, name) VALUES " +
                "('NDLS', 'New Delhi'), " +
                "('MUM', 'Mumbai Central'), " +
                "('CHE', 'Chennai Central'), " +
                "('BNG', 'Bangalore City'), " +
                "('HYD', 'Hyderabad Deccan')");
            
            // Insert sample trains
            stmt.executeUpdate("INSERT INTO train (number, name, total_coaches) VALUES " +
                "('12301', 'Rajdhani Express', 20), " +
                "('12302', 'Shatabdi Express', 15), " +
                "('12303', 'Duronto Express', 18)");
            
            // Insert sample coaches
            stmt.executeUpdate("INSERT INTO coach (train_id, code, total_berths) VALUES " +
                "(1, 'A1', 48), (1, 'A2', 48), (1, 'A3', 48), " +
                "(2, 'B1', 52), (2, 'B2', 52), " +
                "(3, 'C1', 64), (3, 'C2', 64), (3, 'C3', 64)");
            
            // Insert sample train stops
            stmt.executeUpdate("INSERT INTO train_stop (train_id, station_id, arr_time, dep_time, sequence_number, fare_from_origin) VALUES " +
                // Rajdhani Express stops
                "(1, 1, NULL, '16:00:00', 1, 0.00), " +
                "(1, 2, '08:00:00', NULL, 2, 2500.00), " +
                // Shatabdi Express stops
                "(2, 1, NULL, '06:00:00', 1, 0.00), " +
                "(2, 3, '20:00:00', NULL, 2, 1800.00), " +
                // Duronto Express stops
                "(3, 2, NULL, '12:00:00', 1, 0.00), " +
                "(3, 4, '06:00:00', '06:10:00', 2, 1200.00), " +
                "(3, 5, '12:00:00', NULL, 3, 2000.00)");
            
            stmt.close();
        } catch (SQLException e) {
            System.out.println("Error inserting sample data: " + e.getMessage());
        }
    }
    
    public static void main(String[] args) {
        RailwayBookingSystem system = new RailwayBookingSystem();
        system.showMainMenu();
    }
    
    public void showMainMenu() {
        while (true) {
            System.out.println("\n===== RAILWAY TICKET BOOKING SYSTEM =====");
            System.out.println("1. Search Trains");
            System.out.println("2. Book Ticket");
            System.out.println("3. Cancel Ticket");
            System.out.println("4. View PNR Status");
            System.out.println("5. Exit");
            System.out.print("Please enter your choice: ");
            
            int choice = getIntInput();
            
            switch (choice) {
                case 1:
                    searchTrains();
                    break;
                case 2:
                    bookTicket();
                    break;
                case 3:
                    cancelTicket();
                    break;
                case 4:
                    viewPNRStatus();
                    break;
                case 5:
                    System.out.println("Thank you for using Railway Booking System!");
                    try {
                        if (connection != null) connection.close();
                    } catch (SQLException e) {
                        System.out.println("Error closing connection: " + e.getMessage());
                    }
                    System.exit(0);
                default:
                    System.out.println("Invalid choice! Please try again.");
            }
        }
    }
    
    private void searchTrains() {
        System.out.println("\n===== SEARCH TRAINS =====");
        System.out.print("Enter source station code: ");
        String sourceCode = scanner.nextLine().toUpperCase();
        
        System.out.print("Enter destination station code: ");
        String destCode = scanner.nextLine().toUpperCase();
        
        System.out.print("Enter travel date (YYYY-MM-DD): ");
        String dateStr = scanner.nextLine();
        
        try {
            LocalDate travelDate = LocalDate.parse(dateStr);
            
            // Get station IDs
            int sourceId = getStationId(sourceCode);
            int destId = getStationId(destCode);
            
            if (sourceId == -1 || destId == -1) {
                System.out.println("Invalid station code(s). Please try again.");
                return;
            }
            
            // Search for available trains
            String query = "SELECT t.id, t.number, t.name, " +
                           "ts1.dep_time as dep_time, ts2.arr_time as arr_time, " +
                           "(ts2.fare_from_origin - ts1.fare_from_origin) as fare " +
                           "FROM train t " +
                           "JOIN train_stop ts1 ON t.id = ts1.train_id AND ts1.station_id = ? " +
                           "JOIN train_stop ts2 ON t.id = ts2.train_id AND ts2.station_id = ? " +
                           "WHERE ts1.sequence_number < ts2.sequence_number " +
                           "ORDER BY ts1.dep_time";
            
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setInt(1, sourceId);
            stmt.setInt(2, destId);
            
            ResultSet rs = stmt.executeQuery();
            
            System.out.println("\nAvailable Trains:");
            System.out.println("==================================================================================");
            System.out.printf("%-5s %-10s %-20s %-10s %-10s %-10s%n", 
                             "S.No", "Train No", "Train Name", "Departure", "Arrival", "Fare");
            System.out.println("==================================================================================");
            
            int count = 1;
            while (rs.next()) {
                String trainNo = rs.getString("number");
                String trainName = rs.getString("name");
                Time depTime = rs.getTime("dep_time");
                Time arrTime = rs.getTime("arr_time");
                double fare = rs.getDouble("fare");
                
                System.out.printf("%-5d %-10s %-20s %-10s %-10s ₹%-10.2f%n", 
                                 count++, trainNo, trainName, depTime, arrTime, fare);
            }
            
            if (count == 1) {
                System.out.println("No trains found for the given route.");
            }
            
            System.out.println("==================================================================================");
            
            rs.close();
            stmt.close();
            
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format. Please use YYYY-MM-DD format.");
        } catch (Exception e) {
            System.out.println("Error searching trains: " + e.getMessage());
        }
    }
    
    private void bookTicket() {
        System.out.println("\n===== BOOK TICKET =====");
        
        try {
            // Get user details
            System.out.print("Enter your name: ");
            String name = scanner.nextLine();
            
            System.out.print("Enter your email: ");
            String email = scanner.nextLine();
            
            System.out.print("Enter your phone number: ");
            String phone = scanner.nextLine();
            
            // Check if user exists, otherwise create new user
            int userId = getOrCreateUser(name, email, phone);
            if (userId == -1) {
                System.out.println("Error creating user. Please try again.");
                return;
            }
            
            // Get journey details
            System.out.print("Enter source station code: ");
            String sourceCode = scanner.nextLine().toUpperCase();
            
            System.out.print("Enter destination station code: ");
            String destCode = scanner.nextLine().toUpperCase();
            
            System.out.print("Enter travel date (YYYY-MM-DD): ");
            String dateStr = scanner.nextLine();
            
            LocalDate travelDate;
            try {
                travelDate = LocalDate.parse(dateStr);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use YYYY-MM-DD format.");
                return;
            }
            
            System.out.print("Enter train number: ");
            String trainNo = scanner.nextLine();
            
            // Get station and train IDs
            int sourceId = getStationId(sourceCode);
            int destId = getStationId(destCode);
            int trainId = getTrainId(trainNo);
            
            if (sourceId == -1 || destId == -1 || trainId == -1) {
                System.out.println("Invalid station code(s) or train number. Please try again.");
                return;
            }
            
            // Calculate fare
            double fare = calculateFare(trainId, sourceId, destId);
            if (fare == -1) {
                System.out.println("Error calculating fare. Please try again.");
                return;
            }
            
            // Generate PNR
            String pnr = generatePNR();
            
            // Book the ticket
            String insertTicket = "INSERT INTO ticket (pnr, train_id, user_id, from_station_id, " +
                                 "to_station_id, travel_date, total_fare, status) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, ?, 'CONFIRMED')";
            
            PreparedStatement stmt = connection.prepareStatement(insertTicket, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, pnr);
            stmt.setInt(2, trainId);
            stmt.setInt(3, userId);
            stmt.setInt(4, sourceId);
            stmt.setInt(5, destId);
            stmt.setDate(6, java.sql.Date.valueOf(travelDate));
            stmt.setDouble(7, fare);
            
            int rowsAffected = stmt.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    int ticketId = rs.getInt(1);
                    
                    // Allocate berth
                    if (allocateBerth(ticketId, trainId)) {
                        System.out.println("Ticket booked successfully!");
                        System.out.println("Your PNR number is: " + pnr);
                        System.out.printf("Total fare: ₹%.2f%n", fare);
                    } else {
                        // If berth allocation failed, cancel the ticket
                        cancelTicketByID(ticketId);
                        System.out.println("Sorry, no berths available. Booking failed.");
                    }
                }
                rs.close();
            } else {
                System.out.println("Ticket booking failed. Please try again.");
            }
            
            stmt.close();
            
        } catch (Exception e) {
            System.out.println("Error booking ticket: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void cancelTicket() {
        System.out.println("\n===== CANCEL TICKET =====");
        System.out.print("Enter PNR number: ");
        String pnr = scanner.nextLine();
        
        try {
            String query = "SELECT id, status, total_fare FROM ticket WHERE pnr = ?";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setString(1, pnr);
            
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                int ticketId = rs.getInt("id");
                String status = rs.getString("status");
                double fare = rs.getDouble("total_fare");
                
                if ("CANCELLED".equals(status)) {
                    System.out.println("This ticket is already cancelled.");
                } else {
                    System.out.printf("Ticket details: PNR %s, Fare: ₹%.2f%n", pnr, fare);
                    System.out.print("Are you sure you want to cancel this ticket? (Y/N): ");
                    String confirmation = scanner.nextLine();
                    
                    if ("Y".equalsIgnoreCase(confirmation)) {
                        if (cancelTicketByID(ticketId)) {
                            double refundAmount = fare * 0.75; // 75% refund
                            System.out.printf("Ticket cancelled successfully. Refund amount: ₹%.2f%n", refundAmount);
                        } else {
                            System.out.println("Failed to cancel ticket. Please try again.");
                        }
                    } else {
                        System.out.println("Cancellation aborted.");
                    }
                }
            } else {
                System.out.println("Invalid PNR number. Please try again.");
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException e) {
            System.out.println("Error cancelling ticket: " + e.getMessage());
        }
    }
    
    private void viewPNRStatus() {
        System.out.println("\n===== VIEW PNR STATUS =====");
        System.out.print("Enter PNR number: ");
        String pnr = scanner.nextLine();
        
        try {
            String query = "SELECT t.pnr, tr.number as train_no, tr.name as train_name, " +
                           "s1.code as from_station, s2.code as to_station, " +
                           "tk.travel_date, tk.booking_date, tk.total_fare, tk.status, " +
                           "u.name as passenger_name " +
                           "FROM ticket tk " +
                           "JOIN train tr ON tk.train_id = tr.id " +
                           "JOIN station s1 ON tk.from_station_id = s1.id " +
                           "JOIN station s2 ON tk.to_station_id = s2.id " +
                           "JOIN user u ON tk.user_id = u.id " +
                           "WHERE tk.pnr = ?";
            
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setString(1, pnr);
            
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                System.out.println("\nTicket Details:");
                System.out.println("==============================================");
                System.out.println("PNR: " + rs.getString("pnr"));
                System.out.println("Passenger: " + rs.getString("passenger_name"));
                System.out.println("Train: " + rs.getString("train_no") + " - " + rs.getString("train_name"));
                System.out.println("From: " + rs.getString("from_station"));
                System.out.println("To: " + rs.getString("to_station"));
                System.out.println("Travel Date: " + rs.getDate("travel_date"));
                System.out.println("Booking Date: " + rs.getTimestamp("booking_date"));
                System.out.println("Fare: ₹" + rs.getDouble("total_fare"));
                System.out.println("Status: " + rs.getString("status"));
                System.out.println("==============================================");
                
                // Show berth details if confirmed
                if ("CONFIRMED".equals(rs.getString("status"))) {
                    showBerthDetails(pnr);
                }
            } else {
                System.out.println("Invalid PNR number. Please try again.");
            }
            
            rs.close();
            stmt.close();
            
        } catch (SQLException e) {
            System.out.println("Error retrieving PNR status: " + e.getMessage());
        }
    }
    
    private int getStationId(String code) throws SQLException {
        String query = "SELECT id FROM station WHERE code = ?";
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setString(1, code);
        
        ResultSet rs = stmt.executeQuery();
        int id = -1;
        if (rs.next()) {
            id = rs.getInt("id");
        }
        
        rs.close();
        stmt.close();
        return id;
    }
    
    private int getTrainId(String number) throws SQLException {
        String query = "SELECT id FROM train WHERE number = ?";
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setString(1, number);
        
        ResultSet rs = stmt.executeQuery();
        int id = -1;
        if (rs.next()) {
            id = rs.getInt("id");
        }
        
        rs.close();
        stmt.close();
        return id;
    }
    
    private int getOrCreateUser(String name, String email, String phone) throws SQLException {
        // Check if user already exists
        String query = "SELECT id FROM user WHERE email = ?";
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setString(1, email);
        
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            int id = rs.getInt("id");
            rs.close();
            stmt.close();
            return id;
        }
        rs.close();
        
        // Create new user
        String insert = "INSERT INTO user (name, email, phone) VALUES (?, ?, ?)";
        stmt = connection.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
        stmt.setString(1, name);
        stmt.setString(2, email);
        stmt.setString(3, phone);
        
        int rowsAffected = stmt.executeUpdate();
        if (rowsAffected > 0) {
            rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                int id = rs.getInt(1);
                rs.close();
                stmt.close();
                return id;
            }
            rs.close();
        }
        
        stmt.close();
        return -1;
    }
    
    private double calculateFare(int trainId, int sourceId, int destId) throws SQLException {
        String query = "SELECT ts1.fare_from_origin as src_fare, ts2.fare_from_origin as dest_fare " +
                       "FROM train_stop ts1 " +
                       "JOIN train_stop ts2 ON ts1.train_id = ts2.train_id " +
                       "WHERE ts1.train_id = ? AND ts1.station_id = ? AND ts2.station_id = ?";
        
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setInt(1, trainId);
        stmt.setInt(2, sourceId);
        stmt.setInt(3, destId);
        
        ResultSet rs = stmt.executeQuery();
        double fare = -1;
        if (rs.next()) {
            double destFare = rs.getDouble("dest_fare");
            double srcFare = rs.getDouble("src_fare");
            fare = destFare - srcFare;
        }
        
        rs.close();
        stmt.close();
        return fare;
    }
    
    private String generatePNR() {
        // Simple PNR generation using current timestamp and random number
        return "PNR" + (System.currentTimeMillis() % 100000);
    }
    
    private boolean allocateBerth(int ticketId, int trainId) throws SQLException {
        // Find available berth
        String query = "SELECT c.id as coach_id, c.total_berths, " +
                       "(c.total_berths - COUNT(tb.id)) as available_berths " +
                       "FROM coach c " +
                       "LEFT JOIN ticket_berth tb ON c.id = tb.coach_id " +
                       "WHERE c.train_id = ? " +
                       "GROUP BY c.id " +
                       "HAVING available_berths > 0 " +
                       "ORDER BY available_berths DESC " +
                       "LIMIT 1";
        
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setInt(1, trainId);
        
        ResultSet rs = stmt.executeQuery();
        
        if (rs.next()) {
            int coachId = rs.getInt("coach_id");
            int totalBerths = rs.getInt("total_berths");
            
            // Find the first available berth number
            int berthNumber = findAvailableBerth(coachId, totalBerths);
            
            if (berthNumber != -1) {
                // Book the berth
                String insert = "INSERT INTO ticket_berth (ticket_id, coach_id, berth_number) VALUES (?, ?, ?)";
                PreparedStatement insertStmt = connection.prepareStatement(insert);
                insertStmt.setInt(1, ticketId);
                insertStmt.setInt(2, coachId);
                insertStmt.setInt(3, berthNumber);
                
                int rowsAffected = insertStmt.executeUpdate();
                insertStmt.close();
                
                return rowsAffected > 0;
            }
        }
        
        rs.close();
        stmt.close();
        return false;
    }
    
    private int findAvailableBerth(int coachId, int totalBerths) throws SQLException {
        // Get all booked berths for this coach
        String query = "SELECT berth_number FROM ticket_berth WHERE coach_id = ?";
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setInt(1, coachId);
        
        ResultSet rs = stmt.executeQuery();
        
        Set<Integer> bookedBerths = new HashSet<>();
        while (rs.next()) {
            bookedBerths.add(rs.getInt("berth_number"));
        }
        
        rs.close();
        stmt.close();
        
        // Find the first available berth
        for (int i = 1; i <= totalBerths; i++) {
            if (!bookedBerths.contains(i)) {
                return i;
            }
        }
        
        return -1;
    }
    
    private boolean cancelTicketByID(int ticketId) throws SQLException {
        // First delete the berth allocation
        String deleteBerth = "DELETE FROM ticket_berth WHERE ticket_id = ?";
        PreparedStatement stmt = connection.prepareStatement(deleteBerth);
        stmt.setInt(1, ticketId);
        stmt.executeUpdate();
        stmt.close();
        
        // Then update the ticket status
        String updateTicket = "UPDATE ticket SET status = 'CANCELLED' WHERE id = ?";
        stmt = connection.prepareStatement(updateTicket);
        stmt.setInt(1, ticketId);
        
        int rowsAffected = stmt.executeUpdate();
        stmt.close();
        
        return rowsAffected > 0;
    }
    
    private void showBerthDetails(String pnr) throws SQLException {
        String query = "SELECT c.code as coach_code, tb.berth_number " +
                       "FROM ticket_berth tb " +
                       "JOIN coach c ON tb.coach_id = c.id " +
                       "JOIN ticket t ON tb.ticket_id = t.id " +
                       "WHERE t.pnr = ?";
        
        PreparedStatement stmt = connection.prepareStatement(query);
        stmt.setString(1, pnr);
        
        ResultSet rs = stmt.executeQuery();
        
        if (rs.next()) {
            System.out.println("Coach: " + rs.getString("coach_code") + 
                               ", Berth: " + rs.getInt("berth_number"));
        }
        
        rs.close();
        stmt.close();
    }
    
    private int getIntInput() {
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.print("Invalid input. Please enter a number: ");
            }
        }
    }
}