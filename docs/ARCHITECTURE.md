# ShopSphere Customer App & Companion Ecosystem Architecture

## 1. Two-App Architecture (Shared Cloud Firestore Backend)
ShopSphere is designed as a clean two-app ecosystem backed by the same Firebase project (`gen-lang-client-0323099982`) and named Cloud Firestore database (`ai-studio-android-606c8fe1-767c-431b-a7f6-3ab8a677f357`):

1. **ShopSphere Customer App (This App)**:
   - Sign In & Create Account onboarding with Google Sign-In via Jetpack Credential Manager.
   - Multi-vendor discovery, search/filter, product details, vendor storefronts, cart grouped by store, coupons, checkout (PKR, COD / JazzCash / Easypaisa), live split-order tracking, and synced wishlist.
   - **Build Your Store**: Customers can submit a storefront application (store name, category, city/province, description, phone, and store logo) directly from this app and track its approval status.
   - **Account & Transparency**: Full Settings hub, Update Profile with zero-permission profile photo upload, Collected Information data transparency & clipboard summary, Help & Support with live Firestore tickets, Terms & Conditions, and Privacy Policy.
2. **ShopSphere Seller & Admin Companion App (Upcoming Separate App)**:
   - Connects to the same Firestore database (`ai-studio-android-606c8fe1-767c-431b-a7f6-3ab8a677f357`).
   - Approved store owners manage products, stock, `vendor_orders` fulfillment, `ledger_entries`, and `payoutRequests`.
   - Administrators approve `vendors` applications, moderate `products`, respond to `users/{uid}/supportTickets`, configure `platformSettings`, and review `auditLogs`.

## 2. Shared Firestore Collections & Zero-Trust Rules
- `/users/{uid}` (+ subcollections `addresses`, `cartItems`, `wishlistItems`, `supportTickets`): Strict per-user isolation, owner-only profile updates (`displayName`, `phone`, `photoUrl`, `city`, `province`, `bio`, `gender`, `dateOfBirth`, `acceptedTerms`), no self-role escalation.
- `/vendors/{vendorId}`: Customers submit applications (`applicationStatus = "SUBMITTED"`, `active = false`); Admins approve/manage via the companion app.
- `/products`, `/categories`, `/banners`, `/coupons`, `/reviews`, `/platformSettings`
- `/orders`, `/vendor_orders`, `/ledger_entries`, `/payoutRequests`, `/auditLogs`: Atomic multi-vendor checkout splitting, immutable ledger & audit trail.
