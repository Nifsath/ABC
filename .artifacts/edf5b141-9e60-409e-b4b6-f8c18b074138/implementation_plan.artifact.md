# Implementation Plan - Reset Registration Form

Add a "Reset" functionality to the registration form to allow users to clear all entered data.

## Proposed Changes

### [Component: Registration UI]

#### [MODIFY] [activity_register.xml](file:///C:/Users/Hp/Desktop/last%2/Project%2/app/src/main/res/layout/activity_register.xml)

- Add a new `MaterialButton` with ID `btnReset` below the `btnRegister` button.
- Style it differently (e.g., outlined or different color) to distinguish it from the main action.

### [Component: Registration Logic]

#### [MODIFY] [RegisterActivity.java](file:///C:/Users/Hp/Desktop/last%2/Project%2/app/src/main/java/com/example/handconnect/RegisterActivity.java)

- Declare a `Button btnReset` member variable.
- Initialize `btnReset` in `onCreate`.
- Implement a click listener for `btnReset` that:
    - Clears text from `etName`, `etEmail`, `etPassword`, and `etConfirmPassword`.
    - Clears any error messages on these fields using `setError(null)`.
    - Optionally resets focus to the first field (`etName`).

## Verification Plan

### Manual Verification
- Deploy the app and navigate to the Register page.
- Enter data into all fields (Username, Email, Password, Confirm Password).
- Click the "Reset" button.
- Verify that all fields are cleared and any error indicators are removed.
