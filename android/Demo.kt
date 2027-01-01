package rc
import org.json.*
import java.time.*
import java.util.UUID

data class ServiceAddress(val house:String="",val town:String="",val landmark:String="",val postal:String=""){
 fun formatted()=listOf(house.trim(),landmark.trim(),town.trim(),postal.trim()).filter{it.isNotBlank()}.joinToString(", ")
 fun validated():String{
  require(house.trim().length in 3..100){"Enter the house/flat number and street or locality."}
  require(town.trim().length in 2..80){"Enter the village, town or city."}
  require(landmark.trim().length<=70){"Landmark must be 70 characters or fewer."}
  require(postal.trim().matches(Regex("[1-9][0-9]{5}"))){"Enter a valid 6-digit PIN code."}
  val result=formatted()
  require(result.length<=200){"The complete address must be 200 characters or fewer."}
  return result
 }
}

// Single-device test account. The customer app owns this state.
object Demo {
 fun initial():JSONObject {
  val services=JSONArray()
  catalog.forEach { item ->
   services.put(JSONObject().put("id",item.id).put("name",item.name).put("price",item.price))
  }
  return JSONObject().put("services",services).put("jobs",JSONArray())
 }
 fun paymentMode(method:String)=when(method){
  "CASH","DIRECT_UPI","PHONEPE_ADVANCE"->"CASH";"DECLINE"->"DECLINE"
  "UPI","GPAY","PHONEPE","PAYTM","CREDIT_CARD","DEBIT_CARD","WALLET","NET_BANKING","PAY_LATER","CRED","SAMSUNG_PAY","AMAZON_PAY_WALLET","MOBIKWIK_WALLET","LAZYPAY"->"TEST"
  else->error("Unknown payment method")
 }
 fun allowedPayment(method:String,live:Boolean,directUpi:Boolean=false,advance:Boolean=false):Boolean {
  if(live)return method=="CASH"||(method=="DIRECT_UPI"&&directUpi)||(method=="PHONEPE_ADVANCE"&&directUpi&&advance)
  return method !in listOf("DIRECT_UPI","PHONEPE_ADVANCE")&&runCatching{paymentMode(method)}.isSuccess
 }
 // Explicitly show the simulation result; never describe a test as actual payment.
 fun paymentStatus(mode:String)=when(mode){
  "TEST"->" · simulated success (no money)"
  "TEST_REFUNDED"->" · refunded (test)"
  "CASH"->" · no electronic payment"
  else->""
 }
 fun pin(q:JSONObject):Pair<Double,Double>?{
  val lat=q.optDouble("latitude");val lng=q.optDouble("longitude")
  return if(lat.isFinite()&&lng.isFinite()&&lat in -90.0..90.0&&lng in -180.0..180.0)lat to lng else null
 }
 fun mapUrl(address:String,pin:Pair<Double,Double>?,directions:Boolean):String{
  val target=pin?.let{"${it.first},${it.second}"}?:address.trim()
  val encoded=java.net.URLEncoder.encode(target,"UTF-8")
  return if(directions)"https://www.google.com/maps/dir/?api=1&destination=$encoded&travelmode=driving&dir_action=navigate"
   else "https://www.google.com/maps/search/?api=1&query=$encoded"
 }
 fun bookingContact(name:String,mobile:String):Pair<String,String>{
  val n=name.trim()
  require(n.length in 2..100&&n.none{Character.isISOControl(it)}){"Enter the customer name (2–100 characters)."}
  if(mobile.isBlank())return n to ""
  val digits=mobile.trim().replace(Regex("[ -]"),"").removePrefix("+91")
  require(Regex("[6-9][0-9]{9}").matches(digits)){"Enter a valid 10-digit Indian mobile number or leave it blank."}
  return n to ("+91"+digits)
 }
 // Partner sees private customer and address fields only after acceptance. Never mutate persisted jobs.
 fun visibleState(state:JSONObject,partner:Boolean):JSONObject{
  if(!partner)return state
  val copy=JSONObject(state.toString())
  val jobs=copy.getJSONArray("jobs")
  for(i in 0 until jobs.length()){
   val j=jobs.getJSONObject(i)
   if(j.optString("status") !in listOf("ACCEPTED","STARTED","DONE")){
    j.put("address","");j.remove("latitude");j.remove("longitude");j.remove("customerName");j.remove("customerMobile")
   }else if(j.optString("status")=="DONE")j.remove("customerMobile")
  }
  return copy
 }
 fun validSlot(slot:String)=runCatching{
  slot.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}T(09|12|16):00"))&&LocalDateTime.parse(slot)>LocalDateTime.now(ZoneId.of("Asia/Kolkata"))
 }.getOrDefault(false)
 fun apply(state:JSONObject,path:String,q:JSONObject,partner:Boolean):JSONObject {
  if(state.getJSONArray("services").length()!=catalog.size)state.put("services",initial().getJSONArray("services"))
  val jobs=state.getJSONArray("jobs")
  val all=(0 until jobs.length()).map{jobs.getJSONObject(it)}
  when(path){
   "state" -> return state
   "jobs" -> {
    require(!partner)
    val slot=q.getString("slot")
    require(validSlot(slot))
    require(all.none{it.getString("id")==q.getString("id") || (it.getString("slot")==slot && it.getString("status")!="CANCELLED")}){"Slot taken. Choose another time."}
    val mode=q.getString("payment")
    require(mode in listOf("CASH","TEST","DECLINE"))
    val method=q.optString("paymentMethod",if(mode=="TEST")"UPI" else mode)
    require(paymentMode(method)==mode)
    require((q.isNull("latitude")&&q.isNull("longitude"))||pin(q)!=null){"Invalid service location"}
    require(mode!="DECLINE"){"Test payment declined"}
    q.put("paymentMethod",method)
    require(q.getString("address").trim().length in 5..200)
    if(!q.isNull("customerName")||!q.isNull("customerMobile")){
     val contact=bookingContact(q.optString("customerName",""),q.optString("customerMobile",""))
     q.put("customerName",contact.first).put("customerMobile",contact.second)
    }
    var total=0
    val cart=q.getJSONObject("cart")
    require(cart.length()>0)
    val lines=cart.keys().asSequence().map{key->
     val items=state.getJSONArray("services")
     val s=(0 until items.length()).map{items.getJSONObject(it)}.firstOrNull{it.getInt("id")==key.toInt()}?:error("Unknown service")
     val n=cart.getInt(key)
     require(n in 1..9)
     total+=n*s.getInt("price")
     s.getString("name")+" × "+n
    }.joinToString()
    val coupon=q.optString("coupon","")
    require(coupon.isEmpty()||coupon=="RURAL10")
    if(coupon=="RURAL10") total-=minOf(200,total/10)
    total+=DEMO_FEE
    jobs.put(q.put("status","OPEN").put("total",total).put("items",lines))
   }
   else -> {
    val (_,id,to)=path.split("/")
    val job=all.first{it.getString("id")==id}
    val from=job.getString("status")
    if(to=="RESCHEDULE"){
     require(!partner&&from in listOf("OPEN","ACCEPTED"))
     val slot=q.getString("slot");require(validSlot(slot))
     require(all.none{it.getString("id")!=id&&it.getString("slot")==slot&&it.getString("status")!="CANCELLED"}){"Slot taken. Choose another time."}
     job.put("slot",slot)
     return state
    }
    if(to=="RATE"){
     require(!partner&&from=="DONE"&&!job.has("rating"))
     val rating=q.getInt("rating");require(rating in 1..5)
     job.put("rating",rating);return state
    }
    if(partner) require(mapOf("OPEN" to "ACCEPTED","ACCEPTED" to "STARTED","STARTED" to "DONE")[from]==to)
    else require(to=="CANCELLED"&&from in listOf("OPEN","ACCEPTED"))
    if(to=="CANCELLED"&&job.getString("payment")=="TEST")job.put("payment","TEST_REFUNDED")
    job.put("status",to)
   }
  }
  return state
 }
}
