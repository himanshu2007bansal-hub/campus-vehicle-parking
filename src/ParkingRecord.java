import java.time.LocalDateTime;

public class ParkingRecord {
    private final String registrationNo;
    private final String ownerName;
    private final String vehicleType;
    private final String category;
    private final String location;
    private final String slotNumber;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;

    public ParkingRecord(String registrationNo, String ownerName, String vehicleType,
                         String category, String location, String slotNumber,
                         LocalDateTime entryTime, LocalDateTime exitTime) {
        this.registrationNo = registrationNo;
        this.ownerName = ownerName;
        this.vehicleType = vehicleType;
        this.category = category;
        this.location = location;
        this.slotNumber = slotNumber;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
    }

    public String getRegistrationNo() {
        return registrationNo;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public String getCategory() {
        return category;
    }

    public String getLocation() {
        return location;
    }

    public String getSlotNumber() {
        return slotNumber;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public boolean isActive() {
        return exitTime == null;
    }

    public void checkOut(LocalDateTime time) {
        if (!isActive()) {
            throw new IllegalStateException("This parking record is already closed.");
        }
        exitTime = time;
    }
}
