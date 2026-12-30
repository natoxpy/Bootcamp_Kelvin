package org.yearup.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.User;
import org.yearup.repository.ProductRepository;
import org.yearup.repository.ShoppingCartRepository;
import org.yearup.repository.UserRepository;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ProductService;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShoppingCartController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class,
        ShoppingCartService.class, ProductService.class, UserService.class})
class ShoppingCartControllerTest
{
    private static final int USER_ID = 7;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShoppingCartRepository shoppingCartRepository;

    @MockitoBean
    private ProductRepository productRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TokenProvider tokenProvider;

    @BeforeEach
    public void setUp()
    {
        when(userRepository.findByUsername("someone")).thenReturn(new User(USER_ID, "someone", "", "ROLE_USER"));
        addToStore(1, "499.99");
        addToStore(5, "59.99");
    }

    @Test
    public void getCart_shouldReturn_itemsAndTotals() throws Exception
    {
        when(shoppingCartRepository.findByUserId(USER_ID)).thenReturn(List.of(row(1, 2), row(5, 1)));

        mockMvc.perform(loggedIn(get("/cart")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items['1'].product.productId").value(1))
                .andExpect(jsonPath("$.items['1'].quantity").value(2))
                .andExpect(jsonPath("$.items['1'].discountPercent").value(0))
                .andExpect(jsonPath("$.items['1'].lineTotal").value(999.98))
                .andExpect(jsonPath("$.items['5'].lineTotal").value(59.99))
                .andExpect(jsonPath("$.total").value(1059.97));
    }

    @Test
    public void addProduct_shouldInsert_withQuantityOne() throws Exception
    {
        mockMvc.perform(loggedIn(post("/cart/products/1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items").exists());

        verify(shoppingCartRepository).save(argThat(r -> r.getUserId() == USER_ID
                && r.getProductId() == 1 && r.getQuantity() == 1));
    }

    @Test
    public void addProduct_shouldAddOne_whenAlreadyInCart() throws Exception
    {
        CartItem row = row(1, 2);
        when(shoppingCartRepository.findByUserIdAndProductId(USER_ID, 1)).thenReturn(row);
        when(shoppingCartRepository.findByUserId(USER_ID)).thenReturn(List.of(row));

        mockMvc.perform(loggedIn(post("/cart/products/1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items['1'].quantity").value(3));

        verify(shoppingCartRepository).save(row);
    }

    @Test
    public void addProduct_shouldReturn404_whenProductIsMissing() throws Exception
    {
        mockMvc.perform(loggedIn(post("/cart/products/9999")))
                .andExpect(status().isNotFound());

        verify(shoppingCartRepository, never()).save(any());
    }

    @Test
    public void updateProduct_shouldSet_theQuantity() throws Exception
    {
        CartItem row = row(1, 2);
        when(shoppingCartRepository.findByUserIdAndProductId(USER_ID, 1)).thenReturn(row);
        when(shoppingCartRepository.findByUserId(USER_ID)).thenReturn(List.of(row));

        mockMvc.perform(loggedIn(put("/cart/products/1")).content("{\"quantity\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items['1'].quantity").value(5));

        verify(shoppingCartRepository).save(row);
    }

    @Test
    public void updateProduct_shouldReturn404_whenNotInCart() throws Exception
    {
        mockMvc.perform(loggedIn(put("/cart/products/1")).content("{\"quantity\":5}"))
                .andExpect(status().isNotFound());

        verify(shoppingCartRepository, never()).save(any());
    }

    @Test
    public void updateProduct_shouldReturn400_whenQuantityIsBelowOne() throws Exception
    {
        when(shoppingCartRepository.findByUserIdAndProductId(USER_ID, 1)).thenReturn(row(1, 2));

        mockMvc.perform(loggedIn(put("/cart/products/1")).content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());

        verify(shoppingCartRepository, never()).save(any());
    }

    @Test
    public void clearCart_shouldReturn200_andTheEmptyCart() throws Exception
    {
        mockMvc.perform(loggedIn(delete("/cart")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.total").value(0));

        verify(shoppingCartRepository).deleteByUserId(USER_ID);
    }

    @Test
    public void everything_shouldReturn401_whenLoggedOut() throws Exception
    {
        mockMvc.perform(get("/cart")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/cart/products/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/cart/products/1").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":5}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/cart")).andExpect(status().isUnauthorized());

        verify(shoppingCartRepository, never()).save(any());
        verify(shoppingCartRepository, never()).deleteByUserId(anyInt());
    }

    private void addToStore(int productId, String price)
    {
        Product product = new Product();
        product.setProductId(productId);
        product.setPrice(new BigDecimal(price));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
    }

    private CartItem row(int productId, int quantity)
    {
        CartItem row = new CartItem();
        row.setUserId(USER_ID);
        row.setProductId(productId);
        row.setQuantity(quantity);
        return row;
    }

    private MockHttpServletRequestBuilder loggedIn(MockHttpServletRequestBuilder request)
    {
        when(tokenProvider.validateToken("token")).thenReturn(true);
        when(tokenProvider.getAuthentication("token")).thenReturn(new UsernamePasswordAuthenticationToken(
                "someone", null, AuthorityUtils.createAuthorityList("ROLE_USER")));

        return request.header("Authorization", "Bearer token").contentType(MediaType.APPLICATION_JSON);
    }
}
