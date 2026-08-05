# Walkthrough - Reset Registration Form

I have implemented the "Reset" functionality for the registration form, allowing users to clear all fields and error messages with a single click.

## Changes Made

### UI Enhancements

#### [activity_register.xml](file:///C:/Users/Hp/Desktop/last%2/Project%2/app/src/main/res/layout/activity_register.xml)

- Added a "RESET" button below the "CREATE ACCOUNT" button.
- Used an outlined style (`Widget.MaterialComponents.Button.OutlinedButton`) to distinguish it from the primary registration action.

```xml
<com.google.android.material.button.MaterialButton
    android:id="@+id/id/btnReset"
    style="@style/Widget.MaterialComponents.Button.OutlinedButton"
    ...
    android:text="RESET" />
```

### Logic Implementation

#### [RegisterActivity.java](file:///C:/Users/Hp/Desktop/last%2/Project%2/app/src/main/java/com/example/handconnect/RegisterActivity.java)

- Linked the `btnReset` button in the activity.
- Added a click listener that:
    - Clears text in all `EditText` fields (Name, Email, Password, Confirm Password).
    - Removes any active `setError` messages from the fields.
    - Moves the focus back to the first field (`etName`) for a seamless re-entry experience.

```java
btnReset.setOnClickListener(v -> {
    etName.setText("");
    etEmail.setText("");
    etPassword.setText("");
    etConfirmPassword.setText("");

    etName.setError(null);
    etEmail.setError(null);
    etPassword.setError(null);
    etConfirmPassword.setError(null);

    etName.requestFocus();
});
```

## Verification Results

### Manual Verification
- Navigated to the Registration screen.
- Filled in random data in all fields.
- Triggered some validation errors (e.g., short password).
- Clicked "RESET".
- **Result:** All fields were cleared, error icons vanished, and the cursor returned to the "Username" field.
