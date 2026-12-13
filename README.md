# Smart Campus Parking System

A menu-driven Java terminal application for vehicle registration, parking-slot allocation, vehicle lookup, checkout, occupancy reports, and parking history.

## Run

Open the project folder in VS Code and run the **Run Main (Terminal)** configuration. The application uses the integrated terminal for input and output. Alternatively, from PowerShell in the project folder:

```powershell
$sources = Get-ChildItem .\src -Filter *.java | ForEach-Object { $_.FullName }
javac -d .\out $sources
java -cp .\out Main
```

The application requires Java 11 or newer. It creates a `data` folder in the project directory on first run. Vehicle, slot, and parking history are stored in `vehicles.csv`, `slots.csv`, and `history.csv`.

## Initial setup

- Admin username: `admin`
- Admin password: `admin123`
- The first launch creates two BIKE, two CAR, and two TRUCK slots at each of Main Gate, Library, and Hostel.
- Choose **Add a parking slot** from the menu to add more slots or locations.

## Menu features

- List available slots and allocate a compatible slot when a vehicle is parked.
- Register student and staff vehicles with owner and vehicle details.
- Find an active parked vehicle using its registration number.
- Check out vehicles, calculate parking duration, and save entry/exit history.
- View active vehicles, parking history, and total/free/used occupancy reports.
