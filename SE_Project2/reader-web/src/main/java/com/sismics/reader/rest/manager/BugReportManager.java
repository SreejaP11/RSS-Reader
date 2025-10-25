package com.sismics.reader.rest.manager;

import com.sismics.reader.rest.model.BugReport;
import com.sismics.reader.rest.observer.BugReportObserver;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BugReportManager {
    private static BugReportManager instance;
    private final Map<String, BugReport> bugReports;
    private final List<BugReportObserver> observers;

    private BugReportManager() {
        bugReports = new ConcurrentHashMap<>();
        observers = new ArrayList<>();
    }

    public static synchronized BugReportManager getInstance() {
        if (instance == null) {
            instance = new BugReportManager();
        }
        return instance;
    }

    public void addObserver(BugReportObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(BugReportObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(BugReport bugReport) {
        for (BugReportObserver observer : observers) {
            observer.onBugReported(bugReport);
        }
    }

    public BugReport createBugReport(String description, String userId) {
        String id = UUID.randomUUID().toString();
        BugReport bugReport = new BugReport(id, description, userId);
        bugReports.put(id, bugReport);
        notifyObservers(bugReport);
        return bugReport;
    }

    public boolean deleteBugReport(String id, String userId) {
        BugReport report = bugReports.get(id);
        if (report != null && report.getUserId().equals(userId)) {
            bugReports.remove(id);
            return true;
        }
        return false;
    }

    public boolean deleteBugReport(String id, String userId, boolean isAdmin) {
        BugReport report = bugReports.get(id);
        if (report != null && (report.getUserId().equals(userId) || isAdmin)) {
            bugReports.remove(id);
            return true;
        }
        return false;
    }

    public boolean resolveBugReport(String id) {
        BugReport report = bugReports.get(id);
        if (report != null) {
            report.setResolved(true);
            return true;
        }
        return false;
    }

    public List<BugReport> getAllBugReports() {
        return new ArrayList<>(bugReports.values());
    }

    public List<BugReport> getUserBugReports(String userId) {
        return bugReports.values().stream()
                .filter(report -> report.getUserId().equals(userId))
                .collect(java.util.stream.Collectors.toList());
    }
} 