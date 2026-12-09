# PayLume diagrams

Use the focused diagrams below to understand one workflow at a time. The diagrams describe the current product behavior and clearly mark areas that are still planned.

| Diagram | What it explains |
| --- | --- |
| [Company registration and setup](company-registration-and-setup.md) | How a company becomes a workspace, verifies its owner, and adds its first team members |
| [Roles and access](roles-and-access.md) | The difference between Platform Owner and company roles, and each role's access |
| [Employee lifecycle](employee-lifecycle.md) | Hiring, onboarding, employment changes, leave of absence, offboarding, and rehire |
| [Leave approval](leave-approval.md) | How a leave request is reviewed and reflected in balances |
| [Payroll, attendance, and payslips](payroll-scope.md) | Monthly draft-to-paid payroll, attendance, payslip self-service, and statutory boundaries |
| [Feature tree](paylume-feature-tree.md) | The full capability tree and repository map |

## Role naming

The registration flow displays the first company account as **Company Owner**. The backend stores its permission role as `COMPANY_ADMIN`. **Platform Owner** is a separate account with platform-level access; it is not the owner of a customer's workspace.

## Implementation status

These are product diagrams, not a release timeline. The linked feature tree records what is implemented and what remains future scope. Payroll calculations now support a limited monthly workflow; statutory filing and remittance remain outside the product.
