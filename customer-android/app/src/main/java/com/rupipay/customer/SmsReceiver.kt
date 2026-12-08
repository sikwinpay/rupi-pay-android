package com.rupipay.customer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmsReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  val p=context.getSharedPreferences("rupi",0);val token=p.getString("access",null)?:return;val device=p.getString("device",null)?:return
  if(!p.getBoolean("consent",false))return
  val messages=Telephony.Sms.Intents.getMessagesFromIntent(intent)
  messages.forEach { sms -> val sender=sms.originatingAddress?:"unknown";val body=sms.messageBody?:""
   // Server-side sensitive-content filtering remains authoritative; no app-side blocker/filter is added.
   Thread{try{Api.forward(token,device,sender,body,SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",Locale.US).format(Date(sms.timestampMillis)))}catch(_:Exception){}}
  }
 }
}
