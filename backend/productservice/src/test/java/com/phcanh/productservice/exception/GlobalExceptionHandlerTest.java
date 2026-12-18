package com.phcanh.productservice.exception;

import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    @RestController
    static class DemoController {
        @GetMapping("/bad")
        void bad() { throw new BadRequestException("Sai dữ liệu"); }

        @GetMapping("/conflict")
        void conflict() { throw new ConflictException("Trùng"); }

        @GetMapping("/gateway")
        void gateway() { throw new BadGatewayException("Order Service trả về dữ liệu rỗng"); }

        // IllegalArgumentException từ thư viện không được lộ message
        @GetMapping("/illegal")
        void illegal() { throw new IllegalArgumentException("chi tiết nội bộ"); }

        @GetMapping("/param")
        void param(@RequestParam @Positive Long id) {}
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new DemoController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void traDungStatusVaMessage() throws Exception {
        mvc.perform(get("/bad")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sai dữ liệu"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").exists());
        mvc.perform(get("/conflict")).andExpect(status().isConflict());
        mvc.perform(get("/gateway")).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Order Service trả về dữ liệu rỗng"));
    }

    @Test
    void loiChungTra500KhongLoChiTiet() throws Exception {
        mvc.perform(get("/illegal")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Hệ thống đang gặp sự cố, vui lòng thử lại sau"));
    }

    @Test
    void loiThamSoVaPhuongThuc() throws Exception {
        mvc.perform(get("/param")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu tham số 'id'"));
        mvc.perform(get("/param").param("id", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tham số 'id' không hợp lệ"));
        mvc.perform(get("/param").param("id", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
        mvc.perform(post("/bad")).andExpect(status().isMethodNotAllowed());
    }
}
