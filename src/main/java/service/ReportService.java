package service;

import database.report.ReportDao;
import model.PlayerReportEntry;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ReportService {
    private static final ReportService INSTANCE = new ReportService(new ReportDao());

    private final ReportDao reportDao;

    public ReportService() {
        this(new ReportDao());
    }

    public ReportService(ReportDao reportDao) {
        this.reportDao = Objects.requireNonNull(reportDao);
    }

    public static ReportService getInstance() {
        return INSTANCE;
    }

    public List<PlayerReportEntry> getRecentReports(int limit) {
        return reportDao.findRecent(limit);
    }

    public Optional<PlayerReportEntry> findReport(long reportId) {
        return reportDao.findById(reportId);
    }

    public Optional<PlayerReportEntry> findLatestForTarget(String targetName) {
        return reportDao.findLatestForTargetName(targetName);
    }
}
