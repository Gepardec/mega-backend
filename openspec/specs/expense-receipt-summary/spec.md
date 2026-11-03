# expense-receipt-summary Specification

## Purpose

Summarises an employee's expense receipts for a payroll month, so the employee can check before month end that every receipt is booked with its attachment and paid the right way.

## Requirements

### Requirement: Receipt summary is queryable per employee for a payroll month
The system SHALL provide a receipt summary for a given employee and payroll month, derived from the receipts recorded in ZEP for that employee with a receipt date inside the month. The summary SHALL hold the total number of receipts, the number paid privately, and the number paid by the company. Receipts of other employees SHALL NOT be counted.

#### Scenario: Receipts are counted by payment method
- **WHEN** the employee has three receipts dated in the month, two paid privately and one paid by the company
- **THEN** the summary reports 3 receipts in total, 2 paid privately and 1 paid by the company

#### Scenario: Receipts outside the month or of other employees are ignored
- **WHEN** the employee has one receipt dated in the previous month and another employee has a receipt dated in the requested month
- **THEN** neither receipt is counted in the employee's summary for the requested month

#### Scenario: No receipts yields an all-zero summary
- **WHEN** the employee has no receipts in the month
- **THEN** the summary reports 0 receipts in total, 0 paid privately, 0 paid by the company, and no missing attachments

### Requirement: Receipts without a known private payment method count as company paid
The system SHALL count every receipt whose payment method is not the private payment method as paid by the company, so that the private and company counts always add up to the total.

#### Scenario: Unrecognised payment method counts as company paid
- **WHEN** the employee has one receipt in the month whose payment method is neither private nor company
- **THEN** the summary reports 1 receipt in total, 0 paid privately and 1 paid by the company

### Requirement: Receipt summary reports missing attachments
The summary SHALL report whether at least one of the counted receipts has no attachment. A receipt has no attachment when ZEP records no attachment file name for it, or when ZEP returns no attachment content for it.

#### Scenario: A receipt without attachment raises the flag
- **WHEN** the employee has two receipts in the month and one of them has no attachment
- **THEN** the summary reports that attachments are missing

#### Scenario: All receipts with attachments clear the flag
- **WHEN** every receipt of the employee in the month has an attachment
- **THEN** the summary reports that no attachments are missing

### Requirement: Receipt summary reports the company credit card flag
The summary SHALL report whether the employee holds a company credit card, as recorded in Personio. When Personio holds no record for the employee, the flag SHALL be reported as unknown rather than as false.

#### Scenario: Employee with a company credit card
- **WHEN** Personio records that the employee holds a company credit card
- **THEN** the summary reports that the employee has a company credit card

#### Scenario: Employee unknown to Personio
- **WHEN** Personio holds no record for the employee
- **THEN** the summary still reports the receipt counts and reports the company credit card flag as unknown

### Requirement: Receipt summary requires an employee active in the month
The system SHALL reject a receipt summary request for an employee who is not active in the requested payroll month as an unknown employee.

#### Scenario: Employee not active in the month
- **WHEN** a receipt summary is requested for an employee whose employment does not cover the requested month
- **THEN** the request fails as an unknown employee
