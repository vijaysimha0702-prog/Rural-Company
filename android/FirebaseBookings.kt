package rc

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A Firebase Auth ID token, never an admin credential. */
class CloudIdentity(val uid:String,val email:String,val token:String)
class FirebaseBookings(private val identity:CloudIdentity,private val partner:Boolean,private val live:Boolean=false){
 companion object{
  private const val BASE="https://rural-company-78e5c-default-rtdb.asia-southeast1.firebasedatabase.app"
  private fun enc(value:String)=URLEncoder.encode(value,"UTF-8")
  private fun timestamp()=JSONObject().put(".sv","timestamp")
 }
 private data class Response(val value:Any?,val etag:String?)
 private fun request(path:String,method:String="GET",body:Any?=null,query:String="",etag:String?=null,readEtag:Boolean=false):Response{
  val target="$BASE/$path.json?auth="+enc(identity.token)+query
  val c=URL(target).openConnection() as HttpURLConnection
  try{
   c.requestMethod=if(method=="PATCH")"POST" else method
   if(method=="PATCH")c.setRequestProperty("X-HTTP-Method-Override","PATCH")
   c.instanceFollowRedirects=false;c.connectTimeout=10000;c.readTimeout=15000
   if(readEtag)c.setRequestProperty("X-Firebase-ETag","true")
   if(etag!=null)c.setRequestProperty("If-Match",etag)
   if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}}
   val code=c.responseCode
   if(code !in 200..299)error(when(code){
    401,403->"Firebase denied access. Refresh your account or ask for partner approval."
    412->"Booking changed. Refresh and try again."
    429->"Firebase free-tier limit reached. Try again later."
    else->"Cloud request failed ($code). Try again."
   })
   val raw=c.inputStream.bufferedReader().use{it.readText()}
   return Response(if(raw.isBlank())null else JSONTokener(raw).nextValue(),c.getHeaderField("ETag"))
  }catch(e:java.io.IOException){error("Could not reach Firebase. Check internet and try again.")}finally{c.disconnect()}
 }
 private val queue=if(live)"liveBookingQueue" else "bookingQueue"
 private val details=if(live)"liveBookingDetails" else "bookingDetails"
 private val upiConfig=if(live)"liveUpiConfig" else "upiConfig"
 private val upiClaims=if(live)"liveUpiClaims" else "upiClaims"
 private val upiRefs=if(live)"liveUpiVerifiedRefs" else "upiVerifiedRefs"
 private fun liveSettings()=request("liveSettings").value as? JSONObject?:JSONObject()
 private fun acceptingLiveRequests():Boolean{
  val value=request("liveSettings/enabled").value
  return value==true||value==null||value==JSONObject.NULL
 }
 private fun query(field:String,value:String):JSONObject{
  val q="&orderBy="+enc(JSONObject.quote(field))+"&equalTo="+enc(JSONObject.quote(value))
  return request(queue,query=q).value as? JSONObject?:JSONObject()
 }
 private fun approval()=request("partners/${identity.uid}").value==true
 private fun state():JSONObject{
  val result=Demo.initial()
  val jobs=JSONArray()
  val rows=linkedMapOf<String,JSONObject>()
  result.put("liveEnabled",acceptingLiveRequests())
  if(!partner&&live)result.put("upiConfig",request(upiConfig).value as? JSONObject?:JSONObject())
  fun collect(source:JSONObject){source.keys().forEach{key->source.optJSONObject(key)?.let{rows[key]=it}}}
  if(partner){
   val decision=request("partners/${identity.uid}").value
   val approved=decision==true
   result.put("partnerApproved",approved)
   result.put("partnerRejected",decision==false)
   if(!approved){
    result.put("partnerRequested",request("partnerApplications/${identity.uid}").value is JSONObject)
    return result
   }
   collect(query("status","OPEN"));collect(query("partnerUid",identity.uid));rows.entries.removeAll{it.value.optString("customerUid")==identity.uid}
  }else{
   collect(query("customerUid",identity.uid))
   (request("addresses/${identity.uid}").value as? JSONObject)?.let{result.put("savedAddress",it)}
  }
  rows.values.sortedBy{it.optLong("createdAt")}.forEach{row->
   val assigned=row.optString("partnerUid")==identity.uid
   if(!partner||assigned){
    val details=request(this.details+"/"+row.getString("id")).value as? JSONObject
    if(details!=null)for(field in listOf("customerName","customerMobile","address","latitude","longitude","cartJson")){
     if(!details.isNull(field))row.put(field,details.get(field))
    }
   }
   if(row.optString("status")=="DONE"&&partner)row.remove("customerMobile")
   if(live&&row.optString("paymentMethod")=="PHONEPE_ADVANCE"){
    val path=upiClaims+"/"+row.getString("id")
    if(partner){val status=runCatching{request(path+"/status").value as? String}.getOrNull();if(status!=null)row.put("upiClaim",JSONObject().put("status",status))}
    else (request(path).value as? JSONObject)?.let{row.put("upiClaim",it)}
   }else if(live&&!partner&&row.optString("paymentMethod")=="DIRECT_UPI"&&row.optString("status")=="DONE"){
    (request(upiClaims+"/"+row.getString("id")).value as? JSONObject)?.let{row.put("upiClaim",it)}
   }
   jobs.put(row)
  }
  result.put("jobs",jobs)
  return result
 }
 fun adminState():JSONObject{
  val allowed=request("admins/${identity.uid}").value==true
  val result=JSONObject().put("allowed",allowed)
  if(allowed){
   result.put("applications",request("partnerApplications").value as? JSONObject?:JSONObject())
   result.put("decisions",request("partners").value as? JSONObject?:JSONObject())
   result.put("upiConfig",request(upiConfig).value as? JSONObject?:JSONObject())
   result.put("upiClaims",request(upiClaims).value as? JSONObject?:JSONObject())
   result.put("liveSettings",liveSettings())
  }
  return result
 }
 fun configureLive(enabled:Boolean):JSONObject{
  require(live&&request("admins/${identity.uid}").value==true){"Administrator access required"}
  request("liveSettings","PUT",JSONObject().put("enabled",enabled).put("readyPartnerUid",""))
  return adminState()
 }
 fun configureUpi(vpa:String,enabled:Boolean,advanceEnabled:Boolean=false):JSONObject{
  require(request("admins/${identity.uid}").value==true){"Administrator access required"}
  require(vpa.matches(Regex("[A-Za-z0-9._-]{2,100}@[A-Za-z0-9.-]{2,50}"))){"Enter a valid receiving UPI ID"}
  require(live){"Live mode required"}
  require(!advanceEnabled||enabled)
  request(upiConfig,"PUT",JSONObject().put("vpa",vpa).put("enabled",enabled).put("advanceEnabled",advanceEnabled))
  return adminState()
 }
 fun verifyUpi(id:String):JSONObject{
  require(request("admins/${identity.uid}").value==true){"Administrator access required"}
  require(id.matches(Regex("[a-f0-9-]{36}")))
  val claims=request(upiClaims).value as? JSONObject?:error("No payment claim")
  val claim=claims.optJSONObject(id)?:error("Payment claim not found")
  require(claim.optString("status")=="PENDING")
  require(claims.keys().asSequence().none{it!=id&&claims.optJSONObject(it)?.optString("status")=="VERIFIED"&&claims.optJSONObject(it)?.optString("reference")==claim.optString("reference")}){"This transaction reference was already verified"}
  val response=request("$upiClaims/$id",readEtag=true)
  val row=response.value as? JSONObject?:error("Payment claim not found")
  require(row.optString("status")=="PENDING")
  request("","PATCH",JSONObject().put("$upiClaims/$id",row.put("status","VERIFIED")).put(upiRefs+"/"+row.getString("reference"),id))
  return adminState()
 }
 fun decidePartner(uid:String,approve:Boolean):JSONObject{
  require(uid.matches(Regex("[A-Za-z0-9_-]{1,128}"))&&uid!=identity.uid)
  require(request("admins/${identity.uid}").value==true){"Administrator access required"}
  request("partners/$uid","PUT",approve)
  return adminState()
 }
 fun run(path:String,q:JSONObject):JSONObject{
  when(path){
   "state"->return state()
   "partnerAccess"->{
    require(partner)
    if(!approval()&&request("partnerApplications/${identity.uid}").value !is JSONObject)
     request("partnerApplications/${identity.uid}","PUT",JSONObject().put("email",identity.email).put("requestedAt",timestamp()))
   }
   "address"->{
    require(!partner)
    if(q.optBoolean("remove"))request("addresses/${identity.uid}","DELETE")
    else request("addresses/${identity.uid}","PUT",q)
   }
   "jobs"->book(q)
   "upiClaim"->{
    require(!partner&&live)
    val id=q.getString("id");require(id.matches(Regex("[a-f0-9-]{36}")))
    val ref=q.getString("reference");require(ref.matches(Regex("[0-9]{12}"))){"Enter the 12-digit bank transaction reference"}
    val booking=request("$queue/$id").value as? JSONObject?:error("Booking not found")
    require(booking.optString("customerUid")==identity.uid)
    val advance=booking.optString("paymentMethod")=="PHONEPE_ADVANCE"
    val recipient=if(advance){require(booking.optString("status") in listOf("OPEN","CANCELLED"));booking.getString("paymentRecipient")}else{
     require(booking.optString("status")=="DONE"&&booking.optString("paymentMethod")=="DIRECT_UPI")
     val config=request(upiConfig).value as? JSONObject?:error("Direct UPI unavailable")
     require(config.optBoolean("enabled")){"Direct UPI unavailable"};config.getString("vpa")
    }
    request("$upiClaims/$id","PUT",JSONObject().put("customerUid",identity.uid).put("amount",booking.getInt("total")).put("vpa",recipient).put("reference",ref).put("status","PENDING").put("submittedAt",timestamp()))
   }
   else->change(path,q)
  }
  return JSONObject()
 }
 private fun book(input:JSONObject){
  require(!partner)
  val id=input.getString("id")
  require(id.matches(Regex("[a-f0-9-]{36}")))
  // Reuse the same booking ID if the previous network response was lost.
  if(query("customerUid",identity.uid).has(id))return
  // Reuse pricing and field validation from the local test booking model.
  val q=JSONObject(input.toString())
  if(live){
   require(acceptingLiveRequests()){"Live bookings are paused"}
   require(q.optString("paymentMethod") in listOf("CASH","DIRECT_UPI","PHONEPE_ADVANCE")){"Choose a real payment method"}
   require(q.optString("customerMobile").isNotBlank()){"A contact number is required for real visits"}
  }else require(q.optString("paymentMethod") !in listOf("DIRECT_UPI","PHONEPE_ADVANCE")){"Direct UPI is only available for live bookings"}
  val method=q.optString("paymentMethod")
  val config=if(method in listOf("DIRECT_UPI","PHONEPE_ADVANCE"))request(upiConfig).value as? JSONObject else null
  if(method in listOf("DIRECT_UPI","PHONEPE_ADVANCE"))require(config?.optBoolean("enabled")==true){"Direct UPI is not available"}
  if(method=="PHONEPE_ADVANCE")require(config?.optBoolean("advanceEnabled")==true){"PhonePe checkout is disabled"}
  val state=Demo.apply(Demo.initial(),"jobs",q,false)
  val job=state.getJSONArray("jobs").getJSONObject(0)
  val row=JSONObject().put("id",id).put("customerUid",identity.uid).put("partnerUid","")
   .put("status","OPEN").put("slot",job.getString("slot")).put("items",job.getString("items"))
   .put("total",job.getInt("total")).put("payment",job.getString("payment")).put("paymentMethod",job.getString("paymentMethod"))
   .put("noCall",job.optBoolean("noCall")).put("createdAt",timestamp()).put("updatedAt",timestamp())
   .put("acceptedAt",0).put("startedAt",0).put("completedAt",0).put("cancelledAt",0).put("ratedAt",0)
   .put("rating",0).put("rescheduleCount",0)
  if(method=="PHONEPE_ADVANCE")row.put("paymentRecipient",config!!.getString("vpa"))
  val detail=JSONObject().put("customerUid",identity.uid).put("customerName",job.getString("customerName"))
   .put("customerMobile",job.optString("customerMobile")).put("address",job.getString("address"))
   .put("cartJson",job.getJSONObject("cart").toString())
  Demo.pin(job)?.let{detail.put("latitude",it.first).put("longitude",it.second)}
  // Multi-location write creates both records atomically; neither can exist alone.
  request("","PATCH",JSONObject().put("$queue/$id",row).put("$details/$id",detail))
 }
 private fun change(path:String,q:JSONObject){
  val pieces=path.split("/")
  require(pieces.size==3&&pieces.first()=="jobs")
  val id=pieces[1];val action=pieces[2]
  require(id.matches(Regex("[a-f0-9-]{36}")))
  val key="$queue/$id"
  val response=request(key,readEtag=true)
  val row=response.value as? JSONObject?:error("Booking not found.")
  val etag=response.etag?:error("Booking version not available. Refresh.")
  val from=row.getString("status")
  if(action=="RESCHEDULE"){
   require(!partner&&from in listOf("OPEN","ACCEPTED"))
   val slot=q.getString("slot");require(Demo.validSlot(slot))
   if(row.getString("slot")==slot)return
   row.put("slot",slot).put("rescheduleCount",row.optInt("rescheduleCount")+1)
  }else if(action=="RATE"){
   require(!partner&&from=="DONE"&&row.optInt("rating")==0)
   val rating=q.getInt("rating");require(rating in 1..5)
   row.put("rating",rating).put("ratedAt",timestamp())
  }else if(partner){
   require(mapOf("OPEN" to "ACCEPTED","ACCEPTED" to "STARTED","STARTED" to "DONE")[from]==action){"Booking changed. Refresh."}
   if(action=="ACCEPTED")row.put("partnerUid",identity.uid)
   row.put("status",action).put(mapOf("ACCEPTED" to "acceptedAt","STARTED" to "startedAt","DONE" to "completedAt").getValue(action),timestamp())
  }else{
   require(action=="CANCELLED"&&from in listOf("OPEN","ACCEPTED"))
   row.put("status","CANCELLED").put("cancelledAt",timestamp())
   if(row.getString("payment")=="TEST")row.put("payment","TEST_REFUNDED")
  }
  row.put("updatedAt",timestamp())
  request(key,"PUT",row,etag=etag)
 }
}
