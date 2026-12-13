import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FileHandler {
    private final Path directory;
    private final Path vehiclesFile;
    private final Path slotsFile;
    private final Path historyFile;

    public FileHandler(Path directory) throws IOException {
        this.directory = directory;
        this.vehiclesFile = directory.resolve("vehicles.csv");
        this.slotsFile = directory.resolve("slots.csv");
        this.historyFile = directory.resolve("history.csv");
        Files.createDirectories(directory);
    }

    public boolean hasSlotsFile() {
        return Files.exists(slotsFile);
    }

    public List<Vehicle> loadVehicles() throws IOException {
        List<Vehicle> vehicles = new ArrayList<>();
        for (List<String> row : readRows(vehiclesFile)) {
            requireColumns(row, 4, vehiclesFile);
            vehicles.add(new Vehicle(row.get(0), row.get(1), row.get(2), row.get(3)));
        }
        return vehicles;
    }

    public List<ParkingSlot> loadSlots() throws IOException {
        List<ParkingSlot> slots = new ArrayList<>();
        for (List<String> row : readRows(slotsFile)) {
            requireColumns(row, 5, slotsFile);
            slots.add(new ParkingSlot(row.get(0), row.get(1), row.get(2),
                    parseBoolean(row.get(3), slotsFile), row.get(4)));
        }
        return slots;
    }

    public List<ParkingRecord> loadHistory() throws IOException {
        List<ParkingRecord> records = new ArrayList<>();
        for (List<String> row : readRows(historyFile)) {
            requireColumns(row, 8, historyFile);
            records.add(new ParkingRecord(row.get(0), row.get(1), row.get(2), row.get(3),
                    row.get(4), row.get(5), LocalDateTime.parse(row.get(6)),
                    row.get(7).isEmpty() ? null : LocalDateTime.parse(row.get(7))));
        }
        return records;
    }

    public void saveAll(List<Vehicle> vehicles, List<ParkingSlot> slots,
                        List<ParkingRecord> records) throws IOException {
        writeRows(vehiclesFile, vehicleRows(vehicles));
        writeRows(slotsFile, slotRows(slots));
        writeRows(historyFile, historyRows(records));
    }

    private List<List<String>> vehicleRows(List<Vehicle> vehicles) {
        List<List<String>> rows = new ArrayList<>();
        for (Vehicle vehicle : vehicles) {
            rows.add(Arrays.asList(vehicle.getRegistrationNo(), vehicle.getOwnerName(),
                    vehicle.getVehicleType(), vehicle.getCategory()));
        }
        return rows;
    }

    private List<List<String>> slotRows(List<ParkingSlot> slots) {
        List<List<String>> rows = new ArrayList<>();
        for (ParkingSlot slot : slots) {
            rows.add(Arrays.asList(slot.getLocation(), slot.getSlotNumber(), slot.getVehicleType(),
                    Boolean.toString(slot.isOccupied()), slot.getRegistrationNo()));
        }
        return rows;
    }

    private List<List<String>> historyRows(List<ParkingRecord> records) {
        List<List<String>> rows = new ArrayList<>();
        for (ParkingRecord record : records) {
            rows.add(Arrays.asList(record.getRegistrationNo(), record.getOwnerName(),
                    record.getVehicleType(), record.getCategory(), record.getLocation(),
                    record.getSlotNumber(), record.getEntryTime().toString(),
                    record.getExitTime() == null ? "" : record.getExitTime().toString()));
        }
        return rows;
    }

    private List<List<String>> readRows(Path file) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (!line.trim().isEmpty()) {
                    try {
                        rows.add(parseCsvLine(line));
                    } catch (IllegalArgumentException e) {
                        throw new IOException("Invalid CSV in " + file.getFileName() +
                                " at line " + lineNumber + ".", e);
                    }
                }
            }
        }
        return rows;
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (quoted) {
                if (current == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        value.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    value.append(current);
                }
            } else if (current == ',' ) {
                values.add(value.toString());
                value.setLength(0);
            } else if (current == '"' && value.length() == 0) {
                quoted = true;
            } else {
                value.append(current);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unclosed quoted field.");
        }
        values.add(value.toString());
        return values;
    }

    private void writeRows(Path file, List<List<String>> rows) throws IOException {
        Path temporaryFile = directory.resolve(file.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
            for (List<String> row : rows) {
                for (int i = 0; i < row.size(); i++) {
                    if (i > 0) {
                        writer.write(',');
                    }
                    writer.write(quote(row.get(i)));
                }
                writer.newLine();
            }
        }
        try {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void requireColumns(List<String> row, int expected, Path file) throws IOException {
        if (row.size() != expected) {
            throw new IOException("Invalid row in " + file.getFileName() +
                    ": expected " + expected + " columns, found " + row.size() + ".");
        }
    }

    private boolean parseBoolean(String value, Path file) throws IOException {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IOException("Invalid occupied flag in " + file.getFileName() + ".");
    }
}
