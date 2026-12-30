package org.yearup.controllers;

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
import org.yearup.models.Category;
import org.yearup.models.Product;
import org.yearup.repository.CategoryRepository;
import org.yearup.repository.ProductRepository;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.CategoryService;
import org.yearup.service.ProductService;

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

@WebMvcTest(CategoriesController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class,
        CategoryService.class, ProductService.class})
class CategoriesControllerTest
{
    private static final String BODY = "{\"name\":\"Toys\",\"description\":\"Games\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryRepository categoryRepository;

    @MockitoBean
    private ProductRepository productRepository;

    @MockitoBean
    private TokenProvider tokenProvider;

    private final Category electronics = new Category(1, "Electronics", "Gadgets");
    private final Category fashion = new Category(2, "Fashion", "Clothes");

    @Test
    public void getAll_shouldReturn_everyCategory() throws Exception
    {
        when(categoryRepository.findAll()).thenReturn(List.of(electronics, fashion));

        mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].categoryId").value(1))
                .andExpect(jsonPath("$[1].name").value("Fashion"));
    }

    @Test
    public void getById_shouldReturn_theCategory() throws Exception
    {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));

        mockMvc.perform(get("/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.name").value("Electronics"))
                .andExpect(jsonPath("$.description").value("Gadgets"));
    }

    @Test
    public void getById_shouldReturn404_whenCategoryIsMissing() throws Exception
    {
        mockMvc.perform(get("/categories/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void getProductsById_shouldReturn_theCategoryProducts() throws Exception
    {
        Product phone = new Product();
        phone.setProductId(5);
        phone.setName("Phone");
        phone.setCategoryId(1);
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));
        when(productRepository.findByCategoryId(1)).thenReturn(List.of(phone));

        mockMvc.perform(get("/categories/1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].productId").value(5))
                .andExpect(jsonPath("$[0].categoryId").value(1));
    }

    @Test
    public void getProductsById_shouldReturn404_whenCategoryIsMissing() throws Exception
    {
        mockMvc.perform(get("/categories/9999/products"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void addCategory_shouldReturn201_andIgnoreTheSentId() throws Exception
    {
        when(categoryRepository.save(any())).thenReturn(new Category(4, "Toys", "Games"));

        mockMvc.perform(as("ROLE_ADMIN", post("/categories"))
                        .content("{\"categoryId\":1,\"name\":\"Toys\",\"description\":\"Games\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryId").value(4))
                .andExpect(jsonPath("$.name").value("Toys"));

        verify(categoryRepository).save(argThat(c -> c.getCategoryId() == 0
                && c.getName().equals("Toys") && c.getDescription().equals("Games")));
    }

    @Test
    public void updateCategory_shouldSave_nameAndDescription() throws Exception
    {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));
        when(categoryRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        mockMvc.perform(as("ROLE_ADMIN", put("/categories/1")).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.name").value("Toys"))
                .andExpect(jsonPath("$.description").value("Games"));
    }

    @Test
    public void updateCategory_shouldReturn404_whenCategoryIsMissing() throws Exception
    {
        mockMvc.perform(as("ROLE_ADMIN", put("/categories/9999")).content(BODY))
                .andExpect(status().isNotFound());

        verify(categoryRepository, never()).save(any());
    }

    @Test
    public void deleteCategory_shouldReturn204_andDelete() throws Exception
    {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));

        mockMvc.perform(as("ROLE_ADMIN", delete("/categories/1")))
                .andExpect(status().isNoContent());

        verify(categoryRepository).deleteById(1);
    }

    @Test
    public void deleteCategory_shouldReturn404_whenCategoryIsMissing() throws Exception
    {
        mockMvc.perform(as("ROLE_ADMIN", delete("/categories/9999")))
                .andExpect(status().isNotFound());

        verify(categoryRepository, never()).deleteById(anyInt());
    }

    @Test
    public void deleteCategory_shouldReturn409_whenCategoryHasProducts() throws Exception
    {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));
        when(productRepository.findByCategoryId(1)).thenReturn(List.of(new Product()));

        mockMvc.perform(as("ROLE_ADMIN", delete("/categories/1")))
                .andExpect(status().isConflict());

        verify(categoryRepository, never()).deleteById(anyInt());
    }

    @Test
    public void writes_shouldReturn403_forNonAdmins() throws Exception
    {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));

        mockMvc.perform(as("ROLE_USER", post("/categories")).content(BODY)).andExpect(status().isForbidden());
        mockMvc.perform(as("ROLE_USER", put("/categories/1")).content(BODY)).andExpect(status().isForbidden());
        mockMvc.perform(as("ROLE_USER", delete("/categories/1"))).andExpect(status().isForbidden());

        verify(categoryRepository, never()).save(any());
        verify(categoryRepository, never()).deleteById(anyInt());
    }

    @Test
    public void writes_shouldReturn401_whenLoggedOut() throws Exception
    {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));

        mockMvc.perform(post("/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/categories/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/categories/1"))
                .andExpect(status().isUnauthorized());

        verify(categoryRepository, never()).save(any());
        verify(categoryRepository, never()).deleteById(anyInt());
    }

    // sends the request with a token that belongs to a user with the given role
    private MockHttpServletRequestBuilder as(String role, MockHttpServletRequestBuilder request)
    {
        when(tokenProvider.validateToken("token")).thenReturn(true);
        when(tokenProvider.getAuthentication("token")).thenReturn(new UsernamePasswordAuthenticationToken(
                "someone", null, AuthorityUtils.createAuthorityList(role)));

        return request.header("Authorization", "Bearer token").contentType(MediaType.APPLICATION_JSON);
    }
}
