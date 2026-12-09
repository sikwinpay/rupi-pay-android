package com.rupipay.customer

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Api {
 const val BASE="https://rvhqgytxybjjtzmkyrks.supabase.co"
 const val KEY="sb_publishable_mmrsAATXjJSiasNdhpUb9g_pBaA1ewD"
 private fun request(path:String, body:JSONObject, token:String?=null):JSONObject {
  val c=URL("$BASE/$path").openConnection() as HttpURLConnection
  c.requestMethod="POST"; c.connectTimeout=15000; c.readTimeout=20000; c.doOutput=true
  c.setRequestProperty("Content-Type","application/json"); c.setRequestProperty("apikey",KEY)
  if(!token.isNullOrBlank()) c.setRequestProperty("Authorization","Bearer $token")
  c.outputStream.use { it.write(body.toString().toByteArray()) }
  val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
  val status=c.responseCode
  val result=stream.bufferedReader().use{it.readText()}; c.disconnect()
  val parsed = try { JSONObject(result) } catch (_: Exception) { JSONObject().put("error", if (result.isBlank()) "Empty response from server" else result.take(500)) }
  parsed.put("_http_status", status)
  return parsed
 }
 fun login(id:String,password:String)=request("functions/v1/rupi-customer-login",JSONObject().put("customer_id",id).put("password",password))
 fun enroll(token:String, deviceId:String, model:String, android:String)=request("functions/v1/rupi-device-enroll",JSONObject()
  .put("device_id",deviceId).put("device_model",model).put("android_version",android)
  .put("sms_permission_granted",true).put("internet_connected",true).put("sms_consent",true).put("management_consent",false),token)
 fun forward(token:String,deviceUuid:String,sender:String,body:String,receivedAt:String)=request("functions/v1/rupi-sms-receive",JSONObject()
  .put("device_id",deviceUuid).put("sender",sender).put("message",body).put("received_at",receivedAt),token)
 fun heartbeat(token:String,deviceUuid:String,online:Boolean,smsPermissionGranted:Boolean)=request("functions/v1/rupi-device-heartbeat",JSONObject().put("device_id",deviceUuid).put("internet_connected",online).put("sms_permission_granted",smsPermissionGranted).put("sms_service_ready",true),token)
 fun save(context:Context, access:String, refresh:String, device:String){context.getSharedPreferences("rupi",0).edit().putString("access",access).putString("refresh",refresh).putString("device",device).apply()}
}
