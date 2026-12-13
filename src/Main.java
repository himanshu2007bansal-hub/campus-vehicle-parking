import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.TreeMap;

public class Main {
    private static final Scanner INPUT = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        try {
            ParkingManager manager = new ParkingManager();
            System.out.println("==============================================");
            System.out.println("       SMART CAMPUS PARKING SYSTEM");
            System.out.println("==============================================");
            if (login()) {
                runMenu(manager);
            }
        } catch (IOException e) {
            System.out.println("Could not load parking data: " + e.getMessage());
        }
        System.out.println("Goodbye!");
    }

    private static boolean login() {
        System.out.println("Admin login (default: admin / admin123)");
        for (int attempt = 1; attempt <= 3; attempt++) {
            String username = prompt("Username: ");
            String password = prompt("Password: ");
            if (username == null || password == null) {
                return false;
            }
            if ("admin".equals(username.trim()) && "admin123".equals(password)) {
                System.out.println("\nLogin successful.\n");
                return true;
            }
            System.out.println("Incorrect username or password. Attempts remaining: " +
                    (3 - attempt));
        }
        return false;
    }

    private static void runMenu(ParkingManager manager) {
        while (true) {
            System.out.println("\n--------------- MAIN MENU ----------------");
            System.out.println("1. Show available parking slots");
            System.out.println("2. Register and park a vehicle");
            System.out.println("3. Find a parked vehicle");
            System.out.println("4. Checkout a vehicle");
            System.out.println("5. Show active parked vehicles");
            System.out.println("6. Show occupancy report");
            System.out.println("7. Show parking history");
            System.out.println("8. Add a parking slot");
            System.out.println("9. Exit");
            System.out.println("------------------------------------------");
            String choice = prompt("Choose an option: ");
            if (choice == null) {
                return;
            }

            try {
                switch (choice.trim()) {
                    case "1":
                        showAvailableSlots(manager);
                        break;
                    case "2":
                        parkVehicle(manager);
                        break;
                    case "3":
                        findVehicle(manager);
                        break;
                    case "4":
                        checkoutVehicle(manager);
                        break;
                    case "5":
                        showActiveVehicles(manager);
                        break;
                    case "6":
                        showOccupancyReport(manager);
                        break;
                    case "7":
                        showHistory(manager);
                        break;
                    case "8":
                        addSlot(manager);
                        break;
                    case "9":
                        return;
                    default:
                        System.out.println("Invalid option. Choose a number from 1 to 9.");
                }
            } catch (IOException | IllegalArgumentException | IllegalStateException e) {
                System.out.println("Operation failed: " + e.getMessage());
            }
        }
    }

    private static void showAvailableSlots(ParkingManager manager) {
        List<ParkingSlot> slots = manager.getSlots();
        int available = 0;
        System.out.printf("%-18s %-12s %-12s%n", "LOCATION", "SLOT", "VEHICLE TYPE");
        System.out.println("--------------------------------------------");
        for (ParkingSlot slot : slots) {
            if (!slot.isOccupied()) {
                System.out.printf("%-18s %-12s %-12s%n", slot.getLocation(),
                        slot.getSlotNumber(), slot.getVehicleType());
                available++;
            }
        }
        if (available == 0) {
            System.out.println("No available parking slots.");
        } else {
            System.out.println("Available slots: " + available);
        }
    }

    private static void parkVehicle(ParkingManager manager) throws IOException {
        String registration = prompt("Vehicle registration number: ");
        String owner = prompt("Owner name: ");
        if (registration == null || owner == null) {
            return;
        }
        String type = readChoice("Vehicle type (BIKE/CAR/TRUCK): ",
                new String[]{"BIKE", "CAR", "TRUCK"});
        String category = readChoice("Campus role (STUDENT/STAFF): ",
                new String[]{"STUDENT", "STAFF"});
        String location = prompt("Parking location: ");
        if (type == null || category == null || location == null) {
            return;
        }

        ParkingRecord record = manager.registerAndPark(registration, owner, type, category, location);
        System.out.println("Vehicle parked successfully.");
        System.out.println("Location: " + record.getLocation() +
                " | Slot: " + record.getSlotNumber() +
                " | Entry time: " + formatTime(record.getEntryTime()));
    }

    private static void findVehicle(ParkingManager manager) {
        String registration = prompt("Vehicle registration number: ");
        if (registration == null) {
            return;
        }
        ParkingRecord record = manager.findActiveVehicle(registration);
        if (record == null) {
            System.out.println("No active parking found for that vehicle.");
            return;
        }
        System.out.println("Vehicle: " + record.getRegistrationNo());
        System.out.println("Owner: " + record.getOwnerName() + " (" + record.getCategory() + ")");
        System.out.println("Type: " + record.getVehicleType());
        System.out.println("Location: " + record.getLocation());
        System.out.println("Slot: " + record.getSlotNumber());
        System.out.println("Entry time: " + formatTime(record.getEntryTime()));
    }

    private static void checkoutVehicle(ParkingManager manager) throws IOException {
        String registration = prompt("Vehicle registration number: ");
        if (registration == null) {
            return;
        }
        ParkingRecord record = manager.checkOut(registration);
        long minutes = Duration.between(record.getEntryTime(), record.getExitTime()).toMinutes();
        long days = minutes / (24 * 60);
        long hours = (minutes % (24 * 60)) / 60;
        long remainingMinutes = minutes % 60;
        System.out.println("Checkout successful. Slot " + record.getSlotNumber() +
                " at " + record.getLocation() + " is now free.");
        System.out.println("Parking duration: " + days + " day(s), " + hours +
                " hour(s), " + remainingMinutes + " minute(s).");
    }

    private static void showActiveVehicles(ParkingManager manager) {
        List<ParkingRecord> records = manager.getActiveRecords();
        System.out.printf("%-16s %-18s %-8s %-10s %-16s %-8s %-16s%n",
                "REGISTRATION", "OWNER", "TYPE", "ROLE", "LOCATION", "SLOT", "ENTRY TIME");
        System.out.println("---------------------------------------------------------------------------------------------");
        if (records.isEmpty()) {
            System.out.println("No vehicles are currently parked.");
            return;
        }
        for (ParkingRecord record : records) {
            System.out.printf("%-16s %-18s %-8s %-10s %-16s %-8s %-16s%n",
                    record.getRegistrationNo(), record.getOwnerName(), record.getVehicleType(),
                    record.getCategory(), record.getLocation(), record.getSlotNumber(),
                    formatTime(record.getEntryTime()));
        }
    }

    private static void showOccupancyReport(ParkingManager manager) {
        Map<String, Map<String, int[]>> report = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int total = 0;
        int occupied = 0;
        for (ParkingSlot slot : manager.getSlots()) {
            Map<String, int[]> byType = report.computeIfAbsent(slot.getLocation(),
                    ignored -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER));
            int[] counts = byType.computeIfAbsent(slot.getVehicleType(), ignored -> new int[3]);
            counts[0]++;
            if (slot.isOccupied()) {
                counts[2]++;
                occupied++;
            } else {
                counts[1]++;
            }
            total++;
        }
        System.out.printf("%-18s %-12s %8s %8s %8s%n",
                "LOCATION", "TYPE", "TOTAL", "FREE", "USED");
        System.out.println("----------------------------------------------------------");
        for (Map.Entry<String, Map<String, int[]>> location : report.entrySet()) {
            for (Map.Entry<String, int[]> type : location.getValue().entrySet()) {
                int[] counts = type.getValue();
                System.out.printf("%-18s %-12s %8d %8d %8d%n",
                        location.getKey(), type.getKey(), counts[0], counts[1], counts[2]);
            }
        }
        System.out.println("TOTAL SLOTS: " + total + " | FREE: " +
                (total - occupied) + " | USED: " + occupied);
    }

    private static void showHistory(ParkingManager manager) {
        List<ParkingRecord> records = manager.getHistory();
        System.out.printf("%-16s %-16s %-8s %-16s %-8s %-16s %-16s%n",
                "REGISTRATION", "OWNER", "TYPE", "LOCATION", "SLOT", "ENTRY", "EXIT");
        System.out.println("--------------------------------------------------------------------------------------");
        if (records.isEmpty()) {
            System.out.println("No parking history found.");
            return;
        }
        for (ParkingRecord record : records) {
            System.out.printf("%-16s %-16s %-8s %-16s %-8s %-16s %-16s%n",
                    record.getRegistrationNo(), record.getOwnerName(), record.getVehicleType(),
                    record.getLocation(), record.getSlotNumber(), formatTime(record.getEntryTime()),
                    formatTime(record.getExitTime()));
        }
    }

    private static void addSlot(ParkingManager manager) throws IOException {
        String location = prompt("New slot location: ");
        String number = prompt("Slot number: ");
        if (location == null || number == null) {
            return;
        }
        String type = readChoice("Vehicle type (BIKE/CAR/TRUCK): ",
                new String[]{"BIKE", "CAR", "TRUCK"});
        if (type == null) {
            return;
        }
        manager.addSlot(location, number, type);
        System.out.println("Parking slot added successfully.");
    }

    private static String readChoice(String message, String[] choices) {
        while (true) {
            String value = prompt(message);
            if (value == null) {
                return null;
            }
            for (String choice : choices) {
                if (choice.equalsIgnoreCase(value.trim())) {
                    return choice;
                }
            }
            System.out.println("Please enter one of: " + String.join(", ", choices) + ".");
        }
    }

    private static String prompt(String message) {
        System.out.print(message);
        if (!INPUT.hasNextLine()) {
            return null;
        }
        return INPUT.nextLine();
    }

    private static String formatTime(LocalDateTime time) {
        return time == null ? "-" : DATE_FORMAT.format(time);
    }
}
