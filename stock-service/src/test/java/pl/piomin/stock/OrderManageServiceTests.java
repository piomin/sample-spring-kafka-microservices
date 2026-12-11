package pl.piomin.stock;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import pl.piomin.base.domain.Order;
import pl.piomin.stock.domain.Product;
import pl.piomin.stock.repository.ProductRepository;
import pl.piomin.stock.service.OrderManageService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderManageServiceTests {

    private final ProductRepository repository = mock(ProductRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<Long, Order> template = mock(KafkaTemplate.class);
    private final OrderManageService service = new OrderManageService(repository, template);

    private Product product(int available, int reserved) {
        Product p = new Product(1L, "Product1", available, reserved);
        when(repository.findById(1L)).thenReturn(Optional.of(p));
        return p;
    }

    private Order rollback(String source) {
        Order o = new Order(1L, 1L, 1L, 5, 500);
        o.setStatus("ROLLBACK");
        o.setSource(source);
        return o;
    }

    @Test
    void rollbackCausedByPaymentShouldReleaseReservedItems() {
        Product p = product(95, 5);

        service.confirm(rollback("PAYMENT"));

        assertEquals(100, p.getAvailableItems());
        assertEquals(0, p.getReservedItems());
        verify(repository).save(p);
    }

    @Test
    void rollbackCausedByStockItselfShouldNotTouchItems() {
        // stock rejected the order, so nothing was reserved and there is nothing to release
        Product p = product(3, 0);

        service.confirm(rollback("STOCK"));

        assertEquals(3, p.getAvailableItems());
        assertEquals(0, p.getReservedItems());
        verify(repository, never()).save(any());
    }
}
