# Financial workflow API security note

The Revenue confirmation, Operating Expense confirmation and shared allocation decision endpoints, and Financial Plan approval endpoint, are currently unauthenticated and have no role checks. They are intended only for the local/demo MVP. Do not expose this API to untrusted users or a public network until authentication and authorization have been designed and implemented.

These operations call the existing domain services. Import batch confirmation remains a separate operation: it creates pending financial records and does not itself confirm Revenue or Operating Expenses.
