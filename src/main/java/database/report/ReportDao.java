package database.report;

import database.DaoException;
import model.PlayerReportEntry;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.JdbiException;
import tools.DatabaseConnection;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class ReportDao {
    private final Supplier<Handle> handleSupplier;

    public ReportDao() {
        this(DatabaseConnection::getHandle);
    }

    ReportDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = handleSupplier;
    }

    public List<PlayerReportEntry> findRecent(int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Report limit must be between 1 and 100");
        }

        try (Handle handle = handleSupplier.get()) {
            return handle.createQuery("""
                            SELECT reports.id,
                                   reports.reporttime,
                                   reports.reporterid,
                                   reporter.name AS reporter_name,
                                   reports.victimid,
                                   victim.name AS victim_name,
                                   reports.reason,
                                   reports.description
                            FROM reports
                            LEFT JOIN characters reporter ON reporter.id = reports.reporterid
                            LEFT JOIN characters victim ON victim.id = reports.victimid
                            ORDER BY reports.reporttime DESC, reports.id DESC
                            LIMIT :limit
                            """)
                    .bind("limit", limit)
                    .map((rs, ctx) -> new PlayerReportEntry(
                            rs.getLong("id"),
                            rs.getTimestamp("reporttime").toInstant(),
                            rs.getInt("reporterid"),
                            rs.getString("reporter_name"),
                            rs.getInt("victimid"),
                            rs.getString("victim_name"),
                            rs.getInt("reason"),
                            rs.getString("description")))
                    .list();
        } catch (JdbiException e) {
            throw new DaoException("Failed to load player reports", e);
        }
    }

    public Optional<PlayerReportEntry> findById(long reportId) {
        if (reportId < 1) {
            return Optional.empty();
        }
        try (Handle handle = handleSupplier.get()) {
            return baseQuery(handle, "WHERE reports.id = :reportId")
                    .bind("reportId", reportId)
                    .map(ReportDao::mapReport)
                    .findOne();
        } catch (JdbiException e) {
            throw new DaoException("Failed to load player report", e);
        }
    }

    public Optional<PlayerReportEntry> findLatestForTargetName(String targetName) {
        if (targetName == null || targetName.isBlank()) {
            return Optional.empty();
        }
        try (Handle handle = handleSupplier.get()) {
            return baseQuery(handle, "WHERE LOWER(victim.name) = LOWER(:targetName)")
                    .bind("targetName", targetName.trim())
                    .map(ReportDao::mapReport)
                    .findOne();
        } catch (JdbiException e) {
            throw new DaoException("Failed to load player report by target", e);
        }
    }

    private static org.jdbi.v3.core.statement.Query baseQuery(Handle handle, String predicate) {
        return handle.createQuery("""
                SELECT reports.id,
                       reports.reporttime,
                       reports.reporterid,
                       reporter.name AS reporter_name,
                       reports.victimid,
                       victim.name AS victim_name,
                       reports.reason,
                       reports.description
                FROM reports
                LEFT JOIN characters reporter ON reporter.id = reports.reporterid
                LEFT JOIN characters victim ON victim.id = reports.victimid
                %s
                ORDER BY reports.reporttime DESC, reports.id DESC
                LIMIT 1
                """.formatted(predicate));
    }

    private static PlayerReportEntry mapReport(java.sql.ResultSet rs,
                                               org.jdbi.v3.core.statement.StatementContext context)
            throws java.sql.SQLException {
        return new PlayerReportEntry(
                rs.getLong("id"),
                rs.getTimestamp("reporttime").toInstant(),
                rs.getInt("reporterid"),
                rs.getString("reporter_name"),
                rs.getInt("victimid"),
                rs.getString("victim_name"),
                rs.getInt("reason"),
                rs.getString("description"));
    }
}
