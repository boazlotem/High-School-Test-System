package il.cshaifasweng.OCSFMediatorExample.server.statistics;

import il.cshaifasweng.OCSFMediatorExample.entities.ReportRequest;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportResult;

/**
 * Produces one report. A new report type = one new implementation of this interface registered
 * in {@link StatisticsManager}; nothing else in the pipeline changes.
 * Returns null on failure, which the server reports to the client as a server error.
 */
public interface ReportGenerator
{
    ReportResult generate(ReportRequest request);
}