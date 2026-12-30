# Video Game Store API

The backend for an online video game store: console games, PC games and gaming accessories. Shoppers can browse and search products, fill a cart that is still there the next time they log in, keep their shipping details in a profile, and check out. Admins manage the categories and products.

This is my Year Up capstone. It started as an existing API with two bugs and some missing features. I fixed the bugs and built the rest.

Built with Java 17, Spring Boot 4, Spring Data JPA, MySQL and JWT login.

## What I worked on

**Bugs fixed**

- Product search left out products that should have been in the results.
- Updating a product's stock returned OK but never saved the new number.

**Features added**

- **Categories:** anyone can view them, only admins can change them.
- **Shopping cart:** saved in the database for each user.
- **Profile:** users can view and update their own details.
- **Checkout:** turns the cart into an order.

<!-- Uncomment once the images are in docs/screenshots/

## Screenshots

![Home page](docs/screenshots/home.png)
![Shopping cart](docs/screenshots/cart.png)
![Profile](docs/screenshots/profile.png)
-->

## Endpoints

| Method | URL | Who | What it does |
| --- | --- | --- | --- |
| POST | `/register` | Anyone | Create an account |
| POST | `/login` | Anyone | Get a token |
| GET | `/categories`, `/categories/{id}` | Anyone | View categories |
| GET | `/categories/{id}/products` | Anyone | Products in a category |
| POST, PUT, DELETE | `/categories`, `/categories/{id}` | Admin | Manage categories |
| GET | `/products`, `/products/{id}` | Anyone | View or search products |
| POST, PUT, DELETE | `/products`, `/products/{id}` | Admin | Manage products |
| GET, DELETE | `/cart` | Logged in | View or empty the cart |
| POST | `/cart/products/{id}` | Logged in | Add one of a product |
| PUT | `/cart/products/{id}` | Logged in | Set the quantity |
| GET, PUT | `/profile` | Logged in | View or update your profile |
| POST | `/orders` | Logged in | Check out |

Search filters for `/products` can be combined: `cat`, `minPrice`, `maxPrice` and `subCategory`. For example, `/products?cat=2&subCategory=RPG` lists the PC role-playing games.

## An interesting piece of code

Checkout takes several steps: create the order, save a line for each product, then empty the cart. If one failed halfway, a shopper could lose their cart without getting an order.

```java
// Turns the user's cart into an order, shipped to the address in their profile.
// One transaction: if any step fails nothing is saved and the cart stays as it was.
@Transactional
public Order checkout(int userId)
{
    ShoppingCart cart = shoppingCartService.getByUserId(userId);
    Profile profile = profileService.getByUserId(userId);

    Order order = new Order();
    order.setUserId(userId);
    order.setDate(LocalDateTime.now());
    order.setAddress(profile.getAddress());
    // ... city, state and zip
    order = orderRepository.save(order);

    for (ShoppingCartItem item : cart.getItems().values())
    {
        OrderLineItem lineItem = new OrderLineItem();
        lineItem.setOrderId(order.getOrderId());
        lineItem.setProduct(item.getProduct());
        lineItem.setSalesPrice(item.getProduct().getPrice());
        // ... quantity and discount
        order.getLineItems().add(orderLineItemRepository.save(lineItem));
    }

    shoppingCartService.clearCart(userId);
    return order;
}
```

`@Transactional` makes all of it succeed or fail together. Each line also stores the price at the time of the sale, so changing a product's price later doesn't change old orders.

The full version is in [`OrderService.java`](src/main/java/org/yearup/service/OrderService.java).

## Run it

You need Java 17 and MySQL.

1. Run `database/create_database_videogamestore.sql` in MySQL Workbench. It deletes any existing `videogamestore` database first.
2. Set these environment variables:
   - `DB_NAME`: `videogamestore`
   - `DB_USERNAME`: your MySQL user (default `root`)
   - `DB_PASSWORD`: your MySQL password (default `password`)
3. Start the API with `./mvnw spring-boot:run`, or run `ECommerceApplication` in your IDE.

The API runs at `http://localhost:8080`, with interactive docs at `http://localhost:8080/swagger-ui.html`.

The sample users are `user`, `admin` and `george`, all with the password `password`.

Run the tests with `./mvnw test`. They use an in-memory database, so MySQL isn't needed.
