package dev.localcliagent.tool;

import java.sql.*;
import java.util.*;

public class DatabaseQueryTool implements BaseTool {

    private static final int MAX_ROWS = 100;

    private final String databasePath;

    public DatabaseQueryTool(String databasePath) {
        this.databasePath = (databasePath != null) ? databasePath : "";
    }

    @Override
    public String name() {
        return "database_query";
    }

    @Override
    public String description() {
        return "Execute a SQL query against a SQLite database and return the results as a formatted table.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "query", Map.of(
                                "type", "string",
                                "description", "The SQL query to execute"
                        ),
                        "database", Map.of(
                                "type", "string",
                                "description", "Optional database file path (overrides default)"
                        )
                ),
                "required", List.of("query")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String query = (String) arguments.get("query");
        if (query == null || query.isBlank()) {
            return "Error: 'query' parameter is required.";
        }

        String dbPath = (String) arguments.getOrDefault("database", null);
        if (dbPath == null || dbPath.isBlank()) {
            dbPath = databasePath;
        }

        String jdbcUrl = dbPath.isBlank()
                ? "jdbc:sqlite::memory:"
                : "jdbc:sqlite:" + dbPath;

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            conn.setAutoCommit(false);

            boolean isSelect = query.stripLeading().toUpperCase().startsWith("SELECT");

            if (isSelect) {
                return executeSelect(conn, query);
            } else {
                return executeUpdate(conn, query);
            }
        } catch (SQLException e) {
            return "SQL Error: " + e.getMessage();
        }
    }

    private String executeSelect(Connection conn, String query) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(query);
            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            List<String> columnNames = new ArrayList<>();
            for (int i = 1; i <= columnCount; i++) {
                columnNames.add(meta.getColumnLabel(i));
            }

            List<List<String>> rows = new ArrayList<>();
            int rowCount = 0;
            while (rs.next() && rowCount < MAX_ROWS) {
                List<String> row = new ArrayList<>();
                for (int i = 1; i <= columnCount; i++) {
                    String val = rs.getString(i);
                    row.add(val != null ? val : "NULL");
                }
                rows.add(row);
                rowCount++;
            }

            if (rows.isEmpty()) {
                return "Query returned 0 rows.";
            }

            return formatTable(columnNames, rows);
        }
    }

    private String executeUpdate(Connection conn, String query) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            int affected = stmt.executeUpdate(query);
            conn.commit();
            return "OK - " + affected + " row(s) affected.";
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        }
    }

    private String formatTable(List<String> columns, List<List<String>> rows) {
        int[] widths = new int[columns.size()];
        for (int i = 0; i < columns.size(); i++) {
            widths[i] = columns.get(i).length();
        }
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }

        StringBuilder sb = new StringBuilder();

        sb.append(formatRow(columns, widths)).append("\n");

        for (int w : widths) {
            sb.append("-".repeat(w + 2));
            sb.append("+");
        }
        sb.deleteCharAt(sb.length() - 1);
        sb.append("\n");

        for (List<String> row : rows) {
            sb.append(formatRow(row, widths)).append("\n");
        }

        sb.append("(").append(rows.size()).append(" row");
        if (rows.size() != 1) sb.append("s");
        sb.append(")");

        return sb.toString();
    }

    private String formatRow(List<String> values, int[] widths) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append("| ");
            sb.append(String.format(" %-" + widths[i] + "s ", values.get(i)));
        }
        return sb.toString().stripTrailing();
    }
}
