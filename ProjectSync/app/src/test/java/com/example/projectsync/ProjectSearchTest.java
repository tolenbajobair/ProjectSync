package com.example.projectsync;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProjectSearchTest {

    private static final long NOW = 1_800_000_000_000L;

    @Test
    public void noFiltersIncludesProjectsWithoutCategory() {
        ProjectSearch search = new ProjectSearch(" ", "", 0, NOW);

        assertFalse(search.isActive());
        assertTrue(search.matches(new Project()));
    }

    @Test
    public void keywordMatchesTitleOrDescriptionIgnoringCase() {
        ProjectSearch search = new ProjectSearch(" SENSOR ", "", 0, NOW);

        assertTrue(search.matches(project("Sensor", "Garden", "Technology", NOW)));
        assertTrue(search.matches(project("Garden", "Moisture sensor", "Technology", NOW)));
        assertFalse(search.matches(project("Garden", "Plant care", "Technology", NOW)));
    }

    @Test
    public void categoryAndDateMustBothMatchKeyword() {
        long cutoff = NOW - TimeUnit.DAYS.toMillis(7);
        ProjectSearch search = new ProjectSearch("sensor", "Health", 7, NOW);

        assertTrue(search.matches(project("Sensor", "", "health", cutoff)));
        assertFalse(search.matches(project("Sensor", "", "Health", cutoff - 1)));
        assertFalse(search.matches(project("Sensor", "", "Health Technology", NOW)));
        assertFalse(search.matches(project("Sensor", "", null, NOW)));
        assertFalse(search.matches(project("Screener", "", "Health", NOW)));
    }

    private Project project(String title, String description, String field, long createdAt) {
        return new Project(title, description, field, "author", "Name", createdAt, false);
    }
}
