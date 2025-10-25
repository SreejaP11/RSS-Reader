package com.sismics.reader.rest.observer;

import com.sismics.reader.rest.model.BugReport;

public interface BugReportObserver {
    void onBugReported(BugReport bugReport);
} 