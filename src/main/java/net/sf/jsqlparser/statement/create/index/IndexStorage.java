/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2026 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.create.index;

import java.io.Serializable;

/** Where and how the index is stored. */
public final class IndexStorage implements Serializable {
    /**
     * The keyword the statement writes. DBMSs do not agree on what it does: SQL Server stores the
     * rows in key order, Db2 only places new rows near that order.
     */
    public enum Clustering {
        UNSPECIFIED, CLUSTERED, NONCLUSTERED
    }

    private final Clustering clustering;
    private final String locationKind;
    private final String locationName;

    IndexStorage(Clustering clustering, String locationKind, String locationName) {
        this.clustering = clustering;
        this.locationKind = locationKind;
        this.locationName = locationName;
    }

    public Clustering getClustering() {
        return clustering;
    }

    /** What the location names, such as TABLESPACE; null when no location is given. */
    public String getLocationKind() {
        return locationKind;
    }

    public String getLocationName() {
        return locationName;
    }

    public boolean isUnspecified() {
        return clustering == Clustering.UNSPECIFIED && locationName == null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        if (clustering != Clustering.UNSPECIFIED) {
            sb.append(clustering);
        }
        if (locationName != null) {
            sb.append(sb.length() > 0 ? " " : "").append(locationKind).append(':')
                    .append(locationName);
        }
        return sb.toString();
    }
}
