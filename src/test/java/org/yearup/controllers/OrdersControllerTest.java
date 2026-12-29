package org.yearup.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.yearup.models.CartItem;
import org.yearup.models.Order;
import org.yearup.models.Product;
import org.yearup.models.Profile;
import org.yearup.models.User;
import org.yearup.repository.OrderLineItemRepository;
import org.yearup.repository.OrderRepository;
import org.yearup.repository.ProductRepository;
import org.yearup.repository.ProfileRepository;
import org.yearup.repository.ShoppingCartRepository;
import org.yearup.repository.UserRepository;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.OrderService;
import org.yearup.service.ProductService;
import org.yearup.service.ProfileService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrdersController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class,
        OrderService.class, ShoppingCartService.class, ProductService.class, ProfileService.class, UserService.class})
class OrdersControllerTest
{
    private static final int USER_ID = 7;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderRepository orderRepository;

    @MockitoBean
    private OrderLineItemRepository orderLineItemRepository;

    @MockitoBean
    private ShoppingCartRepository shoppingCartRepository;

    @MockitoBean
    private ProductRepository productRepository;

    @MockitoBean
    private ProfileRepository profileRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TokenProvider tokenProvider;

    @BeforeEach
    public void setUp()
    {
        when(userRepository.findByUsername("someone")).thenReturn(new User(USER_ID, "someone", "", "ROLE_USER"));
        when(profileRepository.findById(USER_ID)).thenReturn(Optional.of(new Profile(USER_ID, "Joe", "Joesephus",
                "800-555-1234", "joe@email.com", "789 Oak Avenue", "Dallas", "TX", "75051")));
        when(orderLineItemRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(orderRepository.save(any())).thenAnswer(call -> {
            Order order = call.getArgument(0);
            order.setOrderId(42);
            return order;
        });
    }

    @Test
    public void checkout_shouldCreate_theOrderAndClearTheCart() throws Exception
    {
        fillCart();

        mockMvc.perform(loggedIn(post("/orders")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(42))
                .andExpect(jsonPath("$.userId").value(USER_ID))
                .andExpect(jsonPath("$.date").isNotEmpty())
                .andExpect(jsonPath("$.address").value("789 Oak Avenue"))
                .andExpect(jsonPath("$.city").value("Dallas"))
                .andExpect(jsonPath("$.state").value("TX"))
                .andExpect(jsonPath("$.zip").value("75051"))
                .andExpect(jsonPath("$.shippingAmount").value(0))
                .andExpect(jsonPath("$.lineItems.length()").value(2));

        verify(orderLineItemRepository).save(argThat(i -> i.getOrderId() == 42 && i.getProduct().getProductId() == 1
                && i.getQuantity() == 2 && i.getSalesPrice().equals(new BigDecimal("499.99"))));
        verify(orderLineItemRepository).save(argThat(i -> i.getOrderId() == 42 && i.getProduct().getProductId() == 5
                && i.getQuantity() == 1 && i.getSalesPrice().equals(new BigDecimal("59.99"))));
        verify(shoppingCartRepository).deleteByUserId(USER_ID);
    }

    @Test
    public void checkout_shouldReturn400_whenTheCartIsEmpty() throws Exception
    {
        mockMvc.perform(loggedIn(post("/orders")))
                .andExpect(status().isBadRequest());

        verify(orderRepository, never()).save(any());
    }

    @Test
    public void checkout_shouldReturn401_whenLoggedOut() throws Exception
    {
        mockMvc.perform(post("/orders"))
                .andExpect(status().isUnauthorized());

        verify(orderRepository, never()).save(any());
        verify(shoppingCartRepository, never()).deleteByUserId(anyInt());
    }

    private void fillCart()
    {
        List<CartItem> rows = List.of(row(1, 2, "499.99"), row(5, 1, "59.99"));
        when(shoppingCartRepository.findByUserId(USER_ID)).thenReturn(rows);
    }

    private CartItem row(int productId, int quantity, String price)
    {
        Product product = new Product();
        product.setProductId(productId);
        product.setPrice(new BigDecimal(price));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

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

        return request.header("Authorization", "Bearer token");
    }
}
