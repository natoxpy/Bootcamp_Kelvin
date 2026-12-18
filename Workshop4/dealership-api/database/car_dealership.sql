-- Car Dealership database: schema plus the starter inventory (the lot the workshop started with).
-- Run it in MySQL Workbench, or: mysql -u root -p < database/car_dealership.sql
-- It drops and recreates the car_dealership database.

DROP DATABASE IF EXISTS car_dealership;
CREATE DATABASE car_dealership;
USE car_dealership;

CREATE TABLE dealerships (
    dealership_id BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(255),
    address       VARCHAR(255),
    phone         VARCHAR(255),
    PRIMARY KEY (dealership_id)
);

-- A sold or leased vehicle stays here (its contract points at it) with sold = TRUE.
CREATE TABLE vehicles (
    vin           VARCHAR(255)   NOT NULL,
    model_year    INT            NOT NULL,
    make          VARCHAR(255),
    model         VARCHAR(255),
    type          VARCHAR(255),
    color         VARCHAR(255),
    odometer      INT            NOT NULL,
    price         DECIMAL(10, 2),
    sold          BIT            NOT NULL DEFAULT 0,
    dealership_id BIGINT,
    PRIMARY KEY (vin),
    FOREIGN KEY (dealership_id) REFERENCES dealerships (dealership_id)
);

CREATE TABLE sales_contracts (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    contract_date    DATE,
    recorded_at      DATETIME(6),
    customer_name    VARCHAR(255),
    customer_email   VARCHAR(255),
    vin              VARCHAR(255)   NOT NULL,
    sales_tax        DECIMAL(10, 2),
    recording_fee    DECIMAL(10, 2),
    processing_fee   DECIMAL(10, 2),
    total_price      DECIMAL(10, 2),
    financed         BIT            NOT NULL,
    monthly_payment  DECIMAL(10, 2),
    PRIMARY KEY (id),
    FOREIGN KEY (vin) REFERENCES vehicles (vin)
);

-- The add-ons of a sale, at the price they were sold at.
CREATE TABLE sales_contract_add_ons (
    sales_contract_id BIGINT         NOT NULL,
    name              VARCHAR(255),
    price             DECIMAL(10, 2),
    FOREIGN KEY (sales_contract_id) REFERENCES sales_contracts (id)
);

CREATE TABLE lease_contracts (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    contract_date         DATE,
    recorded_at           DATETIME(6),
    customer_name         VARCHAR(255),
    customer_email        VARCHAR(255),
    vin                   VARCHAR(255)   NOT NULL,
    expected_ending_value DECIMAL(10, 2),
    lease_fee             DECIMAL(10, 2),
    total_price           DECIMAL(10, 2),
    monthly_payment       DECIMAL(10, 2),
    PRIMARY KEY (id),
    FOREIGN KEY (vin) REFERENCES vehicles (vin)
);

INSERT INTO dealerships (name, address, phone) VALUES
    ('D & B Used Cars', '111 Old Benbrook Rd', '817-555-5555');

INSERT INTO vehicles (vin, model_year, make, model, type, color, odometer, price, sold, dealership_id) VALUES
    ('10112', 1993, 'Ford', 'Explorer', 'SUV', 'Red', 525123, 995.00, FALSE, 1),
    ('37846', 2001, 'Ford', 'Ranger', 'TRUCK', 'Yellow', 172544, 1995.00, FALSE, 1),
    ('44901', 2012, 'Honda', 'Civic', 'CAR', 'Gray', 103221, 6995.00, FALSE, 1),
    ('55210', 2008, 'Chevrolet', 'Silverado', 'TRUCK', 'Black', 142980, 11500.00, FALSE, 1),
    ('60877', 2016, 'Toyota', 'RAV4', 'SUV', 'Blue', 61240, 19900.00, FALSE, 1),
    ('71345', 2004, 'Honda', 'Odyssey', 'VAN', 'White', 188300, 8750.00, FALSE, 1),
    ('77002', 1999, 'Ford', 'Taurus', 'CAR', 'Green', 201450, 2400.00, FALSE, 1),
    ('83119', 2019, 'Nissan', 'Altima', 'CAR', 'Silver', 38910, 17450.00, FALSE, 1),
    ('90456', 2011, 'Ford', 'F-150', 'TRUCK', 'Red', 129000, 14200.00, FALSE, 1),
    ('95512', 2015, 'Chrysler', 'Town & Country', 'VAN', 'Gray', 97650, 12300.00, FALSE, 1);

-- Newer stock, so there is something young enough to lease (at most 3 model years old).
INSERT INTO vehicles (vin, model_year, make, model, type, color, odometer, price, sold, dealership_id) VALUES
    ('10501', 2025, 'Toyota', 'Camry', 'CAR', 'White', 8200, 27995.00, FALSE, 1),
    ('10502', 2024, 'Chevrolet', 'Silverado', 'TRUCK', 'Black', 15400, 31995.00, FALSE, 1);
