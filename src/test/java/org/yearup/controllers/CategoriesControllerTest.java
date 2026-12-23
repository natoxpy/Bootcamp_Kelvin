package org.yearup.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoriesController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class,
        CategoryService.class, ProductService.class})
class CategoriesControllerTest
{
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
}
