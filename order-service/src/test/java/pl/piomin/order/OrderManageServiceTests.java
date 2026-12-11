package pl.piomin.order;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pl.piomin.base.domain.Order;
import pl.piomin.order.service.OrderManageService;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderManageServiceTests {

    private final OrderManageService service = new OrderManageService();

    @ParameterizedTest(name = "payment={0}, stock={1} -> {2} (source={3})")
    @CsvSource(value = {
            "ACCEPT, ACCEPT, CONFIRMED, null",
            "REJECT, REJECT, REJECTED, null",
            "REJECT, ACCEPT, ROLLBACK, PAYMENT",
            "ACCEPT, REJECT, ROLLBACK, STOCK"
    }, nullValues = "null")
    void confirmShouldResolveFinalStatusOfSaga(String payment, String stock, String status, String source) {
        Order fromPayment = new Order(1L, 1L, 1L, 2, 200);
        fromPayment.setStatus(payment);
        Order fromStock = new Order(1L, 1L, 1L, 2, 200);
        fromStock.setStatus(stock);

        Order result = service.confirm(fromPayment, fromStock);

        assertEquals(1L, result.getId());
        assertEquals(status, result.getStatus());
        assertEquals(source, result.getSource());
    }
}
