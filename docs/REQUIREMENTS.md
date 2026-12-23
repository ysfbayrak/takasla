# Requirements

Phase 1 defines the workflows. Phase 2 takes precedence where the reports differ.

| Requirements | Use cases | Acceptance criteria |
|---|---|---|
| FR1 | UC01 | Register, sign in, view profiles, inspect average ratings and access personal trade history. |
| FR2, FR7 | UC02, UC03 | Manage listings with up to five images. Search and filter active items by category and condition. Save favorites. |
| FR3, FR4, FR6 | UC04, UC05 | Exchange private messages. Propose one or more items per side and an optional signed cash difference. The sender can edit or cancel a pending offer. The receiver can accept, decline or ignore it. |
| FR5 | UC05 | Accept an offer atomically. Lock the listings, prevent overlapping active deals and cancel competing offers. |
| FR8, FR9 | UC06, UC07 | Both parties enter tracking numbers and confirm receipt. Each party can then submit one rating from 1 to 5 and an optional comment. |
| FR10 | UC08 | Administrators can remove listings, review reports and suspend accounts. Owners can remove their own active listings. |

Phase 2 requires 12 tables, eight secondary indexes, the user_ratings view, timestamped SQL logs, notifications and reports with exactly one target.

Passwords require hashing. The interface must support desktop and mobile browsers. The search target is two seconds under standard load. The workload remains undefined.

The platform excludes payment processing, carrier integration and automatic arbitration.
