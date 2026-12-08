package com.rupipay.admin

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity:AppCompatActivity(){
 private val base="https://rvhqgytxybjjtzmkyrks.supabase.co"
 private val key="sb_publishable_mmrsAATXjJSiasNdhpUb9g_pBaA1ewD"
 private var token=""
 private var adminUserId=""
 private lateinit var root:LinearLayout
 private lateinit var notificationList:LinearLayout
 private lateinit var deviceList:LinearLayout
 private lateinit var customerList:LinearLayout
 private lateinit var customerSearch:EditText
 private lateinit var summary:TextView
 private val navy=Color.rgb(8,16,30)
 private val gold=Color.rgb(246,196,69)
 private val white=Color.rgb(244,248,255)
 private val muted=Color.rgb(177,194,216)

 private fun bg(colors:IntArray,radius:Float=18f,stroke:Int=0):GradientDrawable=GradientDrawable(GradientDrawable.Orientation.TL_BR,colors).apply{
  cornerRadius=radius*resources.displayMetrics.density
  if(stroke!=0)setStroke((1.2f*resources.displayMetrics.density).toInt(),stroke)
 }
 private fun dp(v:Int)= (v*resources.displayMetrics.density).toInt()
 private fun label(value:String,size:Float=15f,color:Int=white,bold:Boolean=false)=TextView(this).apply{
  text=value;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD)
  setPadding(0,dp(5),0,dp(5))
 }
 private fun card():LinearLayout=LinearLayout(this).apply{
  orientation=LinearLayout.VERTICAL;setPadding(dp(17),dp(15),dp(17),dp(15))
  background=bg(intArrayOf(Color.rgb(30,48,74),Color.rgb(13,24,41)),20f,Color.rgb(55,78,108))
  elevation=dp(7).toFloat()
  val p=LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(9),0,dp(9));layoutParams=p
 }
 private fun button(title:String,primary:Boolean=true,action:()->Unit)=Button(this).apply{
  text=title;textSize=15f;isAllCaps=false;setTextColor(if(primary)Color.rgb(25,29,35) else white)
  background=if(primary)bg(intArrayOf(Color.rgb(255,225,138),gold,Color.rgb(181,123,0)),13f,Color.rgb(255,229,155)) else bg(intArrayOf(Color.rgb(51,76,108),Color.rgb(25,42,65)),13f,Color.rgb(78,103,135))
  elevation=dp(4).toFloat();setPadding(dp(15),dp(5),dp(15),dp(5));setOnClickListener{action()}
 }
 private fun field(hintText:String,password:Boolean=false)=EditText(this).apply{
  hint=hintText;setHintTextColor(Color.rgb(137,157,184));setTextColor(white);textSize=16f
  setSingleLine(true);if(password)inputType=129
  background=bg(intArrayOf(Color.rgb(8,19,35),Color.rgb(15,30,49)),12f,Color.rgb(66,91,121))
  setPadding(dp(14),dp(12),dp(14),dp(12))
  val p=LinearLayout.LayoutParams(-1,dp(54));p.setMargins(0,dp(6),0,dp(6));layoutParams=p
 }
 private fun addGap(parent:LinearLayout,h:Int=8){parent.addView(View(this),LinearLayout.LayoutParams(1,dp(h)))}
 private fun req(path:String):String{
  val c=URL("$base/$path").openConnection() as HttpURLConnection
  c.requestMethod="GET";c.connectTimeout=20000;c.readTimeout=20000
  c.setRequestProperty("apikey",key);c.setRequestProperty("Authorization","Bearer $token");c.setRequestProperty("Content-Type","application/json")
  val code=c.responseCode
  val stream=if(code in 200..299)c.inputStream else c.errorStream
  val out=stream.bufferedReader().use{it.readText()};c.disconnect()
  if(code !in 200..299)throw Exception("HTTP $code: $out")
  return out
 }
 private fun formatIst(value:String):String{
  return try{
   val instant=Instant.parse(value)
   DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm:ss a")
    .withZone(ZoneId.of("Asia/Kolkata")).format(instant)+" IST"
  }catch(_:Exception){if(value.isBlank()||value=="null")"Not available" else value}
 }
 private fun header(subtitle:String){
  val brand=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
  val mark=TextView(this).apply{
   text="₹";textSize=29f;gravity=Gravity.CENTER;setTextColor(Color.rgb(31,39,48));setTypeface(typeface,Typeface.BOLD)
   background=bg(intArrayOf(Color.rgb(255,229,153),gold,Color.rgb(164,109,0)),15f,Color.rgb(255,237,184))
   elevation=dp(8).toFloat()
  }
  brand.addView(mark,LinearLayout.LayoutParams(dp(54),dp(54)))
  val words=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),0,0,0)}
  words.addView(label("RUPI PAY",24f,white,true))
  words.addView(label(subtitle,12f,muted))
  brand.addView(words)
  root.addView(brand)
 }
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.statusBarColor=Color.rgb(8,16,30);window.navigationBarColor=Color.rgb(8,16,30)
  root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(24),dp(18),dp(24));background=bg(intArrayOf(Color.rgb(8,16,30),Color.rgb(15,29,48),Color.rgb(7,13,24)),0f)}
  val sc=ScrollView(this);sc.isFillViewport=true;sc.addView(root);setContentView(sc);login()
 }
 private fun login(){
  root.removeAllViews();header("SECURE ADMIN CONSOLE")
  val panel=card();root.addView(panel)
  panel.addView(label("Super Admin Login",23f,white,true))
  panel.addView(label("Sign in with your authorized admin account.",14f,muted))
  val email=field("Admin email");val pass=field("Password",true)
  panel.addView(email);panel.addView(pass)
  val status=label("Your login is verified securely by Supabase.",13f,muted);panel.addView(status)
  addGap(panel,8)
  panel.addView(button("Login Securely"){Thread{
   try{
    val payload=JSONObject().put("email",email.text.toString().trim()).put("password",pass.text.toString()).toString()
    val c=URL("$base/auth/v1/token?grant_type=password").openConnection() as HttpURLConnection
    c.requestMethod="POST";c.connectTimeout=20000;c.readTimeout=20000;c.doOutput=true
    c.setRequestProperty("apikey",key);c.setRequestProperty("Content-Type","application/json")
    c.outputStream.use{it.write(payload.toByteArray())}
    val code=c.responseCode;val out=(if(code in 200..299)c.inputStream else c.errorStream).bufferedReader().use{it.readText()};c.disconnect()
    if(code !in 200..299)throw Exception(out)
    val auth=JSONObject(out);token=auth.getString("access_token");adminUserId=auth.getJSONObject("user").getString("id")
    val roles=JSONArray(req("rest/v1/rupi_admins?select=role&user_id=eq.$adminUserId&limit=1"))
    if(roles.length()==0||roles.getJSONObject(0).optString("role")!="super_admin")throw Exception("Super Admin permission required")
    runOnUiThread{dashboard()}
   }catch(e:Exception){runOnUiThread{status.text="Login error: ${e.message}";status.setTextColor(Color.rgb(255,143,143))}}
  }.start()})
 }
 private fun dashboard(){
  root.removeAllViews();header("ADMIN CONTROL CENTER")
  val top=card();root.addView(top)
  top.addView(label("Dashboard Overview",21f,white,true))
  summary=label("Loading admin data…",14f,muted);top.addView(summary)
  val actions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  actions.addView(button("Refresh Now"){loadData()},LinearLayout.LayoutParams(0,-2,1f))
  val spacer=View(this);actions.addView(spacer,LinearLayout.LayoutParams(dp(8),1))
  actions.addView(button("Logout",false){token="";adminUserId="";login()},LinearLayout.LayoutParams(0,-2,1f))
  top.addView(actions)
  val ncard=card();root.addView(ncard);ncard.addView(label("Recent Notifications",19f,white,true))
  ncard.addView(label("Only safe event metadata is shown. No SMS body or OTP.",12f,muted))
  notificationList=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};ncard.addView(notificationList)
  val dcard=card();root.addView(dcard);dcard.addView(label("Customer Devices",19f,white,true))
  deviceList=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};dcard.addView(deviceList)
  val ccard=card();root.addView(ccard);ccard.addView(label("Customer Directory",19f,white,true))
  ccard.addView(label("Search customers by Customer ID or name. Account status is displayed from the existing database.",12f,muted))
  customerSearch=field("Search Customer ID / Name")
  ccard.addView(customerSearch)
  customerList=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};ccard.addView(customerList)
  customerSearch.addTextChangedListener(object:android.text.TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
   override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){loadData()}
   override fun afterTextChanged(s:android.text.Editable?){}
  })
  loadData()
 }
 private fun item(parent:LinearLayout,title:String,detail:String){
  val row=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(10),dp(12),dp(10));background=bg(intArrayOf(Color.rgb(9,20,36),Color.rgb(17,31,50)),12f,Color.rgb(43,64,91))}
  val p=LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,dp(5));row.layoutParams=p
  row.addView(label(title,15f,white,true));row.addView(label(detail,13f,muted))
  parent.addView(row)
 }
 private fun loadData(){
  summary.text="Refreshing…"
  Thread{
   try{
    val notifs=JSONArray(req("rest/v1/rupi_admin_notifications?select=*&order=created_at.desc&limit=100"))
    val devices=JSONArray(req("rest/v1/rupi_devices?select=*&order=last_seen.desc&limit=100"))
    val customers=JSONArray(req("rest/v1/rupi_customers?select=id,customer_code,display_name,status,created_at&order=created_at.desc&limit=200"))
    runOnUiThread{
     notificationList.removeAllViews();deviceList.removeAllViews();customerList.removeAllViews()
     summary.text="Notifications: ${notifs.length()}     Devices: ${devices.length()}"
     if(notifs.length()==0)item(notificationList,"No notifications yet","New successful forwarding events will appear here.")
     for(i in 0 until notifs.length()){
      val n=notifs.getJSONObject(i)
      item(notificationList,n.optString("event_type","Event")+" • Customer "+n.optString("customer_id","—"),
       "Device: "+n.optString("device_model","—")+"\nReceived: "+formatIst(n.optString("created_at")))
     }
     if(devices.length()==0)item(deviceList,"No registered devices","Registered customer devices will appear here.")
     val query=customerSearch.text.toString().trim().lowercase()
     var shown=0
     for(i in 0 until customers.length()){
      val c=customers.getJSONObject(i)
      val code=c.optString("customer_code","")
      val name=c.optString("display_name","")
      val status=c.optString("status","unknown")
      if(query.isNotEmpty()&&!code.lowercase().contains(query)&&!name.lowercase().contains(query))continue
      item(customerList,"$name • $code","Status: $status\\nCreated: "+formatIst(c.optString("created_at")))
      shown++
     }
     if(shown==0)item(customerList,"No matching customers","Try another Customer ID or name.")
     val now=System.currentTimeMillis()
     for(i in 0 until devices.length()){
      val d=devices.getJSONObject(i)
      val seen=try{Instant.parse(d.optString("last_seen")).toEpochMilli()}catch(_:Exception){0L}
      val online=seen>0&&now-seen<120000&&d.optBoolean("internet_connected")&&d.optBoolean("sms_permission_granted")
      val model=d.optString("device_model","Device")
      val reason=when{
       seen==0L->"No heartbeat received"
       now-seen>=120000->"Heartbeat stale"
       !d.optBoolean("internet_connected")->"Internet unavailable"
       !d.optBoolean("sms_permission_granted")->"SMS permission missing"
       else->"All checks passed"
      }
      item(deviceList,"$model • ${if(online)"ONLINE" else "OFFLINE"}",
       "Device ID: "+d.optString("device_id","—")+"\nLast seen: "+formatIst(d.optString("last_seen"))+"\nStatus: $reason")
     }
    }
   }catch(e:Exception){runOnUiThread{summary.text="Could not load admin data: ${e.message}"}}
  }.start()
 }
}
