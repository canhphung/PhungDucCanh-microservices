package com.phcanh.orderservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    @RestController
    static class Dummy {
        @GetMapping("/conflict")
        void conflict() { throw new ConflictException("Không thể chuyển đơn"); }

        @GetMapping("/bad")
        void bad() { throw new BadRequestException("Sai dữ liệu"); }

        @GetMapping("/illegal")
        void illegal() { throw new IllegalStateException("chi tiết nội bộ"); }

        @GetMapping("/empty")
        void empty() { throw new BadGatewayException("Product Service trả về dữ liệu rỗng"); }

        @GetMapping("/param")
        void param(@RequestParam Long status) { }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new Dummy())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void mapsBusinessExceptions() throws Exception {
        mvc.perform(get("/conflict")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409))).andExpect(jsonPath("$.message", is("Không thể chuyển đơn")));
        mvc.perform(get("/bad")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", is("Sai dữ liệu")));
        mvc.perform(get("/empty")).andExpect(status().isBadGateway());
    }

    @Test
    void hidesUnexpectedErrors() throws Exception {
        mvc.perform(get("/illegal")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message", is("Hệ thống đang gặp sự cố, vui lòng thử lại sau")));
    }

    @Test
    void mapsFrameworkErrors() throws Exception {
        mvc.perform(get("/param")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Thiếu tham số 'status'")));
        mvc.perform(get("/param").param("status", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Tham số 'status' không hợp lệ")));
        mvc.perform(post("/bad")).andExpect(status().isMethodNotAllowed());
    }
}
