public class ParkingSlot {
    private final String location;
    private final String slotNumber;
    private final String vehicleType;
    private boolean occupied;
    private String registrationNo;

    public ParkingSlot(String location, String slotNumber, String vehicleType,
                       boolean occupied, String registrationNo) {
        this.location = location;
        this.slotNumber = slotNumber;
        this.vehicleType = vehicleType;
        this.occupied = occupied;
        this.registrationNo = registrationNo;
    }

    public String getLocation() {
        return location;
    }

    public String getSlotNumber() {
        return slotNumber;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public String getRegistrationNo() {
        return registrationNo;
    }

    public void park(String registrationNo) {
        this.occupied = true;
        this.registrationNo = registrationNo;
    }

    public void release() {
        this.occupied = false;
        this.registrationNo = "";
    }
}
