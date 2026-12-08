import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
const cors={"Access-Control-Allow-Origin":"*","Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type","Access-Control-Allow-Methods":"POST, OPTIONS"};
Deno.serve(async(req)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="POST")return new Response(JSON.stringify({error:"Method not allowed"}),{status:405,headers:{...cors,"Content-Type":"application/json"}});
 const auth=req.headers.get("Authorization")||"";
 if(auth!==`Bearer ${Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")}`)return new Response(JSON.stringify({error:"Unauthorized"}),{status:401,headers:{...cors,"Content-Type":"application/json"}});
 try{const b=await req.json();const allowed=new Set(["sms_forwarded","device_online","device_offline"]);if(!allowed.has(b.event_type))throw new Error("Invalid event type");
  const db=createClient(Deno.env.get("SUPABASE_URL")!,Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  const {error}=await db.from("rupi_admin_notifications").insert({event_type:b.event_type,customer_id:String(b.customer_id||"").slice(0,64),device_id:String(b.device_id||"").slice(0,160),device_model:String(b.device_model||"Unknown device").slice(0,120),message_id:b.message_id?String(b.message_id).slice(0,100):null});if(error)throw error;
  return new Response(JSON.stringify({success:true}),{headers:{...cors,"Content-Type":"application/json"}});
 }catch(e){return new Response(JSON.stringify({error:String(e)}),{status:400,headers:{...cors,"Content-Type":"application/json"}})}
});
