package com.rupipay.customer

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import androidx.appcompat.app.AlertDialog
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.*
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject

class MainActivity:AppCompatActivity(){
 private val heartbeatHandler=Handler(Looper.getMainLooper())
 private fun hasValidatedInternet():Boolean{val cm=getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager;val n=cm.activeNetwork?:return false;val caps=cm.getNetworkCapabilities(n)?:return false;return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)}
 private val heartbeatTask=object:Runnable{override fun run(){val p=getSharedPreferences("rupi",0);val token=p.getString("access",null);val device=p.getString("device",null);if(token!=null&&device!=null&&p.getBoolean("consent",false)){Thread{try{Api.heartbeat(token,device,hasValidatedInternet(),ContextCompat.checkSelfPermission(this,Manifest.permission.RECEIVE_SMS)==PackageManager.PERMISSION_GRANTED)}catch(_:Exception){}}.start()};heartbeatHandler.postDelayed(this,45_000)}}
 private lateinit var box:LinearLayout
 private fun label(s:String)=TextView(this).apply{text=s;textSize=15f;setTextColor(0xffeef4ff.toInt());setPadding(0,12,0,12)}
 private fun field(hint:String,secret:Boolean=false)=EditText(this).apply{ this.hint=hint; setSingleLine(); if(secret) inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD }
 private fun button(s:String, action:()->Unit)=Button(this).apply{text=s;setOnClickListener{action()}}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);heartbeatHandler.post(heartbeatTask); window.statusBarColor=0xff0b1220.toInt();
  box=LinearLayout(this).apply{orientation=1;setPadding(28,36,28,24);setBackgroundColor(0xff0b1220.toInt())}; val scroll=ScrollView(this);scroll.addView(box);setContentView(scroll)
  val p=getSharedPreferences("rupi",0); val access=p.getString("access",null)
  if(access!=null) showConsent(access) else showLogin()
 }
 override fun onDestroy(){heartbeatHandler.removeCallbacks(heartbeatTask);super.onDestroy()}
 private fun enableBackgroundProtection(){
  val p=getSharedPreferences("rupi",0)
  if(!p.getBoolean("consent",false))return
  try{ContextCompat.startForegroundService(this,Intent(this,SmsForwardService::class.java))}catch(_:Exception){}
  if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.POST_NOTIFICATIONS),32)
  }
  if(Build.VERSION.SDK_INT>=23){
   val pm=getSystemService(POWER_SERVICE) as PowerManager
   if(!pm.isIgnoringBatteryOptimizations(packageName)){
    AlertDialog.Builder(this).setTitle("Allow background operation")
     .setMessage("24×7 SMS forwarding aur device monitoring ke liye RUPI PAY ko Battery Optimization se exempt karne ki permission dein. Agli screen par Allow karein.")
     .setNegativeButton("Later",null)
     .setPositiveButton("Open Settings"){_,_->try{startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,Uri.parse("package:$packageName")))}catch(_:Exception){startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))}}
     .show()
   }
  }
 }
 private fun showLogin(){box.removeAllViews();box.addView(label("RUPI PAY — Customer Login"));val id=field("Customer ID");val pass=field("Password",true);box.addView(id);box.addView(pass);val status=label("Use credentials issued by RUPI PAY Admin.");box.addView(status)
  box.addView(button("Login Securely"){Thread{try{val d=Api.login(id.text.toString().trim().uppercase(),pass.text.toString());runOnUiThread{if(d.optBoolean("success")){Api.save(this,d.getString("access_token"),d.getString("refresh_token"),"");showConsent(d.getString("access_token"))}else status.text=d.optString("error","Login failed")}}catch(e:Exception){runOnUiThread{status.text=e.message}}}.start()}) }
 private fun showConsent(token:String){box.removeAllViews();box.addView(label("Device setup & consent"));box.addView(label("SMS forwarding starts only after you grant SMS permission and explicitly agree. Sensitive codes must not be forwarded."));val sms=CheckBox(this).apply{text="I consent to forwarding permitted SMS messages to my RUPI PAY account";setTextColor(0xffeef4ff.toInt())};box.addView(sms);val status=label("Not enrolled");box.addView(status);if(getSharedPreferences("rupi",0).getBoolean("consent",false)){status.text="Consent active. Background service will run with a permanent notification.";enableBackgroundProtection()}
  box.addView(button("Grant SMS Permission"){ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.RECEIVE_SMS,Manifest.permission.READ_SMS),31)})
  box.addView(button("Agree & Register This Device"){if(!sms.isChecked){status.text="Please tick the consent box first.";return@button};if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECEIVE_SMS)!=PackageManager.PERMISSION_GRANTED){status.text="Grant SMS permission first.";return@button};Thread{try{val id=Settings.Secure.getString(contentResolver,Settings.Secure.ANDROID_ID);val d=Api.enroll(token,id,Build.MODEL,Build.VERSION.RELEASE);runOnUiThread{if(d.optBoolean("success")){getSharedPreferences("rupi",0).edit().putString("device",d.getString("device_id")).putBoolean("consent",true).apply();status.text="Device registered. SMS consent is active.";enableBackgroundProtection()}else status.text=d.toString()}}catch(e:Exception){runOnUiThread{status.text=e.message}}}.start()})
  box.addView(button("Enable 24×7 Background Service"){enableBackgroundProtection();status.text="Service start requested. Keep RUPI PAY notification enabled."})
  box.addView(button("Logout"){stopService(Intent(this,SmsForwardService::class.java));getSharedPreferences("rupi",0).edit().clear().apply();showLogin()})
 }
}
