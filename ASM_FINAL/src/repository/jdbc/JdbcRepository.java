package repository.jdbc;

import exception.DataAccessException;
import repository.GenericRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class JdbcRepository<T, ID> implements GenericRepository<T, ID> {
    protected final String table;
    protected final String idColumn;

    protected JdbcRepository(String table, String idColumn) {
        this.table = table;
        this.idColumn = idColumn;
    }

    protected abstract T mapRow(ResultSet rs) throws SQLException;

    @Override
    public List<T> findAll() {
        return query("SELECT * FROM " + table);
    }

    @Override
    public Optional<T> findById(ID id) {
        List<T> list = query("SELECT * FROM " + table + " WHERE " + idColumn + " = ?", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public boolean existsById(ID id) {
        return count("SELECT COUNT(*) FROM " + table + " WHERE " + idColumn + " = ?", id) > 0;
    }

    @Override
    public boolean deleteById(ID id) {
        return execute("DELETE FROM " + table + " WHERE " + idColumn + " = ?", id) > 0;
    }

    protected List<T> query(String sql, Object... params) {
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi truy vấn dữ liệu bảng " + table, e);
        }
    }

    protected long count(String sql, Object... params) {
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi đếm dữ liệu bảng " + table, e);
        }
    }

    protected int execute(String sql, Object... params) {
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Lỗi cập nhật dữ liệu bảng " + table, e);
        }
    }

    protected void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }
}