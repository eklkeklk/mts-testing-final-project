package ru.mts.itmo.finalwork;
import java.util.List;
import java.util.Optional;

public interface OrderRepository {
    void insert(Order order);
    Optional<Order> find(String id);
    List<Order> list(String owner);
    boolean cancel(String id, String owner);
}
