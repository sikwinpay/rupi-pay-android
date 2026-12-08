import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"POST, OPTIONS"};
Deno.serve(async(req)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 const json=(v:unknown,s=200)=>new Response(JSON.stringify(v),{status:s,headers:{...cors,"Content-Type":"application/json"}});
 if(req.method!=="POST")return json({error:"Method not allowed"},405);
 try{const url=Deno.env.get("SUPABASE_URL")!,key=Deno.env.get("SUPABASE_ANON_KEY")!,service=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;const auth=req.headers.get("Authorization")||"";
  const userClient=createClient(url,key,{global:{headers:{Authorization:auth}}});const {data:{user},error:ue}=await userClient.auth.getUser();if(ue||!user)return json({error:"Unauthorized"},401);
  const b=await req.json();if(typeof b.device_id!=="string")return json({error:"device_id required"},400);
  const db=createClient(url,service);const {data:customer,error:ce}=await db.from("rupi_customers").select("id,status").eq("auth_user_id",user.id).maybeSingle();if(ce||!customer||customer.status!=="active")return json({error:"Active customer not found"},403);
  const {data:device,error:de}=await db.from("rupi_devices").select("id,customer_id,device_model").eq("id",b.device_id).eq("customer_id",customer.id).maybeSingle();if(de||!device)return json({error:"Device not found"},404);
  const {data:consent,error:co}=await db.from("rupi_consents").select("sms_consent,revoked_at").eq("device_id",device.id).eq("customer_id",customer.id).maybeSingle();if(co||!consent||consent.sms_consent!==true||consent.revoked_at)return json({error:"Active consent required"},403);
  const now=new Date().toISOString();const {error:up}=await db.from("rupi_devices").update({last_seen:now,status:"online",internet_connected:b.internet_connected===true,sms_permission_granted:b.sms_permission_granted===true,sms_service_ready:b.sms_service_ready===true}).eq("id",device.id);if(up)throw up;
  await db.functions.invoke("rupi-admin-notify",{body:{event_type:"device_online",customer_id:customer.id,device_id:device.id,device_model:device.device_model||"Unknown device"},headers:{Authorization:`Bearer ${service}`}});
  return json({success:true,status:"online",last_seen:now});
 }catch(e){return json({error:String(e)},500)}
});
