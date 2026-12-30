package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.service.ProductService;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.security.Principal;

@RestController
@RequestMapping("cart")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ShoppingCartController
{
    private final ShoppingCartService shoppingCartService;
    private final UserService userService;
    private final ProductService productService;

    public ShoppingCartController(ShoppingCartService shoppingCartService, UserService userService, ProductService productService)
    {
        this.shoppingCartService = shoppingCartService;
        this.userService = userService;
        this.productService = productService;
    }

    @GetMapping
    public ShoppingCart getCart(Principal principal)
    {
        return shoppingCartService.getByUserId(getUserId(principal));
    }

    @PostMapping("products/{productId}")
    public ResponseEntity<ShoppingCart> addProduct(@PathVariable int productId, Principal principal)
    {
        if (productService.getById(productId) == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        ShoppingCart cart = shoppingCartService.addProduct(getUserId(principal), productId);
        return ResponseEntity.status(HttpStatus.CREATED).body(cart);
    }

    // quantity is the only value read from the body
    @PutMapping("products/{productId}")
    public ShoppingCart updateProduct(@PathVariable int productId, @RequestBody ShoppingCartItem item, Principal principal)
    {
        if (item.getQuantity() < 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);

        int userId = getUserId(principal);

        if (!shoppingCartService.contains(userId, productId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        return shoppingCartService.updateQuantity(userId, productId, item.getQuantity());
    }

    // returns the empty cart so the front end can refresh it
    @DeleteMapping
    public ShoppingCart clearCart(Principal principal)
    {
        return shoppingCartService.clearCart(getUserId(principal));
    }

    private int getUserId(Principal principal)
    {
        return userService.getByUserName(principal.getName()).getId();
    }
}
