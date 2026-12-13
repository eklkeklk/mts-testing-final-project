package ru.mts.itmo.finalwork;
import java.util.UUID;

public final class OrderService {
    private final OrderRepository repository;
    public OrderService(OrderRepository repository) { this.repository = repository; }
    public static int totalRub(int quantity) {
        if (quantity < 1 || quantity > 5) throw new IllegalArgumentException("Количество: целое число от 1 до 5");
        return quantity * 1000 * (quantity >= 3 ? 90 : 100) / 100;
    }
    public Order create(String owner, String title, Integer quantity) {
        if (title == null || title.strip().isEmpty() || title.strip().length() > 80)
            throw new IllegalArgumentException("Название: от 1 до 80 символов после удаления пробелов по краям");
        if (quantity == null) throw new IllegalArgumentException("Количество обязательно");
        int total = totalRub(quantity);
        Order order = new Order(UUID.randomUUID().toString(), owner, title.strip(), quantity, total, "NEW");
        repository.insert(order);
        return order;
    }
    public Order read(String owner, String id) {
        Order order = repository.find(id).orElseThrow(() -> new Problem(404, "NOT_FOUND", "Заказ не найден"));
        if (!order.owner().equals(owner)) throw new Problem(403, "FORBIDDEN", "Нет доступа к заказу");
        return order;
    }
    public Order cancel(String owner, String id) {
        read(owner, id);
        if (!repository.cancel(id, owner)) throw new Problem(409, "ALREADY_CANCELLED", "Заказ уже отменён");
        return read(owner, id);
    }
    public static final class Problem extends RuntimeException {
        public final int status;
        public final String code;
        public Problem(int status, String code, String message) { super(message); this.status=status; this.code=code; }
    }
}
