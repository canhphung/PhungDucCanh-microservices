package com.phcanh.inventoryservice.controller;

import com.phcanh.inventoryservice.client.ProductClient;
import com.phcanh.inventoryservice.entity.StockTransaction;
import com.phcanh.inventoryservice.entity.TransactionType;
import com.phcanh.inventoryservice.exception.GlobalExceptionHandler;
import com.phcanh.inventoryservice.repository.StockRepository;
import com.phcanh.inventoryservice.repository.StockTransactionRepository;
import com.phcanh.inventoryservice.service.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kiểm tra phân trang lịch sử kho và GlobalExceptionHandler (không cần DB). */
class StockControllerTest {

    private StockRepository stockRepository;
    private StockTransactionRepository transactionRepository;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        stockRepository = mock(StockRepository.class);
        transactionRepository = mock(StockTransactionRepository.class);
        StockService service = new StockService(stockRepository, transactionRepository, mock(ProductClient.class));
        mvc = MockMvcBuilders.standaloneSetup(new StockController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void transactionsReturnsPage() throws Exception {
        StockTransaction t = new StockTransaction();
        t.setId(7L);
        t.setVariantId(1L);
        t.setType(TransactionType.IMPORT);
        t.setQuantity(3);
        when(transactionRepository.search(any(), any(), any(), any(), any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(List.of(t), inv.getArgument(4, Pageable.class), 31));

        mvc.perform(get("/api/stocks/transactions").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(31))
                .andExpect(jsonPath("$.totalPages").value(4));
    }

    @Test
    void transactionsRejectsFromAfterTo() throws Exception {
        mvc.perform(get("/api/stocks/transactions").param("from", "2026-02-01").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Ngày bắt đầu phải trước ngày kết thúc"));
    }

    @Test
    void missingParamGives400WithMessage() throws Exception {
        mvc.perform(patch("/api/stocks/1/threshold"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu tham số 'value'"));
    }

    @Test
    void tooManyVariantIdsGives400() throws Exception {
        String ids = IntStream.rangeClosed(1, 101).mapToObj(String::valueOf).collect(Collectors.joining(","));
        mvc.perform(get("/api/stocks/availability").param("variantIds", ids))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tối đa 100 biến thể mỗi lần"));
    }

    @Test
    void unexpectedErrorHidesDetails() throws Exception {
        when(stockRepository.search(any(), anyBoolean(), any())).thenThrow(new IllegalStateException("chi tiết nội bộ"));
        mvc.perform(get("/api/stocks"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Hệ thống đang gặp sự cố, vui lòng thử lại sau"));
    }
}
