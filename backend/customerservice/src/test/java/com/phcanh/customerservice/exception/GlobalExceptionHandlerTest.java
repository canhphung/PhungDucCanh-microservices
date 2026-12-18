package com.phcanh.customerservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    @RestController
    static class ThrowController {
        @GetMapping("/t/{kind}")
        String t(@PathVariable String kind) {
            switch (kind) {
                case "bad" -> throw new BadRequestException("Sai dữ liệu");
                case "conflict" -> throw new ConflictException("Trùng");
                case "auth" -> throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
                case "ise" -> throw new IllegalStateException("internal detail");
                default -> throw new IllegalArgumentException("library detail");
            }
        }

        @GetMapping("/p")
        String p(@RequestParam int page) {
            return "ok";
        }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ThrowController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void businessExceptionsKeepMessageAndStatus() throws Exception {
        mvc.perform(get("/t/bad")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sai dữ liệu"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").exists());
        mvc.perform(get("/t/conflict")).andExpect(status().isConflict());
        mvc.perform(get("/t/auth")).andExpect(status().isUnauthorized());
    }

    @Test
    void genericExceptionsDoNotLeakMessage() throws Exception {
        for (String kind : new String[]{"ise", "iae"}) {
            mvc.perform(get("/t/" + kind)).andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.message").value("Hệ thống đang gặp sự cố, vui lòng thử lại sau"));
        }
    }

    @Test
    void frameworkErrorsUseSameShape() throws Exception {
        mvc.perform(get("/p")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu tham số 'page'"));
        mvc.perform(get("/p").param("page", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tham số 'page' không hợp lệ"));
        mvc.perform(post("/p")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Phương thức POST không được hỗ trợ cho đường dẫn này"));
    }
}
