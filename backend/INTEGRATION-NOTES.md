# Existing Edge Function integration (preserve current function)

Do NOT replace `rupi-sms-receive` wholesale. Keep its current authentication, ownership checks, consent checks, sensitive-content rejection, sanitization, and `rupi_sms_messages` insert.

After the existing SMS row insert succeeds, invoke the `rupi-admin-notify` function using the same server-side service-role client. Send metadata only:

```ts
await supabase.functions.invoke("rupi-admin-notify", {
  body: {
    event_type: "sms_forwarded",
    customer_id: customer.id,
    device_id: device.id,
    device_model: device.device_model ?? "Unknown device",
    message_id: insertedMessage.id
  }
});
```

`insertedMessage` means the row returned by your existing `.insert(...).select(...).single()` call. Do not send SMS body, sender, OTP, PIN, password, CVV, or message text to admins. If your current insert does not return the inserted row, add `.select("id").single()` without changing other behavior.

Deploy the new heartbeat function and notification function from the matching folders. Existing functions remain untouched.
