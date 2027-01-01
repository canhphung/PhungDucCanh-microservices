package com.phcanh.returnservice.controller;

import com.phcanh.returnservice.exception.ConflictException;
import com.phcanh.returnservice.service.ReturnService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kiểm tra GlobalExceptionHandler trả đúng status + body {timestamp, status, message, errors?}. */
@WebMvcTest(value = ReturnController.class, properties = "config.optional=optional:")
class ReturnControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ReturnService service;

    @Test
    void invalidPageSizeIs400WithErrors() throws Exception {
        mvc.perform(get("/api/return-requests").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.size").exists());
    }

    @Test
    void missingCustomerIdIs400() throws Exception {
        mvc.perform(patch("/api/return-requests/1/cancel"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu tham số 'customerId'"));
    }

    @Test
    void conflictIs409WithMessage() throws Exception {
        when(service.receive(any())).thenThrow(new ConflictException("Yêu cầu ở trạng thái APPROVED"));
        mvc.perform(patch("/api/return-requests/1/receive"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Yêu cầu ở trạng thái APPROVED"));
    }

    @Test
    void unexpectedErrorIs500WithoutDetails() throws Exception {
        when(service.receive(any())).thenThrow(new IllegalStateException("Duplicate key 5"));
        mvc.perform(patch("/api/return-requests/1/receive"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Hệ thống đang gặp sự cố, vui lòng thử lại sau"));
    }

    @Test
    void unsupportedMethodIs405() throws Exception {
        mvc.perform(delete("/api/return-requests/1"))
                .andExpect(status().isMethodNotAllowed());
    }
}
