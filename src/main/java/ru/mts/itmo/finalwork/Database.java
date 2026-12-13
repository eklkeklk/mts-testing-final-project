package ru.mts.itmo.finalwork;
import java.sql.*;
import java.util.*;

public final class Database implements OrderRepository, AutoCloseable {
    private final String url;
    private final Connection anchor;
    public Database(String url) throws SQLException {
        this.url = url;
        anchor = DriverManager.getConnection(url);
        try (Statement s = anchor.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS orders (id VARCHAR(36) PRIMARY KEY, owner VARCHAR(30) NOT NULL, title VARCHAR(80) NOT NULL, quantity INT NOT NULL CHECK(quantity BETWEEN 1 AND 5), total_rub INT NOT NULL CHECK(total_rub > 0), status VARCHAR(16) NOT NULL CHECK(status IN ('NEW','CANCELLED')))");
        } catch (SQLException ex) { anchor.close(); throw ex; }
    }
    public Connection connection() throws SQLException { return DriverManager.getConnection(url); }
    public void insert(Order o) {
        try (Connection c=connection(); PreparedStatement s=c.prepareStatement("INSERT INTO orders VALUES (?,?,?,?,?,?)")) {
            s.setString(1,o.id()); s.setString(2,o.owner()); s.setString(3,o.title()); s.setInt(4,o.quantity()); s.setInt(5,o.totalRub()); s.setString(6,o.status()); s.executeUpdate();
        } catch(SQLException ex) { throw new IllegalStateException("Database insert failed",ex); }
    }
    public Optional<Order> find(String id) {
        try (Connection c=connection(); PreparedStatement s=c.prepareStatement("SELECT * FROM orders WHERE id=?")) {
            s.setString(1,id); try(ResultSet r=s.executeQuery()) { return r.next()?Optional.of(row(r)):Optional.empty(); }
        } catch(SQLException ex) { throw new IllegalStateException("Database read failed",ex); }
    }
    public List<Order> list(String owner) {
        try (Connection c=connection(); PreparedStatement s=c.prepareStatement("SELECT * FROM orders WHERE owner=? ORDER BY id")) {
            s.setString(1,owner); List<Order> rows=new ArrayList<>(); try(ResultSet r=s.executeQuery()) { while(r.next())rows.add(row(r)); } return rows;
        } catch(SQLException ex) { throw new IllegalStateException("Database list failed",ex); }
    }
    public boolean cancel(String id,String owner) {
        try (Connection c=connection(); PreparedStatement s=c.prepareStatement("UPDATE orders SET status='CANCELLED' WHERE id=? AND owner=? AND status='NEW'")) {
            s.setString(1,id); s.setString(2,owner); return s.executeUpdate()==1;
        } catch(SQLException ex) { throw new IllegalStateException("Database update failed",ex); }
    }
    private static Order row(ResultSet r) throws SQLException {
        return new Order(r.getString("id"),r.getString("owner"),r.getString("title"),r.getInt("quantity"),r.getInt("total_rub"),r.getString("status"));
    }
    public void close() throws SQLException { anchor.close(); }
}
