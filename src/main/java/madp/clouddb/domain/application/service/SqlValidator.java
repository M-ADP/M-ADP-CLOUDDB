package madp.clouddb.domain.application.service;

import madp.clouddb.domain.exception.InvalidSqlException;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.regex.Pattern;

@Component
public class SqlValidator {

    private static final Set<String> ALLOWED_STATEMENTS = Set.of(
        "SELECT", "INSERT", "UPDATE", "DELETE"
    );

    private static final Set<String> BLOCKED_KEYWORDS = Set.of(
        "DROP", "CREATE", "ALTER", "TRUNCATE",
        "GRANT", "REVOKE", "EXECUTE", "EXEC",
        "INTO OUTFILE", "INTO DUMPFILE", "LOAD_FILE",
        "INFORMATION_SCHEMA", "PERFORMANCE_SCHEMA", "SYS",
        "MYSQL", "SHOW", "DESCRIBE", "EXPLAIN"
    );

    private static final Pattern SEMICOLON_PATTERN = Pattern.compile(";");
    private static final Pattern COMMENT_PATTERN = Pattern.compile(
        "(--.*$)|(/\\*.*?\\*/)",
        Pattern.MULTILINE | Pattern.DOTALL
    );
    private static final Pattern UNION_PATTERN = Pattern.compile(
        "\\bUNION\\b",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern INTO_PATTERN = Pattern.compile(
        "\\bINTO\\b",
        Pattern.CASE_INSENSITIVE
    );

    public void validate(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new InvalidSqlException("SQL 문이 비어 있습니다.");
        }

        String normalizedSql = normalizeSql(sql);

        validateNoMultipleStatements(normalizedSql);
        validateAllowedStatement(normalizedSql);
        validateNoBlockedKeywords(normalizedSql);
        validateNoDangerousPatterns(normalizedSql);
    }

    private String normalizeSql(String sql) {
        String result = COMMENT_PATTERN.matcher(sql).replaceAll("");
        result = result.trim();
        result = result.replaceAll("\\s+", " ");
        return result;
    }

    private void validateNoMultipleStatements(String sql) {
        if (SEMICOLON_PATTERN.matcher(sql).find()) {
            throw new InvalidSqlException("다중 SQL 문은 허용되지 않습니다.");
        }
    }

    private void validateAllowedStatement(String sql) {
        String upperSql = sql.toUpperCase();
        boolean isAllowed = ALLOWED_STATEMENTS.stream()
            .anyMatch(upperSql::startsWith);

        if (!isAllowed) {
            throw new InvalidSqlException(
                "허용되지 않는 SQL 문입니다. SELECT, INSERT, UPDATE, DELETE만 가능합니다."
            );
        }
    }

    private void validateNoBlockedKeywords(String sql) {
        String upperSql = sql.toUpperCase();
        for (String keyword : BLOCKED_KEYWORDS) {
            if (upperSql.contains(keyword)) {
                throw new InvalidSqlException("허용되지 않는 키워드가 포함되어 있습니다: " + keyword);
            }
        }
    }

    private void validateNoDangerousPatterns(String sql) {
        if (UNION_PATTERN.matcher(sql).find()) {
            throw new InvalidSqlException("UNION 문은 허용되지 않습니다.");
        }

        if (INTO_PATTERN.matcher(sql).find() && sql.toUpperCase().contains("SELECT")) {
            throw new InvalidSqlException("SELECT ... INTO 는 허용되지 않습니다.");
        }
    }
}
