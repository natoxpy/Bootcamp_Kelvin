package org.yearup.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest
{
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private final Product phone = product(1, "500.00", 1, "Black", true);
    private final Product laptop = product(2, "900.00", 1, "Gray", false);
    private final Product cable = product(3, "10.00", 1, "Black", false);
    private final Product shirt = product(4, "30.00", 2, "Black", false);

    @BeforeEach
    void setUp()
    {
        lenient().when(productRepository.findAll()).thenReturn(List.of(phone, laptop, cable, shirt));
        lenient().when(productRepository.findByCategoryId(1)).thenReturn(List.of(phone, laptop, cable));
    }

    @Test
    void searchWithoutFiltersReturnsEveryProduct()
    {
        assertEquals(List.of(phone, laptop, cable, shirt), productService.search(null, null, null, null));
    }

    @Test
    void searchByCategory()
    {
        assertEquals(List.of(phone, laptop, cable), productService.search(1, null, null, null));
    }

    @Test
    void searchByMinPriceIncludesTheLimit()
    {
        assertEquals(List.of(phone, laptop), productService.search(null, new BigDecimal("500"), null, null));
    }

    @Test
    void searchByMaxPriceIncludesTheLimit()
    {
        assertEquals(List.of(cable, shirt), productService.search(null, null, new BigDecimal("30"), null));
    }

    @Test
    void searchBySubCategoryIgnoresCase()
    {
        assertEquals(List.of(phone, cable, shirt), productService.search(null, null, null, "black"));
    }

    @Test
    void searchWithAllFilters()
    {
        assertEquals(List.of(cable),
                productService.search(1, new BigDecimal("5"), new BigDecimal("100"), "Black"));
    }

    private static Product product(int id, String price, int categoryId, String subCategory, boolean featured)
    {
        return new Product(id, "Product " + id, new BigDecimal(price), categoryId, "", subCategory, 50, featured, "");
    }
}
