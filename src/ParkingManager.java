import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ParkingManager {
    private static final List<String> DEFAULT_LOCATIONS =
            Arrays.asList("Main Gate", "Library", "Hostel");
    private static final List<String> VEHICLE_TYPES = Arrays.asList("BIKE", "CAR", "TRUCK");

    private final FileHandler fileHandler;
    private List<Vehicle> vehicles;
    private List<ParkingSlot> slots;
    private List<ParkingRecord> records;

    public ParkingManager() throws IOException {
        this.fileHandler = new FileHandler(Paths.get(System.getProperty("user.dir"), "data"));
        this.vehicles = fileHandler.loadVehicles();
        this.slots = fileHandler.loadSlots();
        this.records = fileHandler.loadHistory();
        if (!fileHandler.hasSlotsFile()) {
            createDefaultSlots();
        }
        fileHandler.saveAll(vehicles, slots, records);
    }

    public synchronized ParkingRecord registerAndPark(String registrationNo, String ownerName,
                                                       String vehicleType, String category,
                                                       String location) throws IOException {
        String registration = requireText(registrationNo, "Vehicle number").toUpperCase(Locale.ROOT);
        String owner = requireText(ownerName, "Owner name");
        String type = normalizeVehicleType(vehicleType);
        String ownerCategory = normalizeCategory(category);
        String requestedLocation = requireText(location, "Parking location");

        for (ParkingRecord record : records) {
            if (record.isActive() && record.getRegistrationNo().equalsIgnoreCase(registration)) {
                throw new IllegalArgumentException("This vehicle is already parked.");
            }
        }

        ParkingSlot selectedSlot = null;
        for (ParkingSlot slot : slots) {
            if (!slot.isOccupied() && slot.getVehicleType().equals(type)
                    && slot.getLocation().equalsIgnoreCase(requestedLocation)) {
                selectedSlot = slot;
                break;
            }
        }
        if (selectedSlot == null) {
            throw new IllegalArgumentException("No free " + type + " slots at " + requestedLocation + ".");
        }

        String slotLocation = selectedSlot.getLocation();
        String slotNumber = selectedSlot.getSlotNumber();
        ParkingSlot occupiedSlot = copySlot(selectedSlot);
        occupiedSlot.park(registration);
        List<ParkingSlot> nextSlots = replaceSlot(slots, selectedSlot, occupiedSlot);

        Vehicle vehicle = new Vehicle(registration, owner, type, ownerCategory);
        List<Vehicle> nextVehicles = replaceVehicle(vehicles, vehicle);
        ParkingRecord record = new ParkingRecord(registration, owner, type, ownerCategory,
                slotLocation, slotNumber, LocalDateTime.now(), null);
        List<ParkingRecord> nextRecords = new ArrayList<>(records);
        nextRecords.add(record);

        fileHandler.saveAll(nextVehicles, nextSlots, nextRecords);
        vehicles = nextVehicles;
        slots = nextSlots;
        records = nextRecords;
        return record;
    }

    public synchronized ParkingRecord checkOut(String registrationNo) throws IOException {
        String registration = requireText(registrationNo, "Vehicle number").toUpperCase(Locale.ROOT);
        int recordIndex = findActiveRecordIndex(registration);
        if (recordIndex < 0) {
            throw new IllegalArgumentException("No active parking record for this vehicle.");
        }

        ParkingRecord oldRecord = records.get(recordIndex);
        ParkingRecord closedRecord = new ParkingRecord(oldRecord.getRegistrationNo(),
                oldRecord.getOwnerName(), oldRecord.getVehicleType(), oldRecord.getCategory(),
                oldRecord.getLocation(), oldRecord.getSlotNumber(), oldRecord.getEntryTime(),
                oldRecord.getExitTime());
        closedRecord.checkOut(LocalDateTime.now());
        List<ParkingRecord> nextRecords = new ArrayList<>(records);
        nextRecords.set(recordIndex, closedRecord);

        List<ParkingSlot> nextSlots = new ArrayList<>();
        boolean released = false;
        for (ParkingSlot slot : slots) {
            if (slot.isOccupied() && slot.getRegistrationNo().equalsIgnoreCase(registration)
                    && slot.getLocation().equals(oldRecord.getLocation())
                    && slot.getSlotNumber().equals(oldRecord.getSlotNumber())) {
                ParkingSlot freeSlot = copySlot(slot);
                freeSlot.release();
                nextSlots.add(freeSlot);
                released = true;
            } else {
                nextSlots.add(copySlot(slot));
            }
        }
        if (!released) {
            throw new IllegalStateException("The occupied slot for this vehicle could not be found.");
        }

        fileHandler.saveAll(vehicles, nextSlots, nextRecords);
        slots = nextSlots;
        records = nextRecords;
        return closedRecord;
    }

    public synchronized ParkingRecord findActiveVehicle(String registrationNo) {
        if (registrationNo == null || registrationNo.trim().isEmpty()) {
            return null;
        }
        String registration = registrationNo.trim();
        for (ParkingRecord record : records) {
            if (record.isActive() && record.getRegistrationNo().equalsIgnoreCase(registration)) {
                return record;
            }
        }
        return null;
    }

    public synchronized void addSlot(String location, String slotNumber,
                                     String vehicleType) throws IOException {
        String requestedLocation = requireText(location, "Parking location");
        String number = requireText(slotNumber, "Slot number");
        String type = normalizeVehicleType(vehicleType);
        for (ParkingSlot slot : slots) {
            if (slot.getLocation().equalsIgnoreCase(requestedLocation)
                    && slot.getSlotNumber().equalsIgnoreCase(number)) {
                throw new IllegalArgumentException("A slot with this number already exists at that location.");
            }
        }
        List<ParkingSlot> nextSlots = new ArrayList<>(slots);
        nextSlots.add(new ParkingSlot(requestedLocation, number, type, false, ""));
        nextSlots.sort(Comparator.comparing(ParkingSlot::getLocation, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ParkingSlot::getSlotNumber, String.CASE_INSENSITIVE_ORDER));
        fileHandler.saveAll(vehicles, nextSlots, records);
        slots = nextSlots;
    }

    public synchronized List<ParkingSlot> getSlots() {
        List<ParkingSlot> copy = new ArrayList<>();
        for (ParkingSlot slot : slots) {
            copy.add(copySlot(slot));
        }
        return Collections.unmodifiableList(copy);
    }

    public synchronized List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(new ArrayList<>(vehicles));
    }

    public synchronized List<ParkingRecord> getHistory() {
        List<ParkingRecord> copy = new ArrayList<>();
        for (ParkingRecord record : records) {
            copy.add(copyRecord(record));
        }
        return Collections.unmodifiableList(copy);
    }

    public synchronized List<ParkingRecord> getActiveRecords() {
        List<ParkingRecord> active = new ArrayList<>();
        for (ParkingRecord record : records) {
            if (record.isActive()) {
                active.add(copyRecord(record));
            }
        }
        return Collections.unmodifiableList(active);
    }

    public synchronized List<String> getLocations() {
        List<String> locations = new ArrayList<>();
        for (ParkingSlot slot : slots) {
            if (!containsIgnoreCase(locations, slot.getLocation())) {
                locations.add(slot.getLocation());
            }
        }
        locations.sort(String.CASE_INSENSITIVE_ORDER);
        return Collections.unmodifiableList(locations);
    }

    private void createDefaultSlots() {
        for (String location : DEFAULT_LOCATIONS) {
            for (String type : VEHICLE_TYPES) {
                for (int number = 1; number <= 2; number++) {
                    slots.add(new ParkingSlot(location, type.substring(0, 1) + number,
                            type, false, ""));
                }
            }
        }
    }

    private int findActiveRecordIndex(String registration) {
        for (int i = 0; i < records.size(); i++) {
            ParkingRecord record = records.get(i);
            if (record.isActive() && record.getRegistrationNo().equalsIgnoreCase(registration)) {
                return i;
            }
        }
        return -1;
    }

    private List<Vehicle> replaceVehicle(List<Vehicle> current, Vehicle vehicle) {
        List<Vehicle> result = new ArrayList<>();
        for (Vehicle existing : current) {
            if (!existing.getRegistrationNo().equalsIgnoreCase(vehicle.getRegistrationNo())) {
                result.add(existing);
            }
        }
        result.add(vehicle);
        return result;
    }

    private List<ParkingSlot> replaceSlot(List<ParkingSlot> current, ParkingSlot oldSlot,
                                          ParkingSlot newSlot) {
        List<ParkingSlot> result = new ArrayList<>();
        for (ParkingSlot slot : current) {
            result.add(slot == oldSlot ? newSlot : copySlot(slot));
        }
        return result;
    }

    private ParkingSlot copySlot(ParkingSlot slot) {
        return new ParkingSlot(slot.getLocation(), slot.getSlotNumber(), slot.getVehicleType(),
                slot.isOccupied(), slot.getRegistrationNo());
    }

    private ParkingRecord copyRecord(ParkingRecord record) {
        return new ParkingRecord(record.getRegistrationNo(), record.getOwnerName(),
                record.getVehicleType(), record.getCategory(), record.getLocation(),
                record.getSlotNumber(), record.getEntryTime(), record.getExitTime());
    }

    private boolean containsIgnoreCase(List<String> values, String expected) {
        for (String value : values) {
            if (value.equalsIgnoreCase(expected)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeVehicleType(String value) {
        String type = requireText(value, "Vehicle type").toUpperCase(Locale.ROOT);
        if (!VEHICLE_TYPES.contains(type)) {
            throw new IllegalArgumentException("Vehicle type must be BIKE, CAR, or TRUCK.");
        }
        return type;
    }

    private String normalizeCategory(String value) {
        String category = requireText(value, "Campus category").toUpperCase(Locale.ROOT);
        if (!category.equals("STUDENT") && !category.equals("STAFF")) {
            throw new IllegalArgumentException("Campus category must be STUDENT or STAFF.");
        }
        return category;
    }

    private String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.trim();
    }
}
