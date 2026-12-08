# RUPI PAY — Source Package

Is ZIP me customer Android app, admin Android app, web dashboard ki maujooda files, backend add-on SQL/functions aur GitHub Actions APK build workflow diye gaye hain.

## GitHub par upload
1. ZIP extract karo.
2. Is folder ke andar ki sab files `sikwinpay/rupi-pay-android` repository ke `main` branch me upload karo.
3. GitHub → Actions me `Build RUPI PAY APKs` workflow chalao.
4. Workflow complete hone par Artifacts me `rupi-pay-apks` download karo. Us ZIP me dono debug APK honge.

## Supabase setup
- Project URL aur publishable key app source me existing project ke hain.
- Supabase Dashboard → SQL Editor me `backend/sql/001_admin_notifications.sql` run karo.
- `rupi-device-heartbeat` Edge Function deploy karo.
- Existing `rupi-sms-receive` me successful `rupi_sms_messages` insert ke baad `rupi-admin-notify` invoke karne ka integration note `backend/INTEGRATION-NOTES.md` me hai.
- Existing `rupi-customer-login`, `rupi-device-enroll`, `rupi-sms-receive`, `rupi-create-customer` functions ko replace nahi kiya gaya.

## Important
- Yeh source package hai, prebuilt APK nahi. APK GitHub Actions build karega.
- Existing database/functions ke exact schema contracts ka kuch hissa project ke pehle share kiye code par depend karta hai. Existing deployed SMS function ko blindly replace mat karna.
- SMS forwarding sirf user ke clear consent aur Android SMS permission ke baad. Android app me OTP/password/PIN/financial security codes ko capture karne ya forward karne ka feature nahi hai; server-side filtering ko preserve karo.
- Notification Listener / Device Owner / hidden uninstall prevention add nahi kiya gaya. Remote management sirf visible consent, Android OS controls aur authorized policy ke through hi implement karna hoga.
- Build workflow se APK banana hai; yahan APK compile/run test nahi kiya gaya.

## Included modules
- `customer-android/`: customer ID login, explicit SMS consent, device enrollment, SMS broadcast forwarding, 45-second heartbeat while app is open.
- `admin-android/`: Admin Auth login with `rupi_admins` super_admin role check, notification list, device list and 2-minute stale-offline display.
- `web/admin-dashboard.html`: existing dashboard plus notifications/device panel.
- `backend/`: additive notification table migration, server-side notification receiver, heartbeat Edge Function and safe integration note.

Heartbeat background reliability: this starter sends a heartbeat while the customer app is active. If the app is closed or Android stops it, the dashboard marks the device offline after 2 minutes. A persistent background service is intentionally not silently enabled.
