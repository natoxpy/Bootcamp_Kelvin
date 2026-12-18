# Car Dealership API

Workshop 9w: the console car dealership turned into a Spring Boot REST API backed by MySQL.
Search, add, update and delete vehicles; write and read sales and lease contracts (the bonus).
The console app in [`app/`](../README.md) is a client of this API.

Spring Boot 4.2 · Java 17 · Spring Web, Spring Data JPA, Bean Validation · MySQL or MariaDB · Maven (wrapper included)

## Run it

1. Create the database (drops and recreates `car_dealership`, with 12 vehicles):

   ```bash
   mysql -u root -p < database/car_dealership.sql
   ```

   Or open `database/car_dealership.sql` in MySQL Workbench and run it.

2. Start the API on <http://localhost:8080>:

   ```bash
   DB_PASSWORD=yourpassword ./mvnw spring-boot:run
   ```

   `DB_URL` (default `jdbc:mysql://localhost:3306/car_dealership`) and `DB_USERNAME` (default
   `root`) can be set the same way. See `src/main/resources/application.properties`.

   On **MariaDB**, use the MariaDB driver (also included) through its URL; the MySQL driver
   cannot read MariaDB's metadata and the app will not start:

   ```bash
   DB_URL=jdbc:mariadb://localhost:3306/car_dealership DB_PASSWORD=yourpassword ./mvnw spring-boot:run
   ```

   Port 8080 taken? Add `SERVER_PORT=8081` (and change `base_url` in Insomnia to match).

## Endpoints

| Method | Path | Does |
| --- | --- | --- |
| GET | `/vehicles` | Vehicles on the lot, cheapest first, filtered by any query parameters below |
| GET | `/vehicles/{vin}` | One vehicle, sold or not |
| POST | `/vehicles` | Add a vehicle → `201` with `Location` |
| PUT | `/vehicles/{vin}` | Update a vehicle |
| DELETE | `/vehicles/{vin}` | Delete a vehicle → `204`; `409` if a contract refers to it |
| GET | `/dealerships`, `/dealerships/{id}` | The dealership(s) |
| POST | `/sales-contracts` | Sell a vehicle: prices the contract and takes the vehicle off the lot |
| POST | `/sales-contracts/quote` | Price a sale without recording it |
| GET | `/sales-contracts/{id}` | One sales contract |
| POST | `/lease-contracts` | Lease a vehicle (at most 3 model years old in the contract year) |
| POST | `/lease-contracts/quote` | Price a lease without recording it |
| GET | `/lease-contracts/{id}` | One lease contract |
| GET | `/contracts` | Sales and leases together, oldest first; `?last=10` keeps the ten most recent |
| GET | `/add-ons` | The add-on catalog for sales |

**Search parameters**, all optional and combinable: `minPrice` `maxPrice` `make` `model`
`minYear` `maxYear` `color` `minMiles` `maxMiles` `type`. Ranges include both ends; text matches
ignore case; `type` accepts `car`, `truck`, `SUV`, `van` and loose spellings like `pickup` or
`minivan`.

```
GET /vehicles?make=ford&maxPrice=15000&type=truck
```

**Add or update a vehicle** (`vin` is ignored on PUT):

```json
{ "vin": "10503", "year": 2023, "make": "Honda", "model": "CR-V", "type": "suv",
  "color": "Blue", "odometer": 21000, "price": 26500.00, "dealershipId": 1 }
```

**Sell or lease** (`date` is optional and defaults to today; `financed` and `addOns`, names from
`GET /add-ons`, only on sales):

```json
{ "vin": "10501", "date": "2026-12-18", "customerName": "Dana Wyatt",
  "customerEmail": "dana@example.com", "financed": true, "addOns": ["Nitrogen tires", "Wheel locks"] }
```

Errors come back as problem details:

```json
{ "status": 400, "title": "Bad Request", "detail": "price: must be greater than 0; year: must be greater than or equal to 1886" }
```

## Try it in Insomnia

Import `insomnia/dealership-api.json` (Application → Import): one request per endpoint, grouped
into Vehicles, Contracts and Dealerships, against `base_url` = `http://localhost:8080`.

## Pricing rules

- **Sale:** price + add-ons + 5% sales tax on both + $100 recording fee + processing fee ($295
  under $10,000, $495 from $10,000; the vehicle price alone decides). Financed: 4.25% over 48 months from $10,000, otherwise 5.25% over 24 months.
- **Lease:** expected ending value 50% of the price, lease fee 7%; the price minus the ending
  value plus the fee is financed at 4.0% over 36 months.
- Amounts are `BigDecimal`, rounded to cents, and stored on the contract when it is written, so
  later rule changes never rewrite old contracts.

## Tests

```bash
./mvnw test
```

27 tests on an in-memory H2 database, one or more per layer: pricing rules, the search query
(repository + service), contracts (add-ons, quotes, sell twice, lease age, delete a contracted
vehicle, the combined list), the controller (query binding, `201`/`204`/`400`/`404`), and a check
that `database/car_dealership.sql` matches the entities.

## Interesting code

The search takes any mix of ten optional filters with one method and one SQL query. Instead of
a repository method for every combination, `VehiclesService.matching` builds a JPA
`Specification`: each filter that was given adds one condition, and they are ANDed together.

```java
return (root, query, cb) -> {
    List<Predicate> conditions = new ArrayList<>();
    conditions.add(cb.isFalse(root.get("sold")));

    if (search.minPrice() != null) {
        conditions.add(cb.greaterThanOrEqualTo(root.get("price"), search.minPrice()));
    }
    // ... one block per filter ...

    return cb.and(conditions.toArray(Predicate[]::new));
};
```

It is interesting because the query grows with the request: `GET /vehicles` lists the whole
lot, and `GET /vehicles?make=ford&maxMiles=150000` adds exactly two `WHERE` conditions. A new
filter is one more `if`, not another repository method.
