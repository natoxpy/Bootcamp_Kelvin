# Workshop 4w + 5w + 9w — Object-Oriented Car Dealership

A Java console application for a used-car sales manager: search, add, remove, sell and lease
vehicles through a text menu, and browse every recorded contract.

Built for the *Workshop 4w* brief (`workshop-4w-car-dealership.pdf`) and extended for *Workbook 5w*
(`Workbook 5w - Workshop - Car Dealership v7.2Y.pdf`) with sales, leases, an admin contract
browser and sale add-ons. *Workshop 9w* moved the lot into a REST API backed by MySQL or MariaDB,
[`dealership-api/`](dealership-api/README.md), and the console now works through that API: it
keeps no files of its own, and every search, change and contract goes to the API.

## Requirements

- JDK 17 or newer
- The dealership API running (see [`dealership-api/README.md`](dealership-api/README.md))
- No other install: Gradle comes with the wrapper (`./gradlew`, `gradlew.bat`)

## Run it

Start the API first, then:

```bash
./gradlew --console=plain -q :app:run
```

`--console=plain -q` keeps Gradle's progress bar out of the way so the menu is the only thing in
the terminal.

Or build a launcher once and run the app without Gradle:

```bash
./gradlew :app:installDist
./app/build/install/app/bin/app          # Windows: app\build\install\app\bin\app.bat
```

The console looks for the API at `http://localhost:8080`. When it runs elsewhere, say so with
`DEALERSHIP_API_URL`:

```bash
DEALERSHIP_API_URL=http://localhost:8081 ./gradlew --console=plain -q :app:run
```

First thing the app prints:

```
Connected to D & B Used Cars at http://localhost:8080
```

If the API is not running the app says so and stops:

```
The dealership API at http://localhost:8080 cannot be reached.
Start the dealership API, or point DEALERSHIP_API_URL at it, and run this again.
```

## Run the tests

```bash
./gradlew :app:test
```

7 tests of the API client against a small fake API server: the query string a search sends, the
JSON of new vehicles and contracts, reading the answers back, the API's error explanations, and an
API that is not running. The search and pricing rules themselves are tested in the API. Reports
land in `app/build/reports/tests/test/index.html`.

## Menu

| Choice | What it does |
| --- | --- |
| 1 | Find vehicles within a price range |
| 2 | Find vehicles by make / model |
| 3 | Find vehicles by year range |
| 4 | Find vehicles by color |
| 5 | Find vehicles by mileage range |
| 6 | Find vehicles by type (car, truck, SUV, van) |
| 7 | List ALL vehicles |
| 8 | Add a vehicle |
| 9 | Remove a vehicle (by VIN) |
| 10 | Sell / lease a vehicle |
| 11 | Admin — browse contracts (password: `admin`) |
| 99 | Quit |

```
Choose an option: 1
Lowest price to include (for example 2000): 2000
Highest price to include (for example 15000): 15000

Vehicles priced from 2000 to 15000:

VIN      YEAR  MAKE         MODEL            TYPE   COLOR      ODOMETER        PRICE
77002    1999  Ford         Taurus           CAR    Green        201450      2400.00
44901    2012  Honda        Civic            CAR    Gray         103221      6995.00
71345    2004  Honda        Odyssey          VAN    White        188300      8750.00
55210    2008  Chevrolet    Silverado        TRUCK  Black        142980     11500.00
95512    2015  Chrysler     Town & Country   VAN    Gray          97650     12300.00
90456    2011  Ford         F-150            TRUCK  Red          129000     14200.00

6 vehicle(s).
```

## Sell / lease a vehicle (option 10)

The manager picks a VIN off the lot, enters the customer's name and email and a contract date
(`yyyyMMdd`, empty for today), and chooses sale or lease. A sale can be financed and can add
extras from the API's add-on catalog. The API prices the contract first without recording it, the
console shows the breakdown, and only after confirmation is the contract recorded and the vehicle
taken off the lot.

```
Choose an option: 10
VIN of the vehicle to sell or lease (empty to cancel): 44901
Contracting for: 2012 Honda Civic (VIN 44901), Gray CAR, 103221 miles, 6995.00
...
Contract for Dana Wyatt on 2012 Honda Civic (44901), dated 2026-12-18:
  Vehicle price:      6995.00
  Add-on:             Nitrogen tires  220.00
  Add-on:             Wheel locks  85.00
  Sales tax (5%):     365.00
  Recording fee:      100.00
  Processing fee:     295.00
  Total price:        8060.00
  Monthly payment:    354.51
Record this contract? (y to confirm, anything else cancels): y
Sales contract 1 recorded; 44901 left the lot.
```

The pricing rules (fees, tax, loan terms, the 3-year lease limit) live in the API: see
[Pricing rules](dealership-api/README.md#pricing-rules). Admin (option 11) asks for the password
(`admin`) and lists all contracts, or the last ten, sales and leases together, oldest first.

## Classes

| Class | Responsibility |
| --- | --- |
| `Program` | entry point: builds the API client from `DEALERSHIP_API_URL` and starts the menu |
| `UserInterface` | the menu, prompts and listings; sends every request through `DealershipApi` |
| `AdminUserInterface` | the password-gated contract browser |
| `DealershipApi` | the HTTP client for the API: one method per endpoint, JSON in and out |
| `ApiException` | a request the API refused (with its explanation) or could not receive |
| `Dealership`, `Vehicle`, `VehicleType` | the dealership and its vehicles as the API sends them |
| `SalesContract`, `LeaseContract`, `ContractSummary`, `AddOn` | contracts and add-ons as the API prices and lists them |

Package `net.tarou.dealership`:

```
app/
├── build.gradle.kts                 # Jackson for JSON, JUnit for tests
└── src
    ├── main/java/net/tarou/dealership/
    │   ├── Program.java
    │   ├── UserInterface.java
    │   ├── AdminUserInterface.java
    │   ├── DealershipApi.java
    │   ├── ApiException.java
    │   ├── Dealership.java
    │   ├── Vehicle.java
    │   ├── VehicleType.java
    │   ├── SalesContract.java
    │   ├── LeaseContract.java
    │   ├── ContractSummary.java
    │   └── AddOn.java
    └── test/java/net/tarou/dealership/
        └── DealershipApiTest.java
```

## Behaviour worth knowing

- **Ranges include both ends.** A vehicle priced exactly `2000` is in the range `2000`–`15000`.
  Same for model years and mileage. Reversed bounds are swapped out loud.
- **Text searches ignore case and stray spaces.** `ford`/`RANGER` matches `Ford` `Ranger`.
- **Type input is forgiving.** `suv`, `SUV`, `pickup`, `minivan`, `auto` and `sport utility` all
  map onto the four categories; anything else is rejected and asked for again.
- **The API checks every value.** A bad model year, a negative odometer or a price of 0 comes
  back with the API's explanation (`year: must be greater than or equal to 1886`) and nothing is
  saved.
- **A sold or leased vehicle stays on its contract.** It leaves the lot and the searches, cannot
  be sold twice, and cannot be removed.
- **Bad input never crashes the app.** A non-numeric menu choice, price or mileage prints a
  message and returns to the menu, and so does any refusal from the API.
