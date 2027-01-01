package com.phcanh.paymentservice.controller;

import com.phcanh.paymentservice.dto.PageResponse;
import com.phcanh.paymentservice.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kiểm tra GlobalExceptionHandler trả đúng status + body {timestamp, status, message, errors?}. */
@WebMvcTest(value = PaymentController.class, properties = "config.optional=optional:")
class PaymentControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PaymentService service;

    @Test
    void searchReturnsPage() throws Exception {
        when(service.search(any(), any(), any(), any(), any(), any(), any(), eq(0), eq(20)))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));
        mvc.perform(get("/api/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void sizeOver100Is400() throws Exception {
        mvc.perform(get("/api/payments?size=101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"));
    }

    @Test
    void missingParamIs400() throws Exception {
        mvc.perform(post("/api/payments/1/simulate?success=true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu tham số 'customerId'"));
    }

    @Test
    void wrongMethodIs405() throws Exception {
        mvc.perform(delete("/api/payments/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void unexpectedErrorHidesDetail() throws Exception {
        when(service.search(any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new IllegalStateException("chi tiết nội bộ"));
        mvc.perform(get("/api/payments"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Hệ thống đang gặp sự cố, vui lòng thử lại sau"))
                .andExpect(content().string(not(containsString("chi tiết nội bộ"))));
    }
}
