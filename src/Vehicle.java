public class Vehicle {
    private final String registrationNo;
    private final String ownerName;
    private final String vehicleType;
    private final String category;

    public Vehicle(String registrationNo, String ownerName, String vehicleType, String category) {
        this.registrationNo = registrationNo;
        this.ownerName = ownerName;
        this.vehicleType = vehicleType;
        this.category = category;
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
}
