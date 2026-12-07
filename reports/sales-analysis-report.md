# Sales Data Analysis Report

Generated on: 2026-12-07

## Executive Summary

| Metric | Value |
| :--- | :--- |
| Total Transactions | 12 |
| Total Sales | INR 151,001.00 |
| Average Sale Amount | INR 12,583.42 |
| Population Standard Deviation (σ) | INR 12,395.97 |
| Highest Transaction | TXN-1001 | 27-Inch 4K Monitor (Electronics) | Qty: 2 | INR 49,000.00 | Date: 2026-12-06 |
| Lowest Transaction | TXN-1007 | Organic Basmati Rice 5kg (Groceries) | Qty: 3 | INR 2,160.00 | Date: 2026-11-30 |

## Top Products by Revenue

| Rank | Product ID | Product Name | Category | Units Sold | Orders | Total Revenue |
| :--- | :--- | :--- | :--- | ---: | ---: | ---: |
| 1 | P-101 | 27-Inch 4K Monitor | Electronics | 3 | 2 | INR 73,500.00 |
| 2 | P-102 | Mechanical Keyboard | Electronics | 5 | 2 | INR 21,000.00 |
| 3 | P-301 | Digital Air Fryer 4.5L | Home Appliances | 3 | 2 | INR 20,400.00 |
| 4 | P-601 | Adjustable Dumbbell Set | Fitness | 2 | 1 | INR 10,800.00 |
| 5 | P-103 | ANC Wireless Earbuds | Electronics | 3 | 1 | INR 9,897.00 |

## Category-Wise Sales Breakdown

| Category | Orders | Units Sold | Total Revenue | Average Sale | Revenue Share |
| :--- | ---: | ---: | ---: | ---: | ---: |
| Electronics | 5 | 11 | INR 104,397.00 | INR 20,879.40 | 69.14% |
| Home Appliances | 2 | 3 | INR 20,400.00 | INR 10,200.00 | 13.51% |
| Fitness | 1 | 2 | INR 10,800.00 | INR 10,800.00 | 7.15% |
| Clothing | 2 | 6 | INR 8,994.00 | INR 4,497.00 | 5.96% |
| Books | 1 | 5 | INR 4,250.00 | INR 4,250.00 | 2.81% |
| Groceries | 1 | 3 | INR 2,160.00 | INR 2,160.00 | 1.43% |

## Pareto 80/20 Revenue Concentration

Top **4 of 8 products (50.00%)** generate **INR 125,700.00 (83.24%)** of total sales revenue:

- **27-Inch 4K Monitor** (`P-101`): INR 73,500.00
- **Mechanical Keyboard** (`P-102`): INR 21,000.00
- **Digital Air Fryer 4.5L** (`P-301`): INR 20,400.00
- **Adjustable Dumbbell Set** (`P-601`): INR 10,800.00

## Statistical Anomalies (|Z-Score| >= 2.00, Population σ)

| Transaction ID | Product | Amount | Z-Score | Classification |
| :--- | :--- | ---: | ---: | :--- |
| TXN-1001 | 27-Inch 4K Monitor | INR 49,000.00 | 2.94 | HIGH_OUTLIER |

## Data Quality & Ingestion Audit

**Rejected Rows:** 2 (skipped safely without halting analysis)

| Line # | Validation Error | Raw Input |
| ---: | :--- | :--- |
| 14 | Quantity must be greater than zero | `TXN-BAD1,P-901,Corrupt Negative Qty Item,ELECTRONICS,-2,1500.00,2026-12-05` |
| 15 | Invalid date '05-12-2026' (expected YYYY-MM-DD) | `TXN-BAD2,P-902,Corrupt Date Book,BOOKS,1,450.00,05-12-2026` |
