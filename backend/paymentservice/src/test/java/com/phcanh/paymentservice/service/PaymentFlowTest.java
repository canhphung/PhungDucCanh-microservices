package com.phcanh.paymentservice.service;

import com.phcanh.paymentservice.client.OrderClient;
import com.phcanh.paymentservice.dto.OrderSummary;
import com.phcanh.paymentservice.dto.PaymentRequest;
import com.phcanh.paymentservice.entity.Payment;
import com.phcanh.paymentservice.entity.PaymentMethod;
import com.phcanh.paymentservice.entity.PaymentStatus;
import com.phcanh.paymentservice.entity.RefundSource;
import com.phcanh.paymentservice.exception.BadRequestException;
import com.phcanh.paymentservice.exception.ConflictException;
import com.phcanh.paymentservice.repository.PaymentRepository;
import com.phcanh.paymentservice.repository.RefundRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentFlowTest {

    private final PaymentRepository repository = mock(PaymentRepository.class);
    private final RefundRepository refundRepository = mock(RefundRepository.class);
    private final RefundService refundService = mock(RefundService.class);
    private final OrderClient orderClient = mock(OrderClient.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final PaymentService service = new PaymentService(repository, refundRepository, refundService, orderClient, tx);

    PaymentFlowTest() {
        when(tx.execute(any())).thenAnswer(i -> ((TransactionCallback<?>) i.getArgument(0)).doInTransaction(null));
    }

    private void orderIs(String status, PaymentMethod method) {
        when(orderClient.get(10L)).thenReturn(new OrderSummary(10L, 5L, status, BigDecimal.valueOf(1000), method,
                LocalDateTime.now(), null));
    }

    private Payment payment(PaymentMethod method, PaymentStatus status) {
        Payment p = new Payment();
        p.setId(1L);
        p.setOrderId(10L);
        p.setCustomerId(5L);
        p.setMethod(method);
        p.setStatus(status);
        p.setAmount(BigDecimal.valueOf(1000));
        when(repository.findById(1L)).thenReturn(Optional.of(p));
        when(repository.lockById(1L)).thenReturn(Optional.of(p));
        return p;
    }

    @Test
    void codPaymentIsOnlyCreatedWhenShipping() {
        orderIs("PENDING", PaymentMethod.COD);
        assertThrows(BadRequestException.class, () -> service.create(new PaymentRequest(10L, 5L)));
    }

    @Test
    void codOfCancelledOrderCannotBeConfirmed() {
        Payment p = payment(PaymentMethod.COD, PaymentStatus.PENDING);
        orderIs("CANCELLED", PaymentMethod.COD);
        assertThrows(ConflictException.class, () -> service.confirm(1L, null));
        assertEquals(PaymentStatus.PENDING, p.getStatus());
    }

    @Test
    void codOfShippingOrderIsConfirmed() {
        Payment p = payment(PaymentMethod.COD, PaymentStatus.PENDING);
        orderIs("SHIPPING", PaymentMethod.COD);
        service.confirm(1L, null);
        assertEquals(PaymentStatus.PAID, p.getStatus());
    }

    @Test
    void lateTransferForDeletedOrderIsPaidAndRefunded() {
        Payment p = payment(PaymentMethod.BANK_TRANSFER, PaymentStatus.EXPIRED);
        doThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", null, null, null))
                .when(orderClient).paid(eq(10L), anyLong(), any());
        when(refundRepository.findByOrderIdAndSource(10L, RefundSource.ORDER_CANCEL)).thenReturn(Optional.empty());
        service.confirm(1L, null);
        assertEquals(PaymentStatus.PAID, p.getStatus());
        verify(refundService).add(eq(p), eq(RefundSource.ORDER_CANCEL), any(), eq(BigDecimal.valueOf(1000)), any());
    }
}
