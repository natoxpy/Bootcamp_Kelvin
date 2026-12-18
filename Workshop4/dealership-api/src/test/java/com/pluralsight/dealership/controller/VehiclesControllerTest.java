package com.pluralsight.dealership.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pluralsight.dealership.dto.VehicleRequest;
import com.pluralsight.dealership.dto.VehicleSearch;
import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.model.VehicleType;
import com.pluralsight.dealership.service.VehiclesService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(VehiclesController.class)
class VehiclesControllerTest {
    private static final Vehicle CIVIC =
            new Vehicle("44901", 2012, "Honda", "Civic", VehicleType.CAR, "Gray", 103221, new BigDecimal("6995.00"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private VehiclesService service;

    @Test
    void queryParametersBecomeTheSearch() throws Exception {
        VehicleSearch expected = new VehicleSearch(
                new BigDecimal("2000"), new BigDecimal("15000"), "Honda", null, null, null, null, null, 150000, "car");
        when(service.search(expected)).thenReturn(List.of(CIVIC));

        mvc.perform(get("/vehicles?minPrice=2000&maxPrice=15000&make=Honda&maxMiles=150000&type=car"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vin").value("44901"))
                .andExpect(jsonPath("$[0].type").value("CAR"))
                .andExpect(jsonPath("$[0].price").value(6995.00));
    }

    @Test
    void addingAVehicleAnswers201WithItsLocation() throws Exception {
        when(service.add(any(VehicleRequest.class))).thenReturn(CIVIC);

        mvc.perform(post("/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vin":"44901","year":2012,"make":"Honda","model":"Civic","type":"car",
                                 "color":"Gray","odometer":103221,"price":6995.00}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/vehicles/44901"));
    }

    @Test
    void anInvalidVehicleIsRejectedBeforeTheService() throws Exception {
        mvc.perform(post("/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vin":"A|B","year":-5,"make":"Ford","model":"T","type":"car",
                                 "color":"Red","odometer":-100,"price":-50}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "odometer: must be greater than or equal to 0; price: must be greater than 0; "
                                + "vin: must be letters and digits; year: must be greater than or equal to 1886"));

        verify(service, never()).add(any());
    }

    @Test
    void aNonNumericFilterIsA400() throws Exception {
        mvc.perform(get("/vehicles?minYear=abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("minYear: is not a valid value"));
    }

    @Test
    void anUnknownVinIsA404ProblemDetail() throws Exception {
        when(service.get("nope")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "No vehicle has VIN nope"));

        mvc.perform(get("/vehicles/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No vehicle has VIN nope"));
    }

    @Test
    void deletingAnswers204() throws Exception {
        mvc.perform(delete("/vehicles/44901")).andExpect(status().isNoContent());

        verify(service).delete(eq("44901"));
    }
}
