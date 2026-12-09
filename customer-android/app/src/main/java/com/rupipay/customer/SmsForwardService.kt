package com.rupipay.customer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class SmsForwardService:Service(){
 private val handler=Handler(Looper.getMainLooper())
 private val task=object:Runnable{override fun run(){
  val p=getSharedPreferences("rupi",0)
  val token=p.getString("access",null);val device=p.getString("device",null)
  if(!p.getBoolean("consent",false)||token==null||device==null){stopSelf();return}
  val cm=getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
  val caps=cm.activeNetwork?.let{cm.getNetworkCapabilities(it)}
  val online=caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)==true&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
  val smsOk=androidx.core.content.ContextCompat.checkSelfPermission(this@SmsForwardService,android.Manifest.permission.RECEIVE_SMS)==android.content.pm.PackageManager.PERMISSION_GRANTED
  Thread{try{Api.heartbeat(token,device,online,smsOk)}catch(_:Exception){}}.start()
  handler.postDelayed(this,45_000)
 }}
 override fun onCreate(){super.onCreate(); DiagnosticLog.record("SmsForwardService onCreate")
  val channel="rupi_forwarding"
  if(Build.VERSION.SDK_INT>=26){val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager;nm.createNotificationChannel(NotificationChannel(channel,"RUPI PAY background service",NotificationManager.IMPORTANCE_LOW))}
  val note=NotificationCompat.Builder(this,channel).setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("RUPI PAY is active").setContentText("Consented SMS forwarding and device monitoring").setOngoing(true).setCategory(Notification.CATEGORY_SERVICE).build()
  if(Build.VERSION.SDK_INT>=34)startForeground(7101,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(7101,note)
  handler.post(task)
 }
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{handler.removeCallbacks(task);handler.post(task);return START_STICKY}
 override fun onDestroy(){DiagnosticLog.record("SmsForwardService onDestroy");handler.removeCallbacks(task);super.onDestroy()}
 override fun onBind(intent:Intent?):IBinder?=null
}