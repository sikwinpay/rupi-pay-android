package com.rupipay.customer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  val pending=goAsync()
  Thread{
   try{
    val p=context.getSharedPreferences("rupi",0)
    val token=p.getString("access",null)?:return@Thread
    val device=p.getString("device",null)?:return@Thread
    if(!p.getBoolean("consent",false))return@Thread
    val messages=Telephony.Sms.Intents.getMessagesFromIntent(intent)
    for(sms in messages){
     val sender=sms.originatingAddress?:"unknown"
     val body=sms.messageBody?:""
     val received=java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(java.util.Date(sms.timestampMillis))
     try{val result=Api.forward(token,device,sender,body,received); if(!result.optBoolean("success", true)) DiagnosticLog.record("SMS forwarding API returned success=false")}catch(e:Exception){DiagnosticLog.record("SMS forwarding API request failed",e)}
    }
   }catch(e:Exception){DiagnosticLog.record("SMS receiver processing failed",e)}finally{pending.finish()}
  }.start()
 }
}