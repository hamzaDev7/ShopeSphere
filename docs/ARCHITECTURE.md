# ShopSphere Multi-Vendor Marketplace Architecture

## 1. Platform Overview
**ShopSphere** is a multi-vendor eCommerce marketplace built with Kotlin, Jetpack Compose (Material Design 3), Firebase Authentication (Google Sign-In via Credential Manager), and Cloud Firestore (`ai-studio-android-606c8fe1-767c-431b-a7f6-3ab8a677f357`). Default localization is Pakistan (**PKR / Rs**, English).

## 2. Role-Based Workspaces
- **Customer**: Home discovery, category & search catalog, product details with size/color variants and verified reviews, vendor storefronts, vendor-grouped cart with coupons, checkout with Pakistan shipping addresses & COD/JazzCash/Easypaisa selection, multi-vendor order tracking timeline, wishlist, and profile.
- **Vendor**: Seller onboarding application, KPI dashboard, product catalog CRUD (using the zero-permission Android Photo Picker), order fulfillment queue with courier tracking numbers, immutable financial ledger, and payout request management.
- **Admin**: Bootstrapped via verified administrator email or `/admins/{uid}` document. Provides GMV & commission analytics, sales trend visualization, seller approval & commission rate control, Fixoria-style inventory health & product moderation, order oversight, payout settlement with bank IBFT reference codes, platform settings, immutable audit logs, and one-tap demo catalog seeding.

## 3. Atomic Multi-Vendor Order Splitting & Ledger Invariants
When a customer places a cart order containing products from $N$ distinct vendors, `MarketplaceRepository.placeMultiVendorOrder` executes an atomic Firestore transaction:
1. Verifies live product availability and decrements `stock` on every purchased product document.
2. Creates one parent `/orders/{orderId}` document summarizing subtotal, coupon discount, shipping, and grand total.
3. Splits items by `vendorId` and creates one `/vendor_orders/{subOrderId}` document per seller with pro-rated discounts, per-vendor shipping fees, commission percentage snapshot, `commissionPkr`, and `vendorNetPkr`.
4. Appends an immutable `SALE_CREDIT` record to `/ledger_entries/{entryId}` per vendor order.
5. Clears purchased items from `/users/{uid}/cart`.

## 4. Security & Zero-Trust Firestore Rules
- All collections enforce authentication (`isSignedIn()`), ownership checks, field-level schema validation (`isValid[Entity]`), and immutable audit/ledger constraints (`allow update, delete: if false` on `ledger_entries` and `audit_logs`).
- Customers cannot self-escalate `role` on `/users/{uid}` or mutate vendor financial fields.
- Terminal order states (`DELIVERED`, `CANCELLED`, `REFUNDED`) are locked against unauthorized client transitions.

## 5. Payment Gateway Integration Interface (Pakistan)
- **Cash on Delivery (COD)**: Supported end-to-end immediately (`paymentStatus = PENDING_COD`, `orderStatus = PENDING_CONFIRMATION`).
- **JazzCash & Easypaisa**: Never store merchant secrets or HMAC keys in the Android client. Orders placed via JazzCash or Easypaisa are recorded with `paymentStatus = PENDING_VERIFICATION` until a backend webhook (e.g., Cloud Functions for Firebase) verifies the signed merchant IPN callback and updates `paymentStatus = PAID` using Firebase Admin SDK.
