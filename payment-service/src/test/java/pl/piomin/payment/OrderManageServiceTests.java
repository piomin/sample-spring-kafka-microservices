package pl.piomin.payment;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import pl.piomin.base.domain.Order;
import pl.piomin.payment.domain.Customer;
import pl.piomin.payment.repository.CustomerRepository;
import pl.piomin.payment.service.OrderManageService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderManageServiceTests {

    private final CustomerRepository repository = mock(CustomerRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<Long, Order> template = mock(KafkaTemplate.class);
    private final OrderManageService service = new OrderManageService(repository, template);

    private Customer customer(int available, int reserved) {
        Customer c = new Customer(1L, "John Doe", available, reserved);
        when(repository.findById(1L)).thenReturn(Optional.of(c));
        return c;
    }

    private Order rollback(String source) {
        Order o = new Order(1L, 1L, 1L, 2, 300);
        o.setStatus("ROLLBACK");
        o.setSource(source);
        return o;
    }

    @Test
    void rollbackCausedByStockShouldReleaseReservedAmount() {
        Customer c = customer(700, 300);

        service.confirm(rollback("STOCK"));

        assertEquals(1000, c.getAmountAvailable());
        assertEquals(0, c.getAmountReserved());
        verify(repository).save(c);
    }

    @Test
    void rollbackCausedByPaymentItselfShouldNotTouchBalance() {
        // payment rejected the order, so nothing was reserved and there is nothing to release
        Customer c = customer(100, 0);

        service.confirm(rollback("PAYMENT"));

        assertEquals(100, c.getAmountAvailable());
        assertEquals(0, c.getAmountReserved());
        verify(repository, never()).save(any());
    }
}
