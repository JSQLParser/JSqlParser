/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.statement.select;


import java.io.Serializable;

public class WithIsolation implements Serializable {

    /** The locks DB2 takes and holds: USE AND KEEP ... LOCKS */
    public enum LockRequest {
        SHARE, UPDATE, EXCLUSIVE
    }

    private String isolation = "UR";
    private LockRequest lockRequest;

    public String getIsolation() {
        return this.isolation;
    }

    public void setIsolation(String s) {
        this.isolation = s;
    }

    public LockRequest getLockRequest() {
        return lockRequest;
    }

    public void setLockRequest(LockRequest lockRequest) {
        this.lockRequest = lockRequest;
    }

    public WithIsolation withLockRequest(LockRequest lockRequest) {
        this.setLockRequest(lockRequest);
        return this;
    }

    @Override
    public String toString() {
        return " WITH " + this.isolation
                + (lockRequest == null ? "" : " USE AND KEEP " + lockRequest + " LOCKS");
    }
}
