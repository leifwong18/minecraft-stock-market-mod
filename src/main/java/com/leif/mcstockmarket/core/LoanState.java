package com.leif.mcstockmarket.core;

public class LoanState {
    private double principal;
    private double accruedInterest;
    private long borrowedTick;
    private long dueTick;
    private long lastInterestDay;
    private long overdueSinceTick;
    private long lastCollectorTick;

    public LoanState() {
        this.principal = 0.0;
        this.accruedInterest = 0.0;
        this.borrowedTick = 0L;
        this.dueTick = 0L;
        this.lastInterestDay = -1L;
        this.overdueSinceTick = -1L;
        this.lastCollectorTick = 0L;
    }

    public double getPrincipal() {
        return principal;
    }

    public void setPrincipal(double principal) {
        this.principal = Math.max(0.0, Double.isFinite(principal) ? principal : 0.0);
    }

    public double getAccruedInterest() {
        return accruedInterest;
    }

    public void setAccruedInterest(double accruedInterest) {
        this.accruedInterest = Math.max(0.0, Double.isFinite(accruedInterest) ? accruedInterest : 0.0);
    }

    public double getTotalDebt() {
        return principal + accruedInterest;
    }

    public boolean hasDebt() {
        return getTotalDebt() > 0.01;
    }

    public long getBorrowedTick() {
        return borrowedTick;
    }

    public void setBorrowedTick(long borrowedTick) {
        this.borrowedTick = borrowedTick;
    }

    public long getDueTick() {
        return dueTick;
    }

    public void setDueTick(long dueTick) {
        this.dueTick = dueTick;
    }

    public long getLastInterestDay() {
        return lastInterestDay;
    }

    public void setLastInterestDay(long lastInterestDay) {
        this.lastInterestDay = lastInterestDay;
    }

    public long getOverdueSinceTick() {
        return overdueSinceTick;
    }

    public void setOverdueSinceTick(long overdueSinceTick) {
        this.overdueSinceTick = overdueSinceTick;
    }

    public long getLastCollectorTick() {
        return lastCollectorTick;
    }

    public void setLastCollectorTick(long lastCollectorTick) {
        this.lastCollectorTick = lastCollectorTick;
    }

    public boolean isOverdue(long currentTick) {
        return hasDebt() && dueTick > 0L && currentTick >= dueTick;
    }

    public void clear() {
        this.principal = 0.0;
        this.accruedInterest = 0.0;
        this.borrowedTick = 0L;
        this.dueTick = 0L;
        this.lastInterestDay = -1L;
        this.overdueSinceTick = -1L;
        this.lastCollectorTick = 0L;
    }

    /**
     * Pays down accrued interest first, then principal. Returns actual amount paid.
     */
    public double applyPayment(double amount) {
        if (amount <= 0.0 || !hasDebt()) {
            return 0.0;
        }
        double remaining = amount;
        double paid = 0.0;
        if (accruedInterest > 0.0) {
            double p = Math.min(remaining, accruedInterest);
            accruedInterest -= p;
            remaining -= p;
            paid += p;
        }
        if (remaining > 0.0 && principal > 0.0) {
            double p = Math.min(remaining, principal);
            principal -= p;
            remaining -= p;
            paid += p;
        }
        if (!hasDebt()) {
            clear();
        }
        return paid;
    }
}
