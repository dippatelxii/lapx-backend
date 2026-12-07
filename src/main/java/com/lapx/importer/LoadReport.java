package com.lapx.importer;

/** Result of loading a merged CSV into the laptops table. */
public record LoadReport(String file, boolean replace, int rows, int inserted, int updated, long deletedBefore,
                         long laptopsInDb, long durationMs) {

    public String toText() {
        return String.format("""

                ==================== LapX database load ====================
                File:          %s
                Mode:          %s
                Rows in file:  %d
                Inserted:      %d
                Updated:       %d (product URL already in the database)
                %sLaptops in DB: %d
                Took:          %.1f s
                ============================================================
                """, file, replace ? "replace (table emptied first)" : "upsert", rows, inserted, updated,
                replace ? String.format("Deleted first: %d%n", deletedBefore) : "", laptopsInDb, durationMs / 1000.0);
    }
}
