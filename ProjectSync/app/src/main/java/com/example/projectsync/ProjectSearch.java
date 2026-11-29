package com.example.projectsync;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** The filters applied together to the projects already loaded by the feed. */
final class ProjectSearch {

    private final String keyword;
    private final String field;
    private final long earliestDate;

    ProjectSearch(String keyword, String field, int days, long now) {
        this.keyword = keyword.trim().toLowerCase(Locale.ROOT);
        this.field = field;
        earliestDate = days == 0 ? 0 : now - TimeUnit.DAYS.toMillis(days);
    }

    boolean isActive() {
        return !keyword.isEmpty() || !field.isEmpty() || earliestDate != 0;
    }

    boolean matches(Project project) {
        String title = project.getTitle() == null ? "" : project.getTitle();
        String description = project.getDesc() == null ? "" : project.getDesc();
        String searchableText = (title + " " + description).toLowerCase(Locale.ROOT);

        return searchableText.contains(keyword)
                && (field.isEmpty() || field.equalsIgnoreCase(project.getField()))
                && (earliestDate == 0 || project.getCreatedAt() >= earliestDate);
    }
}
