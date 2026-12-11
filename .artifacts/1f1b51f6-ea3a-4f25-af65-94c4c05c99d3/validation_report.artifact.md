# Campus Lost & Found App - Comprehensive Validation Report

This report documents all data validation rules implemented across the application to ensure data integrity, security, and smooth user experience.

## Summary of Validation Rules (`ValidationUtils.kt`)

| Validation Helper | Rule & Regex / Pattern |
| :--- | :--- |
| **Student ID** | Exactly 7 numeric digits (`^\d{7}$`) |
| **Name** | 2 to 50 characters, letters and whitespace only |
| **Email** | Standard Android email pattern (`Patterns.EMAIL_ADDRESS`) |
| **Password** | Minimum 6 characters, containing at least one letter and one number |
| **Search Query** | Sanitized (max 50 chars, special SQL chars stripped) |

---

## Detailed Page-by-Page Validation Breakdown

### 1. Login Page (`LoginScreen.kt`)
- **Student ID Field**: Validates non-blank and strict 7-digit format (`ValidationUtils.isValidStudentId`). Shows error `"Invalid Student ID"` if invalid.
- **Password Field**: Validates non-blank.

### 2. Register Page (`RegisterScreen.kt`)
- **First & Last Name**: Validates non-blank and name format (`ValidationUtils.isValidName`).
- **Student ID**: Validates 7-digit format AND queries Supabase `student` table to **prevent duplicate registrations** of the same Student ID.
- **Email**: Validates email format (`ValidationUtils.isValidEmail`).
- **Password**: Validates minimum 6 chars, alphanumeric (`ValidationUtils.isValidPassword`).
- **Confirm Password**: Validates exact match with Password.
- **OTP Code**: Validates 6-digit match against generated in-app verification code.

### 3. Post Item Page (`PostItemScreen` in `FeedScreen.kt`)
- **Item Name**: Non-blank, max 100 characters.
- **Location Name**: Non-blank required field.
- **Description**: Optional, max 500 characters.
- **Category**: Selected from verified category dropdown options.

### 4. Homepage Search (`FeedScreen.kt`)
- **Search Bar**: Sanitizes queries (`ValidationUtils.sanitizeSearchQuery`) up to 50 characters, stripping special SQL characters to prevent injection.

### 5. Submit Claim Request Page (`SubmitClaimScreen` in `ClaimScreen.kt`)
- **Claim Description**: Non-blank required field, minimum 10 characters to ensure meaningful proof details.

### 6. Chat Message Input (`ChatDetailScreen` in `MessageScreen.kt`)
- **Message Input**: Trimmed non-blank check; prevents sending empty messages.

### 7. Profile - Edit Profile Page (`EditProfileScreen` in `ProfileScreen.kt`)
- **First & Last Name**: Validates name format.
- **Student ID**: Validates 7-digit format.
- **Email**: Validates email format.

### 8. Profile - Change Password Page (`ChangePasswordScreen` in `ProfileScreen.kt`)
- **Current Password**: Non-blank check.
- **New Password**: Validates minimum 6 chars, alphanumeric (`ValidationUtils.isValidPassword`).
