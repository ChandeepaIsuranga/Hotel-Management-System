package com.hotel.model;

/**
 * Interface defining financial calculation capabilities.
 * Demonstrates Polymorphism through Interface Contracts.
 * 
 * Contributed by: Member 3 (Reservation Management & Integration)
 */
public interface Billable {
    /**
     * Calculates the total amount for the service.
     * 
     * @param nights Number of nights
     * @param discountFraction Discount rate (e.g., 0.10 for 10% off)
     * @return Final payable amount
     */
    double calculateFinalTotal(int nights, double discountFraction);

    /**
     * Generates a concise financial breakdown summary.
     */
    String getInvoiceBreakdown();
}
