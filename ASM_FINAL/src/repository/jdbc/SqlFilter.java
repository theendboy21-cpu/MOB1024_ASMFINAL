package repository.jdbc;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqlFilter {
    private final List<String> clauses = new ArrayList<>();
    private final List<Object> params = new ArrayList<>();

    public SqlFilter add(String clause, Object... values) {
        clauses.add(clause);
        for (Object v : values) {
            params.add(v);
        }
        return this;
    }

    public String whereClause() {
        return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
    }

    public List<Object> params() {
        return params;
    }

    public int bind(PreparedStatement ps, int startIndex) throws SQLException {
        int idx = startIndex;
        for (Object p : params) {
            ps.setObject(idx++, p);
        }
        return idx;
    }
}