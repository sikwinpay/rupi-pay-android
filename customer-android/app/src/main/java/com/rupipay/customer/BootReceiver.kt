package com.rupipay.customer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  if(intent.action!=Intent.ACTION_BOOT_COMPLETED)return
  val p=context.getSharedPreferences("rupi",0)
  if(p.getBoolean("consent",false)&&p.getString("access",null)!=null&&p.getString("device",null)!=null){
   try{ContextCompat.startForegroundService(context,Intent(context,SmsForwardService::class.java))}catch(_:Exception){}
  }
 }
}